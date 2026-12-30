"use client";

// W6 이유 입력 (ui-spec W6): 이유(필수, 500자까지), [보내기]

import { useState } from "react";

import Sheet from "@/components/common/Sheet";

const MAX_REASON_LENGTH = 500;

export default function ReasonDialog({ title, busy, fieldError, errorMessage, onSubmit, onClose }) {
  const [reason, setReason] = useState("");

  const tooLong = reason.length > MAX_REASON_LENGTH;
  const empty = reason.trim().length === 0;
  const disabled = busy || empty || tooLong;

  let message = fieldError;
  if (tooLong) {
    message = "500자까지 입력할 수 있어요";
  }

  function handleSubmit(event) {
    event.preventDefault();
    if (disabled) {
      return;
    }
    onSubmit(reason.trim());
  }

  return (
    <Sheet title={title} titleId="reason-title" onClose={onClose} closeDisabled={busy}>
      <form className="form" onSubmit={handleSubmit} noValidate>
        <label className="field">
          <span className="field-label">이유</span>
          <textarea
            className={message ? "input input--error" : "input"}
            rows={4}
            value={reason}
            onChange={(event) => setReason(event.target.value)}
            disabled={busy}
            aria-invalid={message ? "true" : "false"}
            aria-describedby={message ? "reason-error" : undefined}
          />
          {message && <span className="field-error" id="reason-error">{message}</span>}
        </label>
        {errorMessage && <p className="field-error" role="alert">{errorMessage}</p>}
        <button
          className={disabled ? "btn btn--primary btn--block is-disabled" : "btn btn--primary btn--block"}
          type="submit"
          disabled={disabled}
          aria-busy={busy}
        >
          보내기
        </button>
      </form>
    </Sheet>
  );
}
