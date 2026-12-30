"use client";

// ① 로그인 (ui-spec ①, prototype #s-login)

import { useRef, useState } from "react";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";

import { login } from "@/lib/api/auth";
import { firstErrorMessage } from "@/lib/api/request";
import { useAuth } from "@/lib/auth/AuthContext";
import { safeNextPath } from "@/lib/auth/nextPath";

export default function LoginForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { signIn } = useAuth();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [warningMessage, setWarningMessage] = useState("");

  // 화면이 다시 그려지기 전에 두 번 눌러도 요청이 한 번만 가도록 한다
  const submittingRef = useRef(false);

  async function handleSubmit(event) {
    event.preventDefault();
    if (submittingRef.current) {
      return;
    }
    submittingRef.current = true;
    setSubmitting(true);
    setErrorMessage("");
    setWarningMessage("");

    try {
      const result = await login(email.trim(), password);
      signIn(result.accessToken, result.user);
      const user = result.user;
      // 메일 인증 전이면 ③, 아니면 왔던 화면이나 홈으로 (ui-spec ①)
      if (!user.emailVerified) {
        router.replace("/verify-email");
      } else {
        router.replace(safeNextPath(searchParams.get("next")));
      }
    } catch (error) {
      setErrorMessage(firstErrorMessage(error));
      if (error.details && error.details.remainingAttempts === 1) {
        setWarningMessage("한 번 더 틀리면 비밀번호를 재설정해야 해요");
      }
      setPassword("");
      submittingRef.current = false;
      setSubmitting(false);
    }
  }

  return (
    <div className="screen screen--app">
      <div className="screen-body screen-body--center">
        <p className="logo-box">팀플랜</p>
        <form className="form" onSubmit={handleSubmit} noValidate>
          <label className="field">
            <span className="field-label">이메일</span>
            <input
              className="input"
              type="email"
              placeholder="name@example.com"
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              disabled={submitting}
            />
          </label>
          <label className="field">
            <span className="field-label">비밀번호</span>
            <input
              className="input"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              disabled={submitting}
            />
          </label>
          {errorMessage && <p className="field-error" role="alert">{errorMessage}</p>}
          {warningMessage && <p className="field-hint">{warningMessage}</p>}
          <button
            className={submitting ? "btn btn--primary btn--block is-disabled" : "btn btn--primary btn--block"}
            type="submit"
            disabled={submitting}
            aria-busy={submitting}
          >
            로그인
          </button>
        </form>
        <div className="link-row">
          <Link className="btn btn--text" href="/signup">가입하기</Link>
        </div>
      </div>
    </div>
  );
}
