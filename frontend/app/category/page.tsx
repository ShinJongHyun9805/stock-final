"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import type { FormEvent } from "react";
import { Plus, RefreshCw, Save, X } from "lucide-react";
import { createEtfCategory, getEtfCategories, updateEtfCategory } from "@/src/entities/category/api";
import type { EtfCategory } from "@/src/entities/category/model";
import { StateMessage } from "@/src/shared/ui/StateMessage";
import { SaveNotification } from "@/src/shared/ui/SaveNotification";
import type { SaveNotice } from "@/src/shared/ui/SaveNotification";

const initialForm = {
  code: "",
  name: "",
  itemLabel: "ETF",
  displayOrder: "0",
};

interface CategoryEdit {
  code: string;
  name: string;
  itemLabel: string;
  displayOrder: string;
  active: boolean;
}

export default function CategoryPage() {
  const [categories, setCategories] = useState<EtfCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [savingCategoryId, setSavingCategoryId] = useState<number | "all" | null>(null);
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [formErrorMessage, setFormErrorMessage] = useState<string | null>(null);
  const [editErrorMessage, setEditErrorMessage] = useState<string | null>(null);
  const [form, setForm] = useState(initialForm);
  const [categoryEdits, setCategoryEdits] = useState<Record<number, CategoryEdit>>({});
  const [saveNotice, setSaveNotice] = useState<SaveNotice | null>(null);

  const notifySaveSuccess = () => {
    setSaveNotice({ tone: "success", title: "수정완료되었습니다." });
  };

  const notifySaveFailure = (message: string) => {
    setEditErrorMessage(message);
    setSaveNotice({ tone: "error", title: "수정에 실패했습니다.", message });
  };

  const activeRequest = useRef<AbortController | null>(null);
  const loadCategories = useCallback(() => {
    activeRequest.current?.abort();
    const controller = new AbortController();
    activeRequest.current = controller;
    const { signal } = controller;
    return getEtfCategories(true, signal).then((items) => {
      if (signal.aborted) return;
      setCategories(items);
      setCategoryEdits(toCategoryEdits(items));
    }).catch((error: unknown) => {
      if (signal.aborted) return;
      setErrorMessage(error instanceof Error ? error.message : "카테고리 조회에 실패했습니다.");
    }).finally(() => {
      if (!signal.aborted) setLoading(false);
    });
  }, []);

  const refreshCategories = () => {
    setLoading(true);
    setErrorMessage(null);
    return loadCategories();
  };

  const changedCategories = categories.filter((category) => isCategoryChanged(category, categoryEdits[category.id]));

  const saveCategories = async (selected?: EtfCategory) => {
    const targets = selected ? [selected] : changedCategories;
    if (!targets.length) return;

    const updates = targets.map((category) => {
      const edit = categoryEdits[category.id] ?? toCategoryEdit(category);
      return {
        id: category.id,
        request: {
          code: normalizeCategoryCode(edit.code),
          name: edit.name.trim(),
          itemLabel: edit.itemLabel.trim(),
          displayOrder: Number(edit.displayOrder),
          active: edit.active,
        },
      };
    });
    for (const { request } of updates) {
      if (!request.code) {
        notifySaveFailure("코드를 입력하세요.");
        return;
      }
      if (!request.name || !request.itemLabel) {
        notifySaveFailure("이름과 항목명을 입력하세요.");
        return;
      }
      if (!Number.isInteger(request.displayOrder) || request.displayOrder < 0) {
        notifySaveFailure("순서는 0 이상의 정수로 입력하세요.");
        return;
      }
    }
    const duplicate = findDuplicateActiveCategoryOrder(categories, categoryEdits);
    if (duplicate) {
      notifySaveFailure(`활성 카테고리에서 순서 ${duplicate.displayOrder}가 중복됩니다.`);
      return;
    }

    setSavingCategoryId(selected?.id ?? "all");
    setEditErrorMessage(null);
    try {
      for (const { id, request } of updates) {
        await updateEtfCategory(id, request);
      }
      await refreshCategories();
      notifySaveSuccess();
    } catch (error) {
      const fallback = selected ? "카테고리 수정에 실패했습니다." : "카테고리 일괄 저장에 실패했습니다.";
      notifySaveFailure(error instanceof Error ? error.message : fallback);
    } finally {
      setSavingCategoryId(null);
    }
  };

  const submitCategory = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSaving(true);
    setFormErrorMessage(null);
    const code = normalizeCategoryCode(form.code);

    try {
      await createEtfCategory({
        code,
        name: form.name.trim(),
        itemLabel: form.itemLabel.trim(),
        displayOrder: Number(form.displayOrder),
      });
      setShowCreateForm(false);
      setForm(initialForm);
      await refreshCategories();
    } catch (error) {
      setFormErrorMessage(error instanceof Error ? error.message : "카테고리 등록에 실패했습니다.");
    } finally {
      setSaving(false);
    }
  };

  useEffect(() => {
    void loadCategories();
    return () => activeRequest.current?.abort();
  }, [loadCategories]);

  return (
    <div className="p-6 flex flex-col gap-6">
      <SaveNotification notice={saveNotice} onClose={() => setSaveNotice(null)} />

      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-bold text-white">카테고리 관리</h1>
          <p className="text-xs text-gray-500 mt-0.5">ETF 카테고리와 표시 순서를 확인하세요.</p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              setShowCreateForm((visible) => !visible);
              setFormErrorMessage(null);
            }}
            className="inline-flex items-center gap-2 px-3 py-2 rounded-md bg-[#16a34a] text-xs font-medium text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-50 transition-colors"
          >
            {showCreateForm ? <X size={13} /> : <Plus size={13} />}
            {showCreateForm ? "닫기" : "카테고리 등록"}
          </button>
          <button
            type="button"
            onClick={() => void refreshCategories()}
            className="inline-flex items-center gap-2 px-3 py-2 rounded-md bg-[#141414] border border-[#2a2a2a] text-xs text-gray-300 hover:border-[#16a34a] hover:text-[#4ade80] transition-colors"
          >
            <RefreshCw size={13} />
            새로고침
          </button>
        </div>
      </div>

      {showCreateForm && (
        <section className="rounded-lg border border-[#2a2a2a] bg-[#141414] p-4">
          <form onSubmit={submitCategory} className="grid grid-cols-[180px_1fr_140px_120px_auto] items-end gap-3">
            <label className="block">
              <span className="text-xs font-medium text-gray-400">코드</span>
              <input
                value={form.code}
                onChange={(event) => setForm({ ...form, code: event.target.value.toUpperCase() })}
                required
                maxLength={50}
                placeholder="CUSTOM"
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
                placeholder="섹터"
                className="mt-1.5 w-full rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-3 py-2 text-sm text-white outline-none focus:border-[#16a34a]"
              />
            </label>

            <label className="block">
              <span className="text-xs font-medium text-gray-400">항목명</span>
              <input
                value={form.itemLabel}
                onChange={(event) => setForm({ ...form, itemLabel: event.target.value })}
                required
                maxLength={50}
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
              disabled={saving}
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

      <section className="bg-[#141414] border border-[#2a2a2a] rounded-lg overflow-hidden">
        <div className="grid grid-cols-[120px_minmax(220px,1fr)_140px_100px_80px_96px] items-center gap-3 px-4 py-3 border-b border-[#2a2a2a] text-[11px] font-semibold text-gray-500 uppercase">
          <span className="flex h-8 items-center">코드</span>
          <span className="flex h-8 items-center">이름</span>
          <span className="flex h-8 items-center">항목명</span>
          <span className="flex h-8 items-center justify-center">순서</span>
          <span className="flex h-8 items-center justify-center">상태</span>
          <button
            type="button"
            onClick={() => void saveCategories()}
            disabled={savingCategoryId !== null || changedCategories.length === 0}
            className="mx-auto inline-flex h-8 items-center justify-center rounded-md bg-[#16a34a] px-2 text-[11px] font-medium text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-40"
            title="변경된 카테고리 일괄 저장"
          >
            일괄 저장
          </button>
        </div>
        {editErrorMessage && (
          <div className="border-b border-red-900/60 bg-red-950/20 px-4 py-3 text-xs text-red-200">
            {editErrorMessage}
          </div>
        )}
        {loading && <StateMessage message="카테고리를 불러오는 중입니다." />}
        {!loading && errorMessage && <StateMessage tone="error" message={errorMessage} />}
        {!loading && !errorMessage && categories.length === 0 && <StateMessage message="등록된 카테고리가 없습니다." />}
        {!loading && !errorMessage && categories.map((category) => (
          <div
            key={category.id}
            className="grid grid-cols-[120px_minmax(220px,1fr)_140px_100px_80px_96px] gap-3 items-center px-4 py-3 border-b border-[#202020] last:border-b-0 text-sm"
          >
            <input
              value={(categoryEdits[category.id] ?? toCategoryEdit(category)).code}
              onChange={(event) => setCategoryEdits({
                ...categoryEdits,
                [category.id]: {
                  ...(categoryEdits[category.id] ?? toCategoryEdit(category)),
                  code: event.target.value.toUpperCase(),
                },
              })}
              maxLength={50}
              disabled={savingCategoryId === category.id}
              className="h-8 min-w-0 rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-2 text-sm font-medium text-[#4ade80] outline-none focus:border-[#16a34a] disabled:cursor-not-allowed disabled:text-gray-500"
            />
            <input
              value={(categoryEdits[category.id] ?? toCategoryEdit(category)).name}
              onChange={(event) => setCategoryEdits({
                ...categoryEdits,
                [category.id]: {
                  ...(categoryEdits[category.id] ?? toCategoryEdit(category)),
                  name: event.target.value,
                },
              })}
              maxLength={100}
              disabled={savingCategoryId === category.id}
              className="h-8 min-w-0 rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-2 text-sm text-gray-200 outline-none focus:border-[#16a34a] disabled:cursor-not-allowed disabled:text-gray-500"
            />
            <input
              value={(categoryEdits[category.id] ?? toCategoryEdit(category)).itemLabel}
              onChange={(event) => setCategoryEdits({
                ...categoryEdits,
                [category.id]: {
                  ...(categoryEdits[category.id] ?? toCategoryEdit(category)),
                  itemLabel: event.target.value,
                },
              })}
              maxLength={50}
              disabled={savingCategoryId === category.id}
              className="h-8 min-w-0 rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-2 text-sm text-gray-200 outline-none focus:border-[#16a34a] disabled:cursor-not-allowed disabled:text-gray-500"
            />
            <input
              value={(categoryEdits[category.id] ?? toCategoryEdit(category)).displayOrder}
              onChange={(event) => setCategoryEdits({
                ...categoryEdits,
                [category.id]: {
                  ...(categoryEdits[category.id] ?? toCategoryEdit(category)),
                  displayOrder: event.target.value,
                },
              })}
              type="number"
              min={0}
              disabled={savingCategoryId === category.id}
              className="mx-auto h-8 w-16 rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-2 text-center text-sm text-gray-200 outline-none focus:border-[#16a34a] disabled:cursor-not-allowed disabled:text-gray-500"
            />
            <label className="mx-auto inline-flex h-8 w-fit items-center gap-2 text-xs text-gray-300">
              <input
                type="checkbox"
                checked={(categoryEdits[category.id] ?? toCategoryEdit(category)).active}
                onChange={(event) => setCategoryEdits({
                  ...categoryEdits,
                  [category.id]: {
                    ...(categoryEdits[category.id] ?? toCategoryEdit(category)),
                    active: event.target.checked,
                  },
                })}
                disabled={savingCategoryId === category.id}
                className="h-4 w-4 rounded border-[#3a3a3a] bg-[#0f0f0f] accent-[#16a34a] disabled:cursor-not-allowed disabled:opacity-50"
              />
            </label>
            <button
              type="button"
              onClick={() => void saveCategories(category)}
              disabled={savingCategoryId === category.id || !isCategoryChanged(category, categoryEdits[category.id])}
              className="mx-auto inline-flex h-8 w-8 items-center justify-center rounded-md border border-[#2a2a2a] text-gray-400 hover:border-[#16a34a] hover:text-[#4ade80] disabled:cursor-not-allowed disabled:opacity-40"
              title="카테고리 저장"
            >
              <Save size={13} />
            </button>
          </div>
        ))}
      </section>
    </div>
  );
}

