import type { Metadata } from "next";
import "./globals.css";
import AuthShell from "@/src/widgets/auth/AuthShell";

export const metadata: Metadata = {
  title: "주주클럽 - ETF 바로미터",
  description: "ETF 시장 흐름 분석 대시보드",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="ko"
      className="h-full antialiased"
    >
      <body className="min-h-full flex bg-[#0a0a0a]">
        <AuthShell>
          {children}
        </AuthShell>
      </body>
    </html>
  );
}
