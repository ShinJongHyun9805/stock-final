"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import {
  Trophy,
  ChartNoAxesCombined,
  LayoutDashboard,
  BarChart3,
  FolderOpen,
  ListOrdered,
  LogOut,
  User,
} from "lucide-react";
import type { LucideIcon } from "lucide-react";
import { getActiveMenus } from "@/src/entities/menu/api";
import type { MenuItem } from "@/src/entities/menu/model";
import { useAuth } from "@/src/entities/auth/AuthContext";

const fallbackMenus: MenuItem[] = [
  {
    id: 1,
    code: "DASHBOARD",
    name: "대시보드",
    path: "/dashboard",
    iconName: "LayoutDashboard",
    displayOrder: 1,
    active: true,
  },
  {
    id: 2,
    code: "BAROMETER",
    name: "ETF 바로미터",
    path: "/barometer",
    iconName: "BarChart3",
    displayOrder: 2,
    active: true,
  },
  {
    id: 5,
    code: "BAROMETER2",
    name: "ETF 시세 추이",
    path: "/barometer2",
    iconName: "ListOrdered",
    displayOrder: 2,
    active: true,
  },
  {
    id: 6,
    code: "ETF_RANKING",
    name: "ETF 랭킹",
    path: "/etf-ranking",
    iconName: "Trophy",
    displayOrder: 2,
    active: true,
  },
  {
    id: 7, code: "BACKTEST", name: "ETF 백테스트", path: "/backtest",
    iconName: "ChartNoAxesCombined", displayOrder: 2, active: true,
  },
  {
    id: 3,
    code: "ETF",
    name: "ETF 관리",
    path: "/etf",
    iconName: "ListOrdered",
    displayOrder: 3,
    active: true,
  },
  {
    id: 4,
    code: "CATEGORY",
    name: "카테고리 관리",
    path: "/category",
    iconName: "FolderOpen",
    displayOrder: 4,
    active: true,
  },
  {
    id: 8, code: "LESSON_5", name: "5강 이평선 쌍봉", path: "/lesson-5",
    iconName: "ChartNoAxesCombined", displayOrder: 5, active: true,
  },
];

const menuIconMap: Record<string, LucideIcon> = {
  Trophy,
  ChartNoAxesCombined,
  LayoutDashboard,
  BarChart3,
  ListOrdered,
  FolderOpen,
};

export default function Sidebar() {
  const pathname = usePathname();
  const { user, logout } = useAuth();
  const [menus, setMenus] = useState<MenuItem[]>(fallbackMenus);
  const visibleMenus = menus.filter((menu) => isMenuVisible(menu, user?.role));

  useEffect(() => {
    let ignore = false;

    getActiveMenus()
      .then((items) => {
        if (!ignore) {
          setMenus(mergeMenus(items));
        }
      })
      .catch(() => {
        if (!ignore) {
          setMenus(fallbackMenus);
        }
      });

    return () => {
      ignore = true;
    };
  }, []);

  return (
    <aside className="flex flex-col w-52 min-h-screen bg-[#111111] border-r border-[#2a2a2a] fixed left-0 top-0 z-40">
      {/* 로고 */}
      <div className="flex items-center gap-2 px-4 py-5 border-b border-[#2a2a2a]">
        <div className="w-7 h-7 rounded-md bg-[#16a34a] flex items-center justify-center">
          <span className="text-white text-xs font-bold">주</span>
        </div>
        <span className="text-white font-semibold text-sm tracking-tight">
          주주클럽
        </span>
      </div>

      {/* 네비게이션 */}
      <nav className="flex-1 px-2 py-4 space-y-0.5">
        {visibleMenus.map((menu) => {
          const Icon = menuIconMap[menu.iconName] ?? LayoutDashboard;
          const isActive =
            pathname === menu.path || pathname.startsWith(menu.path + "/");
          return (
            <Link
              key={menu.path}
              href={menu.path}
              className={`flex items-center gap-3 px-3 py-2.5 rounded-md text-sm transition-colors ${
                isActive
                  ? "bg-[#16a34a]/20 text-[#4ade80] font-medium"
                  : "text-[#9ca3af] hover:bg-[#1a1a1a] hover:text-white"
              }`}
            >
              <Icon size={16} />
              {menu.name}
            </Link>
          );
        })}
      </nav>

      {/* 하단 유저 영역 */}
      <div className="border-t border-[#2a2a2a] px-2 py-3 space-y-0.5">
        <div className="flex items-center gap-3 px-3 py-2 rounded-md">
          <div className="w-7 h-7 rounded-full bg-[#1a1a1a] border border-[#2a2a2a] flex items-center justify-center">
            <User size={13} className="text-gray-400" />
          </div>
          <div className="flex-1 min-w-0">
            <p className="text-xs text-white font-medium truncate">{user?.displayName ?? "사용자"}</p>
            <p className="text-[10px] text-gray-500 truncate">{user?.role === "ADMIN" ? "관리자" : "조회 사용자"}</p>
          </div>
        </div>
        <button
          type="button"
          onClick={() => void logout()}
          className="flex items-center gap-3 px-3 py-2 rounded-md w-full text-sm text-[#9ca3af] hover:bg-[#1a1a1a] hover:text-white transition-colors"
        >
          <LogOut size={16} />
          로그아웃
        </button>
      </div>
    </aside>
  );
}

function mergeMenus(items: MenuItem[]): MenuItem[] {
  const menusByPath = new Map<string, MenuItem>();
  [...items, ...fallbackMenus].filter((menu) => menu.code !== "BATCH").forEach((menu) => {
    if (!menusByPath.has(menu.path)) {
      menusByPath.set(menu.path, menu);
    }
  });
  return Array.from(menusByPath.values()).sort((left, right) => left.displayOrder - right.displayOrder);
}

function isMenuVisible(menu: MenuItem, role?: string): boolean {
  if (menu.code === "BATCH") {
    return false;
  }
  if (["ETF", "CATEGORY"].includes(menu.code)) {
    return role === "ADMIN";
  }
  return true;
}
