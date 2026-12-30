"use client";

// ⑩ 프로젝트 화면의 업무 구역: 업무 추가 입력란과 상태 묶음 목록 (ui-spec ⑩, design-guide 3.2)

import { useEffect, useRef, useState } from "react";

import AppMenu from "@/components/common/AppMenu";
import TaskRow from "@/components/task/TaskRow";
import { firstErrorMessage } from "@/lib/api/request";
import { createTask, getProjectTasks } from "@/lib/api/tasks";
import { useRequireLogin } from "@/lib/auth/AuthContext";

const GROUPS = [
  { status: "TODO", title: "할 일" },
  { status: "IN_PROGRESS", title: "진행 중" },
  { status: "IN_REVIEW", title: "검토 중" },
  { status: "DONE", title: "완료" },
];

export default function ProjectTasks({ projectId }) {
  const { token, handleAuthError } = useRequireLogin();
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState(null);
  const [title, setTitle] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState("");

  // 화면이 다시 그려지기 전에 두 번 눌러도 요청이 한 번만 가도록 바로 바뀌는 값으로 한 번 더 막는다
  const submittingRef = useRef(false);
  const inputRef = useRef(null);

  async function loadTasks() {
    try {
      const rows = await getProjectTasks(token, projectId);
      setTasks(rows);
      setLoadError(null);
    } catch (error) {
      if (handleAuthError(error)) {
        return;
      }
      setLoadError(error);
    } finally {
      setLoading(false);
    }
  }

  // 토큰이 없으면 useRequireLogin이 ①로 보낸다
  useEffect(() => {
    if (token !== null) {
      loadTasks();
    }
  }, [projectId, token]);

  async function handleSubmit(event) {
    event.preventDefault();
    if (submittingRef.current) {
      return;
    }
    submittingRef.current = true;
    setSubmitting(true);
    setSubmitError("");

    try {
      await createTask(token, projectId, title);
      setTitle("");
      await loadTasks();
    } catch (error) {
      if (handleAuthError(error)) {
        return;
      }
      setSubmitError(firstErrorMessage(error));
    } finally {
      submittingRef.current = false;
      setSubmitting(false);
    }
  }

  // 입력란을 잠갔다가 풀면 커서가 사라지므로 다시 둔다
  useEffect(() => {
    if (!submitting && inputRef.current) {
      inputRef.current.focus();
    }
  }, [submitting]);

  if (token === null) {
    return null;
  }

  if (loadError !== null && loadError.status === 404) {
    return (
      <div className="screen screen--app">
        <header className="topbar">
          <span className="topbar-title">팀플랜</span>
        </header>
        <div className="screen-body screen-body--center">
          <p className="empty-text">찾을 수 없거나 볼 수 없는 화면이에요</p>
        </div>
      </div>
    );
  }

  let projectName = "프로젝트";
  if (tasks.length > 0) {
    projectName = tasks[0].projectName;
  }

  const groups = [];
  for (const group of GROUPS) {
    const groupTasks = [];
    for (const task of tasks) {
      if (task.status === group.status) {
        groupTasks.push(task);
      }
    }
    if (groupTasks.length === 0) {
      continue;
    }

    const list = (
      <ul className="list">
        {groupTasks.map((task) => <TaskRow key={task.id} task={task} />)}
      </ul>
    );
    const heading = <>{group.title} <span className="count">{groupTasks.length}</span></>;

    // 완료 묶음은 처음에 접어 둔다 (design-guide 3.2)
    if (group.status === "DONE") {
      groups.push(
        <details className="group" key={group.status}>
          <summary className="group-title">{heading}</summary>
          {list}
        </details>
      );
    } else {
      groups.push(
        <div className="group" key={group.status}>
          <h4 className="group-title">{heading}</h4>
          {list}
        </div>
      );
    }
  }

  return (
    <div className="screen screen--app">
      <header className="topbar">
        <span className="topbar-title">{projectName}</span>
        <AppMenu />
      </header>
      <div className="screen-body">
        <section className="section">
          <h3 className="section-title">업무</h3>
          <form className="quick-add" onSubmit={handleSubmit} noValidate>
            <label className="sr-only" htmlFor="new-task">새 업무 제목</label>
            <input
              ref={inputRef}
              className={submitError ? "input input--error" : "input"}
              id="new-task"
              type="text"
              placeholder="업무 제목을 입력하세요"
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              disabled={submitting}
              aria-invalid={submitError ? "true" : "false"}
              aria-describedby={submitError ? "new-task-error" : undefined}
            />
            <button
              className={submitting ? "btn btn--primary is-disabled" : "btn btn--primary"}
              type="submit"
              disabled={submitting}
              aria-busy={submitting}
            >
              추가
            </button>
          </form>
          {submitError && (
            <p className="field-error" id="new-task-error" role="alert">{submitError}</p>
          )}

          {loading && <p className="empty-text">업무를 불러오고 있어요</p>}
          {!loading && loadError !== null && (
            <p className="field-error" role="alert">{loadError.message}</p>
          )}
          {!loading && loadError === null && tasks.length === 0 && (
            <p className="empty-text">아직 업무가 없어요</p>
          )}
          {!loading && loadError === null && groups}
        </section>
      </div>
    </div>
  );
}
