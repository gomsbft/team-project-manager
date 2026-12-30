"use client";

// 공통 메뉴 (ui-spec 3.3): [로그아웃] → W8 확인 후 ①.
// [개인정보 안내·문의](⑥)는 화면이 아직 없어 넣지 않았다.

import { useState } from "react";

import ConfirmDialog from "@/components/common/ConfirmDialog";
import Sheet from "@/components/common/Sheet";
import { useAuth } from "@/lib/auth/AuthContext";

export default function AppMenu() {
  const { signOut } = useAuth();
  const [open, setOpen] = useState(null);   // null, "menu", "logout"

  return (
    <>
      <button className="btn btn--text btn--sm" type="button" onClick={() => setOpen("menu")} aria-haspopup="dialog">
        메뉴
      </button>
      {open === "menu" && (
        <Sheet title="메뉴" titleId="menu-title" onClose={() => setOpen(null)}>
          <button className="btn btn--text btn--block" type="button" onClick={() => setOpen("logout")}>로그아웃</button>
        </Sheet>
      )}
      {open === "logout" && (
        <ConfirmDialog
          title="로그아웃"
          sentence="로그아웃하면 다시 로그인해야 팀 화면을 볼 수 있어요"
          confirmLabel="로그아웃"
          danger={false}
          busy={false}
          errorMessage=""
          onConfirm={signOut}
          onClose={() => setOpen(null)}
        />
      )}
    </>
  );
}
