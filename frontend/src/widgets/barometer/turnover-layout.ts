import type { TurnoverNode } from "@/src/entities/barometer/turnover-map";

export type Point = { x: number; y: number };
export type Box = Point & { width: number; height: number };
export type Member = Point & { node: TurnoverNode; radius: number };
export const padding = 18;
export const headingSpace = 16;
const resizeInset = 6;
export const clamp = (value: number, min: number, max: number) => Math.max(min, Math.min(max, value));

export function rate(value: number | null) {
  return value == null ? "미집계" : (value > 0 ? "+" : "") + value.toFixed(2) + "%";
}

// Include the full circle outlines and leave room for the caption across the top edge.
export function frame(members: Member[], captionWidth: number, width: number, inset = padding): Box {
  const left = Math.min(...members.map(m => m.x - m.radius)) - inset;
  const right = Math.max(...members.map(m => m.x + m.radius)) + inset;
  const top = Math.min(...members.map(m => m.y - m.radius)) - inset - headingSpace;
  const bottom = Math.max(...members.map(m => m.y + m.radius)) + inset;
  const w = Math.min(width - 4, Math.max(captionWidth, right - left));
  return { x: clamp((left + right - w) / 2, 2, width - w - 2), y: top, width: w, height: bottom - top };
}

// Scale the space available to each center, keeping radii and the top caption intact.
export function resizeCluster(box: Box, members: (Point & { radius: number })[], captionWidth: number,
  delta: Point, width: number, height: number) {
  const diameter = 2 * (Math.max(...members.map(m => m.radius)) + resizeInset);
  const dw = clamp(box.width + delta.x, Math.max(captionWidth, diameter), width - box.x - 2) - box.width;
  const dh = clamp(box.height + delta.y, diameter + headingSpace, height - box.y - 2) - box.height;
  function layout(fraction: number) {
    const resized = { ...box, width: box.width + dw * fraction, height: box.height + dh * fraction };
    const points = members.map(m => {
      const inset = m.radius + resizeInset;
      const freeX = box.width - 2 * inset, freeY = box.height - headingSpace - 2 * inset;
      const u = freeX > 0.001 ? clamp((m.x - box.x - inset) / freeX, 0, 1) : 0.5;
      const v = freeY > 0.001 ? clamp((m.y - box.y - inset - headingSpace) / freeY, 0, 1) : 0.5;
      return { x: box.x + inset + u * (resized.width - 2 * inset),
        y: box.y + headingSpace + inset + v * (resized.height - headingSpace - 2 * inset) };
    });
    return { box: resized, points };
  }
  function fits(points: Point[]) {
    return points.every((p, i) => points.slice(0, i).every((q, j) =>
      Math.hypot(p.x - q.x, p.y - q.y) >= members[i].radius + members[j].radius + 2));
  }
  const desired = layout(1);
  if (fits(desired.points)) return desired;
  let low = 0, high = 1;
  for (let i = 0; i < 14; i++) {
    const mid = (low + high) / 2;
    if (fits(layout(mid).points)) low = mid;
    else high = mid;
  }
  return layout(low);
}

export function layoutClusters(nodes: TurnoverNode[], width: number) {
  const parents = nodes.filter(n => !n.parent);
  const placed: Box[] = [];
  const gap = 32;
  const targetHeight = Math.max(540, parents.length * 40000 / width);
  const groups = parents.map((parent, index) => {
    const children = nodes.filter(n => n.parent === parent.id);
    const captionWidth = 32 + parent.label.length * 13 + rate(parent.changeRate).length * 8;
    const orbit = children.length === 1 ? 0 : 19 + 11 * children.length;
    const members = children.map((node, i) => {
      const angle = i * 2 * Math.PI / children.length + index * 2.4 - 0.42;
      const radius = Math.max(22, rate(node.changeRate).length * 3.2 + 4, Math.sqrt(22 ** 2 + 5 * node.groupShare));
      return { node, radius, x: Math.cos(angle) * orbit, y: Math.sin(angle) * orbit * 0.79 };
    });
    const minX = Math.min(...members.map(m => m.x - m.radius)) - padding;
    const maxX = Math.max(...members.map(m => m.x + m.radius)) + padding;
    const w = Math.min(width - 4, Math.max(captionWidth, maxX - minX));
    const localX = (maxX + minX - w) / 2;
    const localY = Math.min(...members.map(m => m.y - m.radius)) - padding - headingSpace;
    const h = Math.max(...members.map(m => m.y + m.radius)) + padding - localY;
    // Keep the loose spacing within each half. Flat and unpriced groups sit on the midpoint.
    const direction = Math.sign(parent.changeRate ?? 0);
    const middle = width / 2;
    const centeredX = middle - w / 2;
    const minXOnMap = direction < 0 ? 2 : direction > 0 ? middle + gap / 2 : centeredX;
    const maxXOnMap = direction < 0 ? middle - gap / 2 - w : direction > 0 ? width - w - 2 : centeredX;
    const angle = index * 2.4 - 2.5;
    const spread = Math.sqrt((index + 1) / parents.length);
    const desiredX = minXOnMap + (maxXOnMap - minXOnMap) / 2 * (1 + spread * Math.cos(angle));
    const desiredY = Math.max(0, targetHeight - h) / 2 * (1 + spread * Math.sin(angle));
    const xs = [desiredX, ...placed.flatMap(b => [b.x - gap - w, b.x + b.width + gap])];
    const ys = [desiredY, headingSpace, ...placed.flatMap(b => [b.y - gap - h, b.y + b.height + gap])];
    let best = Infinity;
    let box = { x: 2, y: headingSpace, width: w, height: h };
    for (const yValue of ys) for (const xValue of xs) {
      const x = clamp(xValue, minXOnMap, maxXOnMap), y = Math.max(headingSpace, yValue);
      const distance = Math.hypot(x - desiredX, y - desiredY);
      if (distance >= best || placed.some(b => x < b.x + b.width + gap && x + w + gap > b.x &&
        y < b.y + b.height + gap && y + h + gap > b.y)) continue;
      best = distance;
      box = { x, y, width: w, height: h };
    }
    placed.push(box);
    for (const m of members) { m.x += box.x - localX; m.y += box.y - localY; }
    return { parent, captionWidth, members };
  });
  return { groups, height: Math.max(540, ...placed.map(b => Math.ceil(b.y + b.height + padding))) };
}

export function arrowPath(a: Box, b: Box) {
  const ax = a.x + a.width / 2, ay = a.y + a.height / 2;
  const bx = b.x + b.width / 2, by = b.y + b.height / 2;
  const dx = bx - ax, dy = by - ay, distance = Math.max(1, Math.hypot(dx, dy));
  const bend = Math.min(52, distance / 6);
  const cx = (ax + bx) / 2 - dy / distance * bend, cy = (ay + by) / 2 + dx / distance * bend;
  function edge(box: Box, x: number, y: number) {
    const vx = cx - x, vy = cy - y;
    const scale = 1 / Math.max(0.001, Math.abs(vx) / (box.width / 2 + 3), Math.abs(vy) / (box.height / 2 + 3));
    return `${x + vx * scale} ${y + vy * scale}`;
  }
  return `M ${edge(a, ax, ay)} Q ${cx} ${cy} ${edge(b, bx, by)}`;
}
