"use client";

// ⑪ 업무 상세 (ui-spec ⑪, prototype #s-task-review·#s-task-start).
// 버튼은 TASK-2가 준 actions로만 보여 준다. 권한과 상태는 서버가 다시 확인한다.

import { useEffect, useRef, useState } from "react";
import Link from "next/link";

import ConfirmDialog from "@/components/common/ConfirmDialog";
import ReasonDialog from "@/components/common/ReasonDialog";
import Sheet from "@/components/common/Sheet";
import ReviewerDialog from "@/components/task/ReviewerDialog";
import { DueMark, END_LABELS, PersonName, SIZE_LABELS, formatDay } from "@/components/task/TaskRow";
import { getParticipants } from "@/lib/api/projects";
import { firstErrorMessage } from "@/lib/api/request";
import {
  cancelReview,
  completeTask,
  getTaskDetail,
  reopenTask,
  requestChanges,
  requestReview,
  startTask,
} from "@/lib/api/tasks";
import { useRequireLogin } from "@/lib/auth/AuthContext";

const STEPS = [
  { status: "TODO", label: "할 일" },
  { status: "IN_PROGRESS", label: "진행 중" },
  { status: "IN_REVIEW", label: "검토 중" },
  { status: "DONE", label: "완료" },
];

const STALE_MESSAGE = "업무가 바뀌었어요. 새로 불러올게요";

