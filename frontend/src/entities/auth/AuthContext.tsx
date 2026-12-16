"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { getCurrentUser, login as requestLogin, logout as requestLogout } from "@/src/entities/auth/api";
import type { AuthUser } from "@/src/entities/auth/model";
import { ApiError } from "@/src/shared/api/client";

interface AuthContextValue {
  user: AuthUser | null;
  checkingSession: boolean;
  loggingIn: boolean;
  errorMessage: string | null;
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [checkingSession, setCheckingSession] = useState(true);
  const [loggingIn, setLoggingIn] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    let ignore = false;

    getCurrentUser()
      .then((currentUser) => {
        if (!ignore) {
          setUser(currentUser);
        }
      })
      .catch((error) => {
        if (!ignore && !(error instanceof ApiError && error.status === 401)) {
          setErrorMessage(error instanceof Error ? error.message : "로그인 상태 확인에 실패했습니다.");
        }
      })
      .finally(() => {
        if (!ignore) {
          setCheckingSession(false);
        }
      });

    return () => {
      ignore = true;
    };
  }, []);

  const login = useCallback(async (username: string, password: string) => {
    setLoggingIn(true);
    setErrorMessage(null);
    try {
      setUser(await requestLogin({ username, password }));
    } catch (error) {
      setErrorMessage(error instanceof Error ? error.message : "로그인에 실패했습니다.");
    } finally {
      setLoggingIn(false);
    }
  }, []);

  const logout = useCallback(async () => {
    setErrorMessage(null);
    await requestLogout();
    setUser(null);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({ user, checkingSession, loggingIn, errorMessage, login, logout }),
    [user, checkingSession, loggingIn, errorMessage, login, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}
