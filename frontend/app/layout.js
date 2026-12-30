import "@/styles/globals.css";

import { AuthProvider } from "@/lib/auth/AuthContext";

export const metadata = {
  title: "팀플랜",
  description: "팀 프로젝트의 업무 분담과 진행 상황을 관리하는 서비스",
};

export default function RootLayout({ children }) {
  return (
    <html lang="ko">
      <body>
        <AuthProvider>{children}</AuthProvider>
      </body>
    </html>
  );
}
