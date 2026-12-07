"use client";

import { AlertCircle, CheckCircle2, X } from "lucide-react";

export interface SaveNotice {
  tone: "success" | "error";
  title: string;
  message?: string;
}

interface SaveNotificationProps {
  notice: SaveNotice | null;
  onClose: () => void;
}

export function SaveNotification({ notice, onClose }: SaveNotificationProps) {
  if (!notice) {
    return null;
  }

  const success = notice.tone === "success";
  const iconClassName = success ? "text-[#4ade80]" : "text-red-300";
  const borderClassName = success ? "border-[#16a34a]/70" : "border-red-800/80";
  const titleClassName = success ? "text-[#bbf7d0]" : "text-red-100";

  return (
    <div className="fixed right-5 top-5 z-50 w-[calc(100vw-40px)] max-w-sm" role="alert">
      <div className={`flex items-start gap-3 rounded-lg border ${borderClassName} bg-[#141414] px-4 py-3 shadow-2xl shadow-black/40`}>
        <div className="mt-0.5 shrink-0">
          {success ? (
            <CheckCircle2 size={18} className={iconClassName} />
          ) : (
            <AlertCircle size={18} className={iconClassName} />
          )}
        </div>

        <div className="min-w-0 flex-1">
          <p className={`text-sm font-semibold ${titleClassName}`}>{notice.title}</p>
          {notice.message && (
            <p className="mt-1 break-words text-xs leading-5 text-gray-300">{notice.message}</p>
          )}
        </div>

        <button
          type="button"
          onClick={onClose}
          className="inline-flex h-6 w-6 shrink-0 items-center justify-center rounded-md text-gray-500 transition-colors hover:bg-[#1f1f1f] hover:text-white"
          aria-label="알림 닫기"
        >
          <X size={14} />
        </button>
      </div>
    </div>
  );
}
