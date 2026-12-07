"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import type { FormEvent } from "react";
import { Plus, RefreshCw, Save, X } from "lucide-react";
import { createEtf, getEtfs, updateEtfDisplayInfo } from "@/src/entities/etf/api";
import type { Etf } from "@/src/entities/etf/model";
import { getEtfCategories } from "@/src/entities/category/api";
import type { EtfCategory } from "@/src/entities/category/model";
import { useAuth } from "@/src/entities/auth/AuthContext";
import { StateMessage } from "@/src/shared/ui/StateMessage";
import { SaveNotification } from "@/src/shared/ui/SaveNotification";
import type { SaveNotice } from "@/src/shared/ui/SaveNotification";

const initialForm = {
  categoryId: "",
  ticker: "",
  name: "",
  displayOrder: "0",
};

interface DisplayEdit {
  name: string;
  displayOrder: string;
  active: boolean;
}

interface EtfGroup {
  categoryId: number;
  categoryName: string;
  categoryCode: string;
  itemLabel: string;
  displayOrder: number;
  etfs: Etf[];
}

export default function EtfPage() {
  const { user } = useAuth();
  const [etfs, setEtfs] = useState<Etf[]>([]);
  const [categories, setCategories] = useState<EtfCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [savingDisplayId, setSavingDisplayId] = useState<number | "all" | null>(null);
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [formErrorMessage, setFormErrorMessage] = useState<string | null>(null);
  const [orderErrorMessage, setOrderErrorMessage] = useState<string | null>(null);
  const [form, setForm] = useState(initialForm);
  const [displayEdits, setDisplayEdits] = useState<Record<number, DisplayEdit>>({});
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | null>(null);
  const [saveNotice, setSaveNotice] = useState<SaveNotice | null>(null);

  const isAdmin = user?.role === "ADMIN";
  const etfGroups = groupEtfsByCategory(etfs, categories);
  const selectedGroup = etfGroups.find((group) => group.categoryId === selectedCategoryId) ?? etfGroups[0];

  const notifySaveSuccess = () => {
    setSaveNotice({ tone: "success", title: "수정완료되었습니다." });
  };

  const notifySaveFailure = (message: string) => {
    setOrderErrorMessage(message);
    setSaveNotice({ tone: "error", title: "수정에 실패했습니다.", message });
  };

  const activeRequest = useRef<AbortController | null>(null);
  const loadEtfs = useCallback(() => {
    activeRequest.current?.abort();
    const controller = new AbortController();
    activeRequest.current = controller;
    const { signal } = controller;
    return Promise.all([
      getEtfs(true, signal),
      getEtfCategories(false, signal),
    ]).then(([etfItems, categoryItems]) => {
      if (signal.aborted) return;
      setEtfs(etfItems);
      setDisplayEdits(toDisplayEdits(etfItems));
      setCategories(categoryItems);
      setSelectedCategoryId((current) => current ?? categoryItems[0]?.id ?? etfItems[0]?.categoryId ?? null);
      setForm((current) => ({
        ...current,
        categoryId: current.categoryId || String(categoryItems[0]?.id ?? ""),
      }));
    }).catch((error: unknown) => {
      if (signal.aborted) return;
      setErrorMessage(error instanceof Error ? error.message : "ETF 목록 조회에 실패했습니다.");
    }).finally(() => {
      if (!signal.aborted) setLoading(false);
    });
  }, []);

  const refreshEtfs = () => {
    setLoading(true);
    setErrorMessage(null);
    return loadEtfs();
  };

  const submitEtf = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSaving(true);
    setFormErrorMessage(null);

    try {
      await createEtf({
        categoryId: Number(form.categoryId),
        ticker: form.ticker.trim(),
        name: form.name.trim(),
        provider: "TOSSINVEST",
        displayOrder: Number(form.displayOrder),
      });
      setForm({
        ...initialForm,
        categoryId: form.categoryId,
      });
      setShowCreateForm(false);
      await refreshEtfs();
    } catch (error) {
      setFormErrorMessage(error instanceof Error ? error.message : "ETF 등록에 실패했습니다.");
    } finally {
      setSaving(false);
    }
  };

  const changedEtfs = etfs.filter((etf) => isDisplayChanged(etf, displayEdits[etf.id]));

  const saveDisplayInfo = async (selected?: Etf) => {
    const targets = selected ? [selected] : changedEtfs;
    if (!targets.length) return;

    const updates = targets.map((etf) => {
      const edit = displayEdits[etf.id] ?? toDisplayEdit(etf);
      return {
        id: etf.id,
        request: {
          name: edit.name.trim(),
          displayOrder: Number(edit.displayOrder),
          active: edit.active,
        },
      };
    });
    for (const { request } of updates) {
      if (!request.name) {
        notifySaveFailure("이름을 입력하세요.");
        return;
      }
      if (!Number.isInteger(request.displayOrder) || request.displayOrder < 0) {
        notifySaveFailure("정렬 순서는 0 이상의 정수로 입력하세요.");
        return;
      }
    }
    const duplicate = findDuplicateActiveEtfOrder(etfs, displayEdits);
    if (duplicate) {
      notifySaveFailure(`${duplicate.categoryName} 카테고리에서 순서 ${duplicate.displayOrder}가 중복됩니다.`);
      return;
    }

    setSavingDisplayId(selected?.id ?? "all");
    setOrderErrorMessage(null);
    try {
      for (const { id, request } of updates) {
        await updateEtfDisplayInfo(id, request);
      }
      await refreshEtfs();
      notifySaveSuccess();
    } catch (error) {
      const fallback = selected ? "ETF 표시 정보 수정에 실패했습니다." : "ETF 일괄 저장에 실패했습니다.";
      notifySaveFailure(error instanceof Error ? error.message : fallback);
    } finally {
      setSavingDisplayId(null);
    }
  };

  useEffect(() => {
    void loadEtfs();
    return () => activeRequest.current?.abort();
  }, [loadEtfs]);

  return (
    <div className="p-6 flex flex-col gap-6">
      <SaveNotification notice={saveNotice} onClose={() => setSaveNotice(null)} />

      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-white">ETF 관리</h1>
          <p className="text-xs text-gray-500 mt-0.5">가격 수집 대상 ETF와 Provider 심볼을 확인하세요.</p>
        </div>
        <div className="flex items-center gap-2">
          {isAdmin && (
            <button
              type="button"
              onClick={() => {
                setShowCreateForm((visible) => !visible);
                setFormErrorMessage(null);
              }}
              className="inline-flex items-center gap-2 px-3 py-2 rounded-md bg-[#16a34a] text-xs font-medium text-white hover:bg-[#15803d] transition-colors"
            >
              {showCreateForm ? <X size={13} /> : <Plus size={13} />}
              {showCreateForm ? "닫기" : "ETF 등록"}
            </button>
          )}
          <button
            type="button"
            onClick={() => void refreshEtfs()}
            className="inline-flex items-center gap-2 px-3 py-2 rounded-md bg-[#141414] border border-[#2a2a2a] text-xs text-gray-300 hover:border-[#16a34a] hover:text-[#4ade80] transition-colors"
          >
            <RefreshCw size={13} />
            새로고침
          </button>
        </div>
      </div>

      {isAdmin && showCreateForm && (
        <section className="rounded-lg border border-[#2a2a2a] bg-[#141414] p-4">
          <form onSubmit={submitEtf} className="grid grid-cols-[180px_120px_1fr_120px_auto] items-end gap-3">
            <label className="block">
              <span className="text-xs font-medium text-gray-400">카테고리</span>
              <select
                value={form.categoryId}
                onChange={(event) => setForm({ ...form, categoryId: event.target.value })}
                required
                className="mt-1.5 w-full rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-3 py-2 text-sm text-white outline-none focus:border-[#16a34a]"
              >
                {categories.map((category) => (
                  <option key={category.id} value={category.id}>
                    {category.name}
                  </option>
                ))}
              </select>
            </label>

            <label className="block">
              <span className="text-xs font-medium text-gray-400">티커</span>
              <input
                value={form.ticker}
                onChange={(event) => setForm({ ...form, ticker: event.target.value.toUpperCase() })}
                required
                maxLength={20}
                placeholder="XLK"
                className="mt-1.5 w-full rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-3 py-2 text-sm text-white outline-none focus:border-[#16a34a]"
              />
            </label>

            <label className="block">
              <span className="text-xs font-medium text-gray-400">이름</span>
              <input
                value={form.name}
                onChange={(event) => setForm({ ...form, name: event.target.value })}
                required
                maxLength={100}
                placeholder="Technology Select Sector SPDR Fund"
                className="mt-1.5 w-full rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-3 py-2 text-sm text-white outline-none focus:border-[#16a34a]"
              />
            </label>

            <label className="block">
              <span className="text-xs font-medium text-gray-400">순서</span>
              <input
                value={form.displayOrder}
                onChange={(event) => setForm({ ...form, displayOrder: event.target.value })}
                type="number"
                min={0}
                required
                className="mt-1.5 w-full rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-3 py-2 text-sm text-white outline-none focus:border-[#16a34a]"
              />
            </label>

            <button
              type="submit"
              disabled={saving || categories.length === 0}
              className="inline-flex h-9 items-center justify-center gap-2 rounded-md bg-[#16a34a] px-3 text-xs font-medium text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-60"
            >
              <Save size={13} />
              {saving ? "등록 중" : "등록"}
            </button>
          </form>
          {formErrorMessage && (
            <div className="mt-3 rounded-md border border-red-900/60 bg-red-950/20 px-3 py-2 text-xs text-red-200">
              {formErrorMessage}
            </div>
          )}
        </section>
      )}

      <section className="flex flex-col gap-4">
        {orderErrorMessage && (
          <div className="rounded-lg border border-red-900/60 bg-red-950/20 px-4 py-3 text-xs text-red-200">
            {orderErrorMessage}
          </div>
        )}
        {loading && (
          <section className="bg-[#141414] border border-[#2a2a2a] rounded-lg overflow-hidden">
            <StateMessage message="ETF 목록을 불러오는 중입니다." />
          </section>
        )}
        {!loading && errorMessage && (
          <section className="bg-[#141414] border border-[#2a2a2a] rounded-lg overflow-hidden">
            <StateMessage tone="error" message={errorMessage} />
          </section>
        )}
        {!loading && !errorMessage && etfGroups.length === 0 && (
          <section className="bg-[#141414] border border-[#2a2a2a] rounded-lg overflow-hidden">
            <StateMessage message="등록된 활성 ETF가 없습니다." />
          </section>
        )}
        {!loading && !errorMessage && etfGroups.length > 0 && (
          <section className="bg-[#141414] border border-[#2a2a2a] rounded-lg overflow-hidden">
            <div className="flex items-center justify-between px-4 py-3 border-b border-[#2a2a2a] bg-[#101010]">
              <div className="flex flex-wrap items-center gap-1">
                {etfGroups.map((group) => {
                  const active = selectedGroup?.categoryId === group.categoryId;
                  return (
                    <button
                      key={group.categoryId}
                      type="button"
                      onClick={() => setSelectedCategoryId(group.categoryId)}
                      className={`rounded-md px-3 py-1.5 text-xs transition-colors ${
                        active
                          ? "bg-[#16a34a]/20 text-[#4ade80] font-semibold"
                          : "text-gray-400 hover:bg-[#1a1a1a] hover:text-white"
                      }`}
                    >
                      {group.categoryName}
                    </button>
                  );
                })}
              </div>
            </div>
            {selectedGroup && (
              <>
                <div className="flex items-center justify-between px-4 py-3 border-b border-[#2a2a2a]">
                  <div>
                    <h2 className="text-sm font-semibold text-white">{selectedGroup.categoryName}</h2>
                    <p className="text-[11px] text-gray-500 mt-0.5">
                      {selectedGroup.categoryCode} · {selectedGroup.etfs.length}개 {selectedGroup.itemLabel}
                    </p>
                  </div>
                </div>
            <div className="grid grid-cols-[90px_1fr_90px_80px_96px] items-center gap-3 px-4 py-3 border-b border-[#2a2a2a] text-[11px] font-semibold text-gray-500 uppercase">
              <span className="flex h-8 items-center">티커</span>
              <span className="flex h-8 items-center">이름</span>
              <span className="flex h-8 items-center justify-center">순서</span>
              <span className="flex h-8 items-center justify-center">상태</span>
              {isAdmin ? (
                <button
                  type="button"
                  onClick={() => void saveDisplayInfo()}
                  disabled={savingDisplayId !== null || changedEtfs.length === 0}
                  className="mx-auto inline-flex h-8 items-center justify-center rounded-md bg-[#16a34a] px-2 text-[11px] font-medium text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-40"
                  title="변경된 ETF 일괄 저장"
                >
                  일괄 저장
                </button>
              ) : (
                <span />
              )}
            </div>
            {selectedGroup.etfs.map((etf) => (
              <div
                key={etf.id}
                className="grid grid-cols-[90px_1fr_90px_80px_96px] gap-3 items-center px-4 py-3 border-b border-[#202020] last:border-b-0 text-sm"
              >
                <span className="text-[#4ade80] font-semibold">{etf.ticker}</span>
                {isAdmin ? (
                  <input
                    value={(displayEdits[etf.id] ?? toDisplayEdit(etf)).name}
                    onChange={(event) => setDisplayEdits({
                      ...displayEdits,
                      [etf.id]: {
                        ...(displayEdits[etf.id] ?? toDisplayEdit(etf)),
                        name: event.target.value,
                      },
                    })}
                    maxLength={100}
                    disabled={savingDisplayId === etf.id}
                    className="h-8 min-w-0 rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-2 text-sm text-gray-200 outline-none focus:border-[#16a34a] disabled:cursor-not-allowed disabled:text-gray-500"
                  />
                ) : (
                  <span className="text-white truncate">{etf.name}</span>
                )}
                <input
                  value={(displayEdits[etf.id] ?? toDisplayEdit(etf)).displayOrder}
                  onChange={(event) => setDisplayEdits({
                    ...displayEdits,
                    [etf.id]: {
                      ...(displayEdits[etf.id] ?? toDisplayEdit(etf)),
                      displayOrder: event.target.value,
                    },
                  })}
                  type="number"
                  min={0}
                  disabled={!isAdmin || savingDisplayId === etf.id}
                  className="mx-auto h-8 w-16 rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-2 text-center text-sm text-gray-200 outline-none focus:border-[#16a34a] disabled:cursor-not-allowed disabled:text-gray-500"
                />
                <label className="mx-auto inline-flex h-8 w-fit items-center gap-2 text-xs text-gray-300">
                  <input
                    type="checkbox"
                    checked={(displayEdits[etf.id] ?? toDisplayEdit(etf)).active}
                    onChange={(event) => setDisplayEdits({
                      ...displayEdits,
                      [etf.id]: {
                        ...(displayEdits[etf.id] ?? toDisplayEdit(etf)),
                        active: event.target.checked,
                      },
                    })}
                    disabled={!isAdmin || savingDisplayId === etf.id}
                    className="h-4 w-4 rounded border-[#3a3a3a] bg-[#0f0f0f] accent-[#16a34a] disabled:cursor-not-allowed disabled:opacity-50"
                  />
                </label>
                {isAdmin ? (
                  <button
                    type="button"
                    onClick={() => void saveDisplayInfo(etf)}
                    disabled={savingDisplayId === etf.id || !isDisplayChanged(etf, displayEdits[etf.id])}
                    className="mx-auto inline-flex h-8 w-8 items-center justify-center rounded-md border border-[#2a2a2a] text-gray-400 hover:border-[#16a34a] hover:text-[#4ade80] disabled:cursor-not-allowed disabled:opacity-40"
                    title="이름, 정렬 순서, 상태 저장"
                  >
                    <Save size={13} />
                  </button>
                ) : (
                  <span />
                )}
              </div>
            ))}
              </>
            )}
          </section>
        )}
      </section>
    </div>
  );
}

