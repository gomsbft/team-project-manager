import { Suspense } from "react";

import LoginForm from "@/components/auth/LoginForm";

// ① 로그인. 주소의 next(돌아갈 화면)를 읽으므로 Suspense 안에 둔다 (next.config의 cacheComponents)
export default function LoginPage() {
  return (
    <Suspense fallback={null}>
      <LoginForm />
    </Suspense>
  );
}
