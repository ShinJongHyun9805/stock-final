"use client";

import { usePathname, useRouter } from "next/navigation";
import { useEffect } from "react";
import { AuthProvider, useAuth } from "@/src/entities/auth/AuthContext";
import LoginScreen from "@/src/widgets/auth/LoginScreen";
import Sidebar from "@/src/widgets/layout/Sidebar";

const adminOnlyPaths = ["/etf", "/category"];

export default function AuthShell({ children }: { children: React.ReactNode }) {
  return (
    <AuthProvider>
      <AuthenticatedLayout>{children}</AuthenticatedLayout>
    </AuthProvider>
  );
}

function AuthenticatedLayout({ children }: { children: React.ReactNode }) {
  const { user, checkingSession } = useAuth();
  const pathname = usePathname();
  const router = useRouter();
  const adminOnlyPath = adminOnlyPaths.some((path) => pathname === path || pathname.startsWith(path + "/"));

  useEffect(() => {
    if (user && user.role !== "ADMIN" && adminOnlyPath) {
      router.replace("/dashboard");
    }
  }, [adminOnlyPath, router, user]);

  if (checkingSession) {
    return (
      <main className="min-h-screen w-full bg-[#0a0a0a] flex items-center justify-center text-sm text-gray-500">
        로그인 상태를 확인하는 중입니다.
      </main>
    );
  }

  if (user == null) {
    return <LoginScreen />;
  }

  if (user.role !== "ADMIN" && adminOnlyPath) {
    return (
      <>
        <Sidebar />
        <main className="flex-1 ml-52 min-h-screen p-6">
          <section className="rounded-lg border border-[#2a2a2a] bg-[#141414] p-6 text-sm text-gray-400">
            관리자 권한이 필요한 화면입니다.
          </section>
        </main>
      </>
    );
  }

  return (
    <>
      <Sidebar />
      <main className="min-w-0 flex-1 ml-52 min-h-screen">
        {children}
      </main>
    </>
  );
}