function toDisplayEdits(etfs: Etf[]): Record<number, DisplayEdit> {
  return Object.fromEntries(etfs.map((etf) => [etf.id, toDisplayEdit(etf)]));
}

function toDisplayEdit(etf: Etf): DisplayEdit {
  return {
    name: etf.name,
    displayOrder: String(etf.displayOrder),
    active: etf.active,
  };
}

function isDisplayChanged(etf: Etf, edit?: DisplayEdit): boolean {
  if (!edit) {
    return false;
  }
  return (
    edit.name !== etf.name
    || edit.displayOrder !== String(etf.displayOrder)
    || edit.active !== etf.active
  );
}

function findDuplicateActiveEtfOrder(
  etfs: Etf[],
  edits: Record<number, DisplayEdit>,
): { categoryName: string; displayOrder: number } | null {
  const seenByCategory = new Map<number, Set<number>>();
  for (const etf of etfs) {
    const edit = edits[etf.id] ?? toDisplayEdit(etf);
    if (!edit.active) {
      continue;
    }
    const displayOrder = Number(edit.displayOrder);
    const seenOrders = seenByCategory.get(etf.categoryId) ?? new Set<number>();
    if (seenOrders.has(displayOrder)) {
      return { categoryName: etf.categoryName, displayOrder };
    }
    seenOrders.add(displayOrder);
    seenByCategory.set(etf.categoryId, seenOrders);
  }
  return null;
}

function groupEtfsByCategory(etfs: Etf[], categories: EtfCategory[]): EtfGroup[] {
  const categoriesById = new Map(categories.map((category) => [category.id, category]));
  const groupsById = new Map<number, EtfGroup>();

  etfs.forEach((etf) => {
    const category = categoriesById.get(etf.categoryId);
    const group = groupsById.get(etf.categoryId) ?? {
      categoryId: etf.categoryId,
      categoryName: etf.categoryName,
      categoryCode: etf.categoryCode,
      itemLabel: category?.itemLabel ?? "ETF",
      displayOrder: category?.displayOrder ?? Number.MAX_SAFE_INTEGER,
      etfs: [],
    };
    group.etfs.push(etf);
    groupsById.set(etf.categoryId, group);
  });

  return Array.from(groupsById.values())
    .map((group) => ({
      ...group,
      etfs: [...group.etfs].sort((left, right) => left.displayOrder - right.displayOrder || left.ticker.localeCompare(right.ticker)),
    }))
    .sort((left, right) => left.displayOrder - right.displayOrder || left.categoryName.localeCompare(right.categoryName));
}
