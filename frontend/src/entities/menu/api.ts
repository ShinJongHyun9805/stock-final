import type { MenuItem } from "@/src/entities/menu/model";

export async function getActiveMenus(): Promise<MenuItem[]> {
  const response = await fetch("/api/v1/menus", {
    cache: "no-store",
  });

  if (!response.ok) {
    throw new Error(`Failed to load menus: ${response.status}`);
  }

  return response.json();
}
