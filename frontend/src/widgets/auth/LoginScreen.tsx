"use client";

import { FormEvent, useState } from "react";
import { LockKeyhole, LogIn } from "lucide-react";
import { useAuth } from "@/src/entities/auth/AuthContext";

export default function LoginScreen() {
  const { login, loggingIn, errorMessage } = useAuth();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");

  const onSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    await login(username, password);
  };

  return (
    <main className="min-h-screen w-full bg-[#0a0a0a] flex items-center justify-center px-4">
      <section className="w-full max-w-sm rounded-lg border border-[#2a2a2a] bg-[#141414] p-6">
        <div className="flex items-center gap-3 mb-6">
          <div className="w-9 h-9 rounded-md bg-[#16a34a] flex items-center justify-center">
            <LockKeyhole size={18} className="text-white" />
          </div>
          <div>
            <h1 className="text-lg font-semibold text-white">주주클럽 로그인</h1>
            <p className="text-xs text-gray-500 mt-0.5">ETF 바로미터 접근 권한을 확인합니다.</p>
          </div>
        </div>

        <form onSubmit={onSubmit} className="space-y-4">
          <label className="block">
            <span className="text-xs font-medium text-gray-400">아이디</span>
            <input
              value={username}
              onChange={(event) => setUsername(event.target.value)}
              className="mt-1.5 w-full rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-3 py-2 text-sm text-white outline-none focus:border-[#16a34a]"
              autoComplete="username"
            />
          </label>

          <label className="block">
            <span className="text-xs font-medium text-gray-400">비밀번호</span>
            <input
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              type="password"
              className="mt-1.5 w-full rounded-md border border-[#2a2a2a] bg-[#0f0f0f] px-3 py-2 text-sm text-white outline-none focus:border-[#16a34a]"
              autoComplete="current-password"
            />
          </label>

          {errorMessage && (
            <div role="alert" className="rounded-md border border-red-900/70 bg-red-950/30 px-3 py-2 text-xs text-red-200">
              {errorMessage}
            </div>
          )}

          <button
            type="submit"
            disabled={loggingIn}
            className="inline-flex w-full items-center justify-center gap-2 rounded-md bg-[#16a34a] px-3 py-2 text-sm font-medium text-white hover:bg-[#15803d] disabled:cursor-not-allowed disabled:opacity-60"
          >
            <LogIn size={16} />
            {loggingIn ? "확인 중" : "로그인"}
          </button>
        </form>

        <div className="mt-5 grid grid-cols-2 gap-2 text-[11px] text-gray-500">
          <div className="rounded-md border border-[#242424] bg-[#101010] p-2">
            <p className="text-gray-300">admin</p>
            <p>관리 권한</p>
          </div>
          <div className="rounded-md border border-[#242424] bg-[#101010] p-2">
            <p className="text-gray-300">user</p>
            <p>조회 권한</p>
          </div>
        </div>
      </section>
    </main>
  );
}
