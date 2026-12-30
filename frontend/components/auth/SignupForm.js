"use client";

// ② 가입 (ui-spec ②, prototype #s-signup)

import { useRef, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";

import { signup } from "@/lib/api/auth";
import { useAuth } from "@/lib/auth/AuthContext";

const PASSWORD_RULE = "영문과 숫자를 섞어 8자 이상";

export default function SignupForm() {
  const router = useRouter();
  const { signIn } = useAuth();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [name, setName] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [errorMessage, setErrorMessage] = useState("");

  const submittingRef = useRef(false);

  async function handleSubmit(event) {
    event.preventDefault();
    if (submittingRef.current) {
      return;
    }
    submittingRef.current = true;
    setSubmitting(true);
    setFieldErrors({});
    setErrorMessage("");

    try {
      const result = await signup(email.trim(), password, name);
      signIn(result.accessToken, result.user);
      // 가입한 계정은 메일 인증 전이므로 ③으로 간다
      router.replace("/verify-email");
    } catch (error) {
      if (error.fields && error.fields.length > 0) {
        const errors = {};
        for (const field of error.fields) {
          if (!errors[field.field]) {
            errors[field.field] = field.message;
          }
        }
        setFieldErrors(errors);
      } else {
        setErrorMessage(error.message);
      }
      submittingRef.current = false;
      setSubmitting(false);
    }
  }

  return (
    <div className="screen screen--app">
      <header className="topbar">
        <Link className="icon-btn" href="/login" aria-label="뒤로">‹</Link>
        <span className="topbar-title">가입</span>
        <span className="icon-btn" aria-hidden="true"></span>
      </header>
      <div className="screen-body">
        <form className="form" onSubmit={handleSubmit} noValidate>
          <label className="field">
            <span className="field-label">이메일</span>
            <input
              className={fieldErrors.email ? "input input--error" : "input"}
              type="email"
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              disabled={submitting}
              aria-invalid={fieldErrors.email ? "true" : "false"}
              aria-describedby={fieldErrors.email ? "signup-email-error" : undefined}
            />
            {fieldErrors.email && <span className="field-error" id="signup-email-error">{fieldErrors.email}</span>}
          </label>
          <label className="field">
            <span className="field-label">비밀번호</span>
            <input
              className={fieldErrors.password ? "input input--error" : "input"}
              type="password"
              autoComplete="new-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              disabled={submitting}
              aria-invalid={fieldErrors.password ? "true" : "false"}
              aria-describedby="signup-password-rule"
            />
            {/* 조건은 늘 보이고, 맞지 않으면 오류로 바뀐다 (ui-spec ②) */}
            {fieldErrors.password
              ? <span className="field-error" id="signup-password-rule">{fieldErrors.password}</span>
              : <span className="field-hint" id="signup-password-rule">{PASSWORD_RULE}</span>}
          </label>
          <label className="field">
            <span className="field-label">팀원에게 보일 이름</span>
            <input
              className={fieldErrors.name ? "input input--error" : "input"}
              type="text"
              autoComplete="nickname"
              value={name}
              onChange={(event) => setName(event.target.value)}
              disabled={submitting}
              aria-invalid={fieldErrors.name ? "true" : "false"}
              aria-describedby={fieldErrors.name ? "signup-name-error" : undefined}
            />
            {fieldErrors.name && <span className="field-error" id="signup-name-error">{fieldErrors.name}</span>}
          </label>
          {errorMessage && <p className="field-error" role="alert">{errorMessage}</p>}
          <button
            className={submitting ? "btn btn--primary btn--block is-disabled" : "btn btn--primary btn--block"}
            type="submit"
            disabled={submitting}
            aria-busy={submitting}
          >
            가입하기
          </button>
        </form>
        <div className="link-row link-row--spaced">
          <Link className="btn btn--text" href="/login">로그인으로</Link>
        </div>
      </div>
    </div>
  );
}
