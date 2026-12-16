"use client";

import { useEffect, useId, useLayoutEffect, useMemo, useRef, useState, type PointerEvent } from "react";
import { forceCollide, forceLink, forceSimulation, forceX, forceY, type SimulationNodeDatum } from "d3-force";
import type { TurnoverNode } from "@/src/entities/barometer/turnover-map";
import { arrowPath, clamp, frame, headingSpace, layoutClusters, padding, rate, resizeCluster, type Box, type Member, type Point } from "./turnover-layout";

type Props = {
  nodes: TurnoverNode[];
  arrow: { from: TurnoverNode; to: TurnoverNode } | null;
  selected?: string;
  onSelect: (id: string) => void;
  onOpenTicker: (ticker: string) => void;
};

type Bubble = Member & SimulationNodeDatum & { home: Point; direction: number };
type Drag = { start(id: string, point: Point, resize?: boolean): void; move(point: Point): void; end(commit: boolean): void };

function palette(value: number | null) {
  if (value != null && value > 0) return { edge: "#ee8b90", fill: "#352129" };
  if (value != null && value < 0) return { edge: "#87adf8", fill: "#1d2c44" };
  return { edge: "#a0a9b7", fill: "#242a32" };
}

export function TurnoverGraph({ nodes, arrow, selected, onSelect, onOpenTicker }: Props) {
  const svg = useRef<SVGSVGElement>(null);
  const elements = useRef(new Map<string, SVGGElement>());
  const borders = useRef(new Map<string, SVGRectElement>());
  const handles = useRef(new Map<string, SVGGElement>());
  const route = useRef<SVGPathElement>(null);
  const pins = useRef(new Map<string, Point & { direction: number }>());
  const drag = useRef<Drag | null>(null);
  const wasDragged = useRef(false);
  const firstClick = useRef<string | null>(null);
  const pointer = useRef<number | null>(null);
  const [displayWidth, setDisplayWidth] = useState(900);
  // Keep both sides visible even when a phone is narrower than two full ETF clusters.
  const width = Math.max(500, displayWidth);
  const marker = useId();
  const { groups, height } = useMemo(() => layoutClusters(nodes, width), [nodes, width]);

  useEffect(() => {
    if (!svg.current) return;
    const observer = new ResizeObserver(([entry]) => {
      if (entry.contentRect.width > 0) setDisplayWidth(Math.round(entry.contentRect.width));
    });
    observer.observe(svg.current);
    return () => observer.disconnect();
  }, []);

  useLayoutEffect(() => {
    const clusters = groups.map(group => ({
      ...group, members: group.members.map((m): Bubble => {
        const direction = Math.sign(group.parent.changeRate ?? 0);
        const saved = pins.current.get(m.node.id);
        if (saved && saved.direction !== direction) pins.current.delete(m.node.id);
        const pin = saved?.direction === direction ? saved : undefined;
        const margin = m.radius + padding + 2;
        return { ...m, direction, home: { x: m.x, y: m.y },
          fx: pin ? clamp(pin.x * width, margin, width - margin) : null,
          fy: pin ? clamp(pin.y * height, margin + 2 * headingSpace, height - margin) : null };
      }),
    }));
    const targets = new Map<string, Bubble[]>();
    const bubbles = clusters.flatMap(group => group.members);
    for (const group of clusters) targets.set(group.parent.id, group.members);
    for (const m of bubbles) targets.set(m.node.id, [m]);
    const links = clusters.flatMap(({ members }) => members.slice(1).map(target => ({
      source: members[0], target, distance: Math.hypot(members[0].x - target.x, members[0].y - target.y),
    })));
    const boxes = new Map<string, Box>();
    const resizedBoxes = new Map<string, Box>();
    const captions = new Map(groups.map(group => [group.parent.id, group.captionWidth]));
    function paint() {
      for (const group of clusters) {
        const custom = resizedBoxes.get(group.parent.id);
        const inset = custom ? 6 : padding;
        for (const m of group.members) {
          const margin = m.radius + inset + 2;
          m.x = clamp(m.x, margin, width - margin);
          m.y = clamp(m.y, margin + 2 * headingSpace, height - margin);
          elements.current.get(m.node.id)?.setAttribute("transform", `translate(${m.x},${m.y})`);
        }
        let box = frame(group.members, custom ? 0 : group.captionWidth, width, inset);
        if (custom) {
          const x = Math.min(box.x, custom.x), y = Math.min(box.y, custom.y);
          box = { x, y, width: Math.max(box.x + box.width, custom.x + custom.width) - x,
            height: Math.max(box.y + box.height, custom.y + custom.height) - y };
        }
        boxes.set(group.parent.id, box);
        handles.current.get(group.parent.id)?.setAttribute("transform", `translate(${box.x + box.width},${box.y + box.height})`);
        elements.current.get(group.parent.id)?.setAttribute("transform", `translate(${box.x},${box.y})`);
        const border = borders.current.get(group.parent.id);
        border?.setAttribute("width", String(box.width));
        border?.setAttribute("height", String(box.height));
      }
      if (arrow) {
        const from = boxes.get(arrow.from.id), to = boxes.get(arrow.to.id);
        if (from && to) route.current?.setAttribute("d", arrowPath(from, to));
      }
    }
    const sim = forceSimulation(bubbles)
      .force("x", forceX<Bubble>(n => n.home.x).strength(0.12))
      .force("y", forceY<Bubble>(n => n.home.y).strength(0.12))
      .force("links", forceLink<Bubble, typeof links[number]>(links).distance(l => l.distance).strength(0.3))
      .force("collision", forceCollide<Bubble>(n => n.radius + 3).iterations(3))
      .velocityDecay(0.32).alphaDecay(0.065).on("tick", paint);
    const reduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    function settle() {
      sim.alpha(0.65);
      if (reduced) { sim.stop().tick(90); paint(); }
      else sim.restart();
    }
    paint();
    settle();
    let origin: Point, startBox: Box, activeId: string, savedBox: Box | undefined;
    let resizing = false;
    let active: { m: Bubble; x: number; y: number; radius: number; fx: Bubble["fx"]; fy: Bubble["fy"] }[] = [];
    let moved = false;
    drag.current = {
      start(id, point, resize = false) {
        const members = targets.get(id)!;
        activeId = id;
        resizing = resize;
        savedBox = resizedBoxes.get(id);
        const m = members[0], margin = m.radius + padding;
        startBox = boxes.get(id) ?? { x: m.x - margin, y: m.y - margin - headingSpace,
          width: 2 * margin, height: 2 * margin + headingSpace };
        origin = point;
        moved = false;
        active = members.map(m => ({ m, x: m.x, y: m.y, radius: m.radius, fx: m.fx, fy: m.fy }));
      },
      move(point) {
        if (!active.length || (!moved && Math.hypot(point.x - origin.x, point.y - origin.y) < 4)) return;
        moved = true;
        wasDragged.current = true;
        if (resizing) {
          const delta = { x: point.x - origin.x, y: point.y - origin.y };
          const result = resizeCluster(startBox, active, captions.get(activeId)!, delta, width, height);
          resizedBoxes.set(activeId, result.box);
          active.forEach(({ m }, i) => {
            m.x = m.fx = result.points[i].x;
            m.y = m.fy = result.points[i].y;
          });
          paint();
          return;
        }
        const dx = clamp(point.x - origin.x, 2 - startBox.x, width - 2 - startBox.width - startBox.x);
        const dy = clamp(point.y - origin.y, headingSpace - startBox.y, height - 2 - startBox.height - startBox.y);
        if (savedBox) resizedBoxes.set(activeId, { ...startBox, x: startBox.x + dx, y: startBox.y + dy });
        for (const { m, x, y } of active) { m.x = m.fx = x + dx; m.y = m.fy = y + dy; }
        paint();
        settle();
      },
      end(commit) {
        if (moved) {
          if (!commit) {
            if (savedBox) resizedBoxes.set(activeId, savedBox);
            else resizedBoxes.delete(activeId);
          }
          for (const { m, x, y, fx, fy } of active) {
            if (commit) pins.current.set(m.node.id, { x: m.x / width, y: m.y / height, direction: m.direction });
            else { m.x = x; m.y = y; m.fx = fx; m.fy = fy; }
          }
          paint();
          settle();
        }
        active = [];
        moved = false;
      },
    };
    return () => { sim.stop(); drag.current = null; pointer.current = null; };
  }, [groups, arrow, width, height]);

  function pointAt(event: PointerEvent<SVGElement>) {
    const matrix = svg.current?.getScreenCTM();
    if (matrix) return new DOMPoint(event.clientX, event.clientY).matrixTransform(matrix.inverse());
  }
  function controls(node: TurnoverNode, resize = false) {
    return {
      role: "button", tabIndex: 0, "aria-label": node.parent ? `${node.label} ${node.name}` : node.name,
      "aria-pressed": selected === node.id, style: { touchAction: "none" },
      className: "cursor-grab outline-none focus-visible:[&>rect]:[stroke-dasharray:5_2] focus-visible:[&>rect]:[stroke-width:3] focus-visible:[&>circle]:stroke-white active:cursor-grabbing",
      onClick: (e: React.MouseEvent) => {
        onSelect(node.id);
        if (e.detail === 1) firstClick.current = node.parent && !wasDragged.current ? node.id : null;
      },
      onDoubleClick: () => {
        if (node.parent && firstClick.current === node.id && !wasDragged.current) onOpenTicker(node.id);
      },
      onKeyDown: (e: React.KeyboardEvent) => {
        if (resize) {
          const steps: Record<string, Point> = { ArrowLeft: { x: -12, y: 0 }, ArrowRight: { x: 12, y: 0 },
            ArrowUp: { x: 0, y: -12 }, ArrowDown: { x: 0, y: 12 }, Enter: { x: 12, y: 12 }, " ": { x: 12, y: 12 } };
          const step = steps[e.key];
          if (step && pointer.current == null) {
            e.preventDefault();
            onSelect(node.id);
            drag.current?.start(node.id, { x: 0, y: 0 }, true);
            drag.current?.move(step);
            drag.current?.end(true);
          }
          return;
        }
        if (e.key === "Enter" && node.parent) {
          e.preventDefault();
          onOpenTicker(node.id);
        } else if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onSelect(node.id);
        }
      },
      onPointerDown: (e: PointerEvent<SVGGElement>) => {
        const point = pointAt(e);
        if (!point || !e.isPrimary || e.button !== 0 || pointer.current != null) return;
        pointer.current = e.pointerId;
        wasDragged.current = false;
        e.currentTarget.setPointerCapture(e.pointerId);
        drag.current?.start(node.id, point, resize);
        onSelect(node.id);
      },
    };
  }
  function release(event: PointerEvent<SVGSVGElement>) {
    if (event.pointerId !== pointer.current) return;
    pointer.current = null;
    drag.current?.end(event.type === "pointerup");
  }

  return <>
    <div aria-hidden="true" className="mt-4 flex justify-between px-5 text-xs font-semibold">
      <span className="text-[#87adf8]">← 하락</span>
      <span className="text-[#ee8b90]">상승 →</span>
    </div>
    <svg ref={svg} viewBox={`0 0 ${width} ${height}`} height={height * displayWidth / width} width="100%" aria-label="ETF 거래 비중 노드 그래프 · 하락은 왼쪽, 상승은 오른쪽" role="group"
    onPointerMove={e => {
      if (pointer.current !== e.pointerId) return;
      const point = pointAt(e);
      if (point) drag.current?.move(point);
    }} onPointerUp={release} onPointerCancel={release} onLostPointerCapture={release}
    className="block select-none" style={{ backgroundImage: "radial-gradient(#293138 0.8px, transparent 0.8px)", backgroundSize: "17px 17px" }}>
    <defs><marker id={marker} markerWidth="7" markerHeight="7" refX="6" refY="3.5" orient="auto">
      <path d="M0 0 L7 3.5 L0 7 Z" fill="#65e2bf" />
    </marker></defs>
    <line x1={width / 2} x2={width / 2} y1={0} y2={height} stroke="#88949d" strokeWidth={1.5}
      vectorEffect="non-scaling-stroke" pointerEvents="none" aria-hidden="true" />
    {groups.map(({ parent }) => <g key={parent.id} {...controls(parent)}
      ref={el => { if (el) elements.current.set(parent.id, el); else elements.current.delete(parent.id); }}>
      <title>{parent.name} · 거래대금 가중 등락률 {rate(parent.changeRate)}</title>
      <rect ref={el => { if (el) borders.current.set(parent.id, el); else borders.current.delete(parent.id); }}
        rx={4} fill="transparent" stroke={palette(parent.changeRate).edge} strokeWidth={selected === parent.id ? 2.5 : 1.3} />
      <text x={12} y={4} fontSize={12} fontWeight={650} fill="#f2f4f7" stroke="#101417" strokeWidth={6} paintOrder="stroke">
        {parent.label} <tspan fill={palette(parent.changeRate).edge}>{rate(parent.changeRate)}</tspan>
      </text>
    </g>)}
    {arrow && <path ref={route} fill="none" stroke="#65e2bf" strokeWidth="2.5" strokeDasharray="6 4"
      markerEnd={`url(#${marker})`} pointerEvents="none" />}
    {groups.flatMap(group => group.members.map(({ node, radius }) => {
      const color = palette(node.changeRate);
      return <g key={node.id} {...controls(node)}
        ref={el => { if (el) elements.current.set(node.id, el); else elements.current.delete(node.id); }}>
        <title>{node.name} · 등락률 {rate(node.changeRate)} · 더블클릭하면 ETF 시세 추이에서 보기</title>
        <circle r={radius} fill={color.fill} stroke={selected === node.id ? "#fff" : color.edge} strokeWidth={selected === node.id ? 2.5 : 1.3} />
        <text textAnchor="middle" pointerEvents="none" y={-2} fill="#f2f4f7" fontSize={11} fontWeight={650}>{node.label}</text>
        <text textAnchor="middle" pointerEvents="none" y={12} fill={color.edge} fontSize={10}>{rate(node.changeRate)}</text>
      </g>;
    }))}
    {groups.map(({ parent }) => <g key={parent.id} {...controls(parent, true)}
      aria-label={`${parent.name} 크기 조절`} aria-pressed={undefined}
      className="cursor-nwse-resize outline-none focus-visible:[&>path]:stroke-white"
      ref={el => { if (el) handles.current.set(parent.id, el); else handles.current.delete(parent.id); }}>
      <title>드래그하거나 방향키로 크기 조절</title>
      <rect x={-18} y={-18} width={24} height={24} fill="transparent" />
      <path d="M-14 -3 L-3 -14 M-9 -3 L-3 -9" fill="none" stroke={palette(parent.changeRate).edge}
        strokeWidth={2} strokeLinecap="round" pointerEvents="none" />
    </g>)}
    </svg>
  </>;
}
