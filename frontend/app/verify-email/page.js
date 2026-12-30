import Link from "next/link";

// ③ 메일 인증 안내 (임시). 메일 발송(AUTH-2, AUTH-3)은 다음 단계에서 구현한다
export default function VerifyEmailPage() {
  return (
    <div className="screen screen--app">
      <header className="topbar">
        <span className="topbar-title">메일 인증</span>
      </header>
      <div className="screen-body screen-body--center">
        <p className="empty-text">메일 인증은 다음 단계에서 제공돼요</p>
        <Link className="btn btn--text" href="/login">로그인으로</Link>
      </div>
    </div>
  );
}
