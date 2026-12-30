"use client";

// W5 검토자 선택 (ui-spec W5): 담당자를 뺀 참여자 중 선택, [검토 요청]. 고르지 않으면 누를 수 없다

import { useState } from "react";

import Sheet from "@/components/common/Sheet";

export default function ReviewerDialog({ taskTitle, candidates, loadError, busy, fieldError, errorMessage, onSubmit, onClose }) {
  const [reviewerId, setReviewerId] = useState("");

  const disabled = busy || reviewerId === "";

  function handleSubmit(event) {
    event.preventDefault();
    if (disabled) {
      return;
    }
    onSubmit(Number(reviewerId));
  }

  return (
    <Sheet title={taskTitle} titleId="reviewer-title" onClose={onClose} closeDisabled={busy}>
      <form className="form" onSubmit={handleSubmit} noValidate>
        <label className="field">
          <span className="field-label">검토자</span>
          <select
            className={fieldError ? "input input--error" : "input"}
            value={reviewerId}
            onChange={(event) => setReviewerId(event.target.value)}
            disabled={busy || candidates === null}
            aria-invalid={fieldError ? "true" : "false"}
            aria-describedby={fieldError ? "reviewer-error" : undefined}
          >
            <option value="">{candidates === null && !loadError ? "참여자를 불러오고 있어요" : "선택하세요"}</option>
            {candidates !== null && candidates.map((person) => (
              <option key={person.id} value={person.id}>{person.name}</option>
            ))}
          </select>
          {fieldError && <span className="field-error" id="reviewer-error">{fieldError}</span>}
        </label>
        {loadError && <p className="field-error" role="alert">{loadError}</p>}
        {errorMessage && <p className="field-error" role="alert">{errorMessage}</p>}
        <button
          className={disabled ? "btn btn--primary btn--block is-disabled" : "btn btn--primary btn--block"}
          type="submit"
          disabled={disabled}
          aria-busy={busy}
        >
          검토 요청
        </button>
      </form>
    </Sheet>
  );
}