export default function TaskDetail({ projectId, taskId }) {
  const { token, user, handleAuthError } = useRequireLogin();

  const [task, setTask] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [dialog, setDialog] = useState(null);   // null, "more", "review", "cancelReview", "completeAlone", "changes", "reopen"
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState("");
  const [dialogError, setDialogError] = useState("");
  const [dialogFieldError, setDialogFieldError] = useState("");
  const [candidates, setCandidates] = useState(null);
  const [candidatesError, setCandidatesError] = useState("");

  // 화면이 다시 그려지기 전에 두 번 눌러도 요청이 한 번만 가도록 한다
  const busyRef = useRef(false);

  async function loadTask() {
    try {
      const detail = await getTaskDetail(token, taskId);
      setTask(detail);
      setLoadError(null);
    } catch (error) {
      if (handleAuthError(error)) {
        return;
      }
      setLoadError(error);
    }
  }

  useEffect(() => {
    if (token !== null) {
      loadTask();
    }
  }, [taskId, token]);

  function openDialog(name) {
    setDialog(name);
    setDialogError("");
    setDialogFieldError("");
    setActionError("");
  }

  function closeDialog() {
    if (!busy) {
      setDialog(null);
    }
  }

  async function openReviewerDialog() {
    openDialog("review");
    setCandidates(null);
    setCandidatesError("");
    try {
      const people = await getParticipants(token, task.projectId);
      // 담당자를 뺀 참여자 (ui-spec W5)
      const others = [];
      for (const person of people) {
        if (task.assignee === null || person.id !== task.assignee.id) {
          others.push(person);
        }
      }
      setCandidates(others);
    } catch (error) {
      if (handleAuthError(error)) {
        return;
      }
      setCandidates([]);
      setCandidatesError(error.message);
    }
  }

  /**
   * 상태 변경 요청을 보낸다. 성공하면 업무를 다시 불러오고 창을 닫는다.
   * 실패하면 화면의 업무는 그대로 두고 오류를 보여 준다. 버전이 달라졌으면(STALE) 안내 후 다시 불러온다.
   */
  async function runAction(send) {
    if (busyRef.current) {
      return;
    }
    busyRef.current = true;
    setBusy(true);
    setActionError("");
    setDialogError("");
    setDialogFieldError("");

    try {
      await send();
      setDialog(null);
      await loadTask();
    } catch (error) {
      if (handleAuthError(error)) {
        return;
      }
      if (error.code === "STALE") {
        setDialog(null);
        setActionError(STALE_MESSAGE);
        await loadTask();
      } else if (dialog !== null && dialog !== "more") {
        if (error.code === "VALIDATION" && error.fields && error.fields.length > 0) {
          setDialogFieldError(error.fields[0].message);
        } else {
          setDialogError(firstErrorMessage(error));
        }
      } else {
        setActionError(firstErrorMessage(error));
      }
    } finally {
      busyRef.current = false;
      setBusy(false);
    }
  }

  if (token === null) {
    return null;
  }

  const backHref = `/projects/${projectId}`;

  if (loadError !== null) {
    const message = loadError.status === 404 ? "찾을 수 없거나 볼 수 없는 화면이에요" : loadError.message;
    return (
      <div className="screen screen--app">
        <header className="topbar">
          <Link className="icon-btn" href={backHref} aria-label="뒤로">‹</Link>
          <span className="topbar-title">업무</span>
          <span className="icon-btn" aria-hidden="true"></span>
        </header>
        <div className="screen-body screen-body--center">
          <p className={loadError.status === 404 ? "empty-text" : "field-error"} role="alert">{message}</p>
        </div>
      </div>
    );
  }

  if (task === null) {
    return (
      <div className="screen screen--app">
        <header className="topbar">
          <Link className="icon-btn" href={backHref} aria-label="뒤로">‹</Link>
          <span className="topbar-title">업무</span>
          <span className="icon-btn" aria-hidden="true"></span>
        </header>
        <div className="screen-body">
          <p className="empty-text">업무를 불러오고 있어요</p>
        </div>
      </div>
    );
  }

  const actions = task.actions;
  const isAssignee = user !== null && task.assignee !== null && task.assignee.id === user.id;
  const version = task.version;

  // 아래 고정 영역 (ui-spec ⑪ 버튼 배치). 완료 되돌리기는 더 보기 메뉴에 둔다
  const barButtons = [];
  if (actions.cancelReview) {
    barButtons.push(
      <button key="cancelReview" className="btn btn--secondary btn--grow" type="button" disabled={busy}
              onClick={() => openDialog("cancelReview")}>검토 요청 취소</button>
    );
  }
  if (actions.requestChanges) {
    barButtons.push(
      <button key="changes" className="btn btn--secondary" type="button" disabled={busy}
              onClick={() => openDialog("changes")}>수정 요청</button>
    );
  }
  if (actions.start) {
    barButtons.push(
      <button key="start" className={busy ? "btn btn--primary btn--grow is-disabled" : "btn btn--primary btn--grow"}
              type="button" disabled={busy} aria-busy={busy}
              onClick={() => runAction(() => startTask(token, task.id, version))}>시작</button>
    );
  }
  if (actions.requestReview) {
    barButtons.push(
      <button key="review" className="btn btn--primary btn--grow" type="button" disabled={busy}
              onClick={openReviewerDialog}>검토 요청</button>
    );
  }
  if (actions.complete) {
    if (task.status === "IN_PROGRESS") {
      // 다른 참여자가 없어 검토 없이 완료 → W8
      barButtons.push(
        <button key="complete" className="btn btn--primary btn--grow" type="button" disabled={busy}
                onClick={() => openDialog("completeAlone")}>완료</button>
      );
    } else {
      barButtons.push(
        <button key="complete" className={busy ? "btn btn--primary btn--grow is-disabled" : "btn btn--primary btn--grow"}
                type="button" disabled={busy} aria-busy={busy}
                onClick={() => runAction(() => completeTask(token, task.id, version))}>완료</button>
      );
    }
  }
  const hasMoreMenu = Boolean(actions.reopen);
  const locked = task.projectStatus === "CLOSING" || task.projectStatus === "CLOSED";

  return (
    <div className="screen screen--app">
      <header className="topbar">
        <Link className="icon-btn" href={backHref} aria-label="뒤로">‹</Link>
        <span className="topbar-title">업무</span>
        {hasMoreMenu
          ? <button className="icon-btn" type="button" aria-label="더 보기" aria-haspopup="dialog"
                    onClick={() => openDialog("more")}>⋯</button>
          : <span className="icon-btn" aria-hidden="true"></span>}
      </header>
      {task.projectStatus === "CLOSING" && <div className="notice">종료 승인을 기다리는 동안 업무를 바꿀 수 없어요</div>}
      {task.projectStatus === "CLOSED" && <div className="notice">종료한 프로젝트예요. 내용을 볼 수만 있어요</div>}

      <div className="screen-body screen-body--with-bar">
        {task.endLabel !== null
          ? <p className="status-sentence"><span className="chip chip--ended">{END_LABELS[task.endLabel]}</span></p>
          : <Stepper status={task.status} />}
        <StatusSentence task={task} isAssignee={isAssignee} />

        <h3 className="detail-title">{task.title}</h3>
        {task.description && <p className="detail-desc">{task.description}</p>}

        <dl className="info-list">
          <div><dt>담당자</dt><dd><PersonName person={task.assignee} emptyText="담당자 미정" /></dd></div>
          <div>
            <dt>마감일</dt>
            <dd>{task.due.date === null ? "—" : formatDay(task.due.date)} <DueMark due={task.due} /></dd>
          </div>
          <div><dt>크기</dt><dd>{task.size === null ? "—" : SIZE_LABELS[task.size]}</dd></div>
          <div><dt>검토자</dt><dd><PersonName person={task.reviewer} emptyText="—" /></dd></div>
          <div><dt>등록한 사람</dt><dd><PersonName person={task.createdBy} emptyText="—" /></dd></div>
          {task.feedback !== null && (
            <div>
              <dt>{task.feedback.type === "CHANGES" ? "수정 요청 이유" : "되돌린 이유"}</dt>
              <dd>{task.feedback.reason}</dd>
            </div>
          )}
        </dl>

        {actionError && <p className="field-error" role="alert">{actionError}</p>}
      </div>

      {!locked && barButtons.length > 0 && <footer className="action-bar">{barButtons}</footer>}

      {dialog === "more" && (
        <Sheet title="더 보기" titleId="more-title" onClose={closeDialog}>
          <button className="btn btn--text btn--block" type="button" onClick={() => openDialog("reopen")}>완료 되돌리기</button>
        </Sheet>
      )}
      {dialog === "review" && (
        <ReviewerDialog
          taskTitle={task.title}
          candidates={candidates}
          loadError={candidatesError}
          busy={busy}
          fieldError={dialogFieldError}
          errorMessage={dialogError}
          onSubmit={(reviewerId) => runAction(() => requestReview(token, task.id, reviewerId, version))}
          onClose={closeDialog}
        />
      )}
      {dialog === "cancelReview" && (
        <ConfirmDialog
          title="검토 요청 취소"
          sentence="검토 요청을 취소하면 '진행 중'으로 돌아가요"
          confirmLabel="검토 요청 취소"
          danger={false}
          busy={busy}
          errorMessage={dialogError}
          onConfirm={() => runAction(() => cancelReview(token, task.id, version))}
          onClose={closeDialog}
        />
      )}
      {dialog === "completeAlone" && (
        <ConfirmDialog
          title="검토 없이 완료"
          sentence="다른 참여자가 없어 검토 없이 '완료'로 바꿔요"
          confirmLabel="완료"
          danger={false}
          busy={busy}
          errorMessage={dialogError}
          onConfirm={() => runAction(() => completeTask(token, task.id, version))}
          onClose={closeDialog}
        />
      )}
      {dialog === "changes" && (
        <ReasonDialog
          title="수정 요청"
          busy={busy}
          fieldError={dialogFieldError}
          errorMessage={dialogError}
          onSubmit={(reason) => runAction(() => requestChanges(token, task.id, reason, version))}
          onClose={closeDialog}
        />
      )}
      {dialog === "reopen" && (
        <ReasonDialog
          title="완료 되돌리기"
          busy={busy}
          fieldError={dialogFieldError}
          errorMessage={dialogError}
          onSubmit={(reason) => runAction(() => reopenTask(token, task.id, reason, version))}
          onClose={closeDialog}
        />
      )}
    </div>
  );
}

