"use client";

// 작은 창의 공통 틀 (design-guide 4.10, prototype .overlay·.sheet). Esc나 바깥을 누르면 닫는다.

import { useEffect } from "react";

export default function Sheet({ title, titleId, onClose, closeDisabled, children }) {
  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === "Escape" && !closeDisabled) {
        onClose();
      }
    }
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [onClose, closeDisabled]);

  function handleOverlayClick() {
    if (!closeDisabled) {
      onClose();
    }
  }

  return (
    <>
      <div className="overlay" onClick={handleOverlayClick} aria-hidden="true"></div>
      <div className="sheet" role="dialog" aria-modal="true" aria-labelledby={titleId}>
        <div className="sheet-head">
          <h3 className="sheet-title" id={titleId}>{title}</h3>
          <button className="icon-btn" type="button" aria-label="닫기" onClick={onClose} disabled={closeDisabled}>×</button>
        </div>
        {children}
      </div>
    </>
  );
}
