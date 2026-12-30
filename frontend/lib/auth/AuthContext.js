"use client";

// 로그인 상태 (architecture 7.1, 2026-12-29 변경).
// Access 토큰은 이 React 상태에만 둔다. 새로고침하거나 탭을 닫으면 사라져 다시 로그인한다.
// 토큰을 브라우저 저장소에 복사하거나 로그로 남기지 않는다.

import { createContext, useContext, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const router = useRouter();
  const [token, setToken] = useState(null);
  const [user, setUser] = useState(null);
  // 로그아웃으로 토큰이 비면 원래 화면(next) 없이 ①로만 보낸다
  const signedOutRef = useRef(false);

  /** 로그인·가입 응답(AUTH-1, AUTH-4)을 받으면 부른다 */
  function signIn(accessToken, signedInUser) {
    signedOutRef.current = false;
    setToken(accessToken);
    setUser(signedInUser);
  }

  /** 로그아웃 (A2). 서버 로그아웃(AUTH-6)은 보류라 토큰만 지운다 */
  function signOut() {
    signedOutRef.current = true;
    setToken(null);
    setUser(null);
    router.replace("/login");
  }

  /** 지금 주소로 돌아오도록 ①로 보낸다 */
  function goToLogin() {
    if (signedOutRef.current) {
      router.replace("/login");
      return;
    }
    setToken(null);
    setUser(null);
    const next = window.location.pathname + window.location.search;
    router.replace("/login?next=" + encodeURIComponent(next));
  }

  /**
   * 인증 오류면 처리하고 true를 돌려준다 (api-spec 2.4).
   * UNAUTHENTICATED(토큰 없음·만료·위조) → 토큰을 지우고 ①, EMAIL_NOT_VERIFIED → ③
   */
  function handleAuthError(error) {
    if (error.code === "UNAUTHENTICATED") {
      goToLogin();
      return true;
    }
    if (error.code === "EMAIL_NOT_VERIFIED") {
      router.replace("/verify-email");
      return true;
    }
    return false;
  }

  const value = { token, user, signIn, signOut, goToLogin, handleAuthError };
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}

/** 로그인이 필요한 화면에서 쓴다. 토큰이 없으면(새로고침 포함) ①로 보낸다 */
export function useRequireLogin() {
  const auth = useAuth();
  useEffect(() => {
    if (auth.token === null) {
      auth.goToLogin();
    }
  }, [auth.token]);
  return auth;
}
