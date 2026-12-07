import { apiFetch } from "@/src/shared/api/client";
import type { AuthUser, LoginRequest } from "@/src/entities/auth/model";

export function login(request: LoginRequest): Promise<AuthUser> {
  return apiFetch<AuthUser>("/api/v1/auth/login", {
    method: "POST",
    body: JSON.stringify(request),
  });
}

export function getCurrentUser(): Promise<AuthUser> {
  return apiFetch<AuthUser>("/api/v1/auth/me");
}

export function logout(): Promise<void> {
  return apiFetch<void>("/api/v1/auth/logout", {
    method: "POST",
  });
}