/** 진행 단계 `할 일 ── 진행 중 ── 검토 중 ── 완료` */
function Stepper({ status }) {
  let currentIndex = 0;
  for (let i = 0; i < STEPS.length; i++) {
    if (STEPS[i].status === status) {
      currentIndex = i;
    }
  }
  return (
    <ol className="stepper" aria-label="진행 단계">
      {STEPS.map((step, index) => {
        if (index < currentIndex) {
          return <li key={step.status} className="step is-done">{step.label}</li>;
        }
        if (index === currentIndex) {
          return <li key={step.status} className="step is-current" aria-current="step">{step.label}</li>;
        }
        return <li key={step.status} className="step">{step.label}</li>;
      })}
    </ol>
  );
}

/** 지금 상황 문장 (ui-spec ⑪) */
function StatusSentence({ task, isAssignee }) {
  if (task.endLabel !== null) {
    return null;
  }
  if (task.assignee === null) {
    return <p className="status-sentence">아직 담당자가 없어요</p>;
  }
  const name = task.assignee.name;
  if (task.status === "TODO") {
    return <p className="status-sentence">{isAssignee ? "시작할 준비가 됐어요" : name + "님이 시작하기를 기다리고 있어요"}</p>;
  }
  if (task.status === "IN_PROGRESS") {
    if (task.flags.includes("CHANGES_REQUESTED")) {
      return <p className="status-sentence">수정 요청을 받았어요</p>;
    }
    return <p className="status-sentence">{name}님이 진행하고 있어요</p>;
  }
  if (task.status === "IN_REVIEW") {
    const reviewerName = task.reviewer === null ? "검토자" : task.reviewer.name + "님";
    return <p className="status-sentence status-sentence--review">{reviewerName}의 검토를 기다리고 있어요</p>;
  }
  return <p className="status-sentence">완료한 업무예요</p>;
}
