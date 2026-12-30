"use client";

// W8 확인 창 (ui-spec W8): 무엇이 바뀌는지 한 문장, [취소], 실행 버튼

import Sheet from "@/components/common/Sheet";

export default function ConfirmDialog({ title, sentence, confirmLabel, danger, busy, errorMessage, onConfirm, onClose }) {
  let confirmClass = danger ? "btn btn--danger btn--block" : "btn btn--primary btn--block";
  if (busy) {
    confirmClass = confirmClass + " is-disabled";
  }
  return (
    <Sheet title={title} titleId="confirm-title" onClose={onClose} closeDisabled={busy}>
      <div className="form">
        <p>{sentence}</p>
        {errorMessage && <p className="field-error" role="alert">{errorMessage}</p>}
        <button className={confirmClass} type="button" onClick={onConfirm} disabled={busy} aria-busy={busy}>
          {confirmLabel}
        </button>
        <button className="btn btn--text btn--block" type="button" onClick={onClose} disabled={busy}>취소</button>
      </div>
    </Sheet>
  );
}