function toCategoryEdits(categories: EtfCategory[]): Record<number, CategoryEdit> {
  return Object.fromEntries(categories.map((category) => [category.id, toCategoryEdit(category)]));
}

function toCategoryEdit(category: EtfCategory): CategoryEdit {
  return {
    code: category.code,
    name: category.name,
    itemLabel: category.itemLabel,
    displayOrder: String(category.displayOrder),
    active: category.active,
  };
}

function isCategoryChanged(category: EtfCategory, edit?: CategoryEdit): boolean {
  if (!edit) {
    return false;
  }
  return (
    edit.code !== category.code
    || edit.name !== category.name
    || edit.itemLabel !== category.itemLabel
    || edit.displayOrder !== String(category.displayOrder)
    || edit.active !== category.active
  );
}

function findDuplicateActiveCategoryOrder(
  categories: EtfCategory[],
  edits: Record<number, CategoryEdit>,
): { displayOrder: number } | null {
  const seenOrders = new Set<number>();
  for (const category of categories) {
    const edit = edits[category.id] ?? toCategoryEdit(category);
    if (!edit.active) {
      continue;
    }
    const displayOrder = Number(edit.displayOrder);
    if (seenOrders.has(displayOrder)) {
      return { displayOrder };
    }
    seenOrders.add(displayOrder);
  }
  return null;
}

function normalizeCategoryCode(code: string): string {
  return code.trim().toUpperCase();
}
