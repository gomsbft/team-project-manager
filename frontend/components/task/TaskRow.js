"use client";

// 업무 줄 하나 (design-guide 4.1 업무 줄, 4.2 남은 날짜 칩, 4.3 상태 칩, 4.4 사람 표시). 누르면 ⑪

import Link from "next/link";
import { useRouter } from "next/navigation";

export const SIZE_LABELS = { SMALL: "작음", MEDIUM: "보통", LARGE: "큼" };
export const END_LABELS = { INCOMPLETE: "미완료", STOPPED: "중단" };

/** "2026-12-23" → "12/23" */
export function formatDay(date) {
  const parts = date.split("-");
  return Number(parts[1]) + "/" + Number(parts[2]);
}

export function DueMark({ due }) {
  if (due.status === "OVERDUE") {
    const text = -due.daysLeft + "일 지남";
    return <span className="chip chip--overdue" aria-label={"지연, " + text}>{text}</span>;
  }
  if (due.status === "SOON") {
    const text = due.daysLeft === 0 ? "오늘 마감" : "D-" + due.daysLeft;
    return <span className="chip chip--soon" aria-label={"마감 임박, " + text}>{text}</span>;
  }
  if (due.status === "NORMAL") {
    return <span className="task-dday">D-{due.daysLeft}</span>;
  }
  return null;   // 마감일 없음, 완료, 종료됨
}

export function PersonName({ person, emptyText }) {
  if (person === null) {
    return <>{emptyText}</>;
  }
  return <Assignee assignee={person} />;
}

function Assignee({ assignee }) {
  if (assignee === null) {
    return <>담당자 미정</>;
  }
  if (assignee.state === "WITHDRAWN") {
    return <span className="chip chip--left">탈퇴한 사용자</span>;
  }
  if (assignee.state === "LEFT_TEAM") {
    return <>{assignee.name} <span className="chip chip--left">나간 팀원</span></>;
  }
  if (assignee.state === "REMOVED_PARTICIPANT") {
    return <>{assignee.name} <span className="chip chip--left">제외된 참여자</span></>;
  }
  return <>{assignee.name}</>;
}

export default function TaskRow({ task }) {
  const router = useRouter();
  const href = `/projects/${task.projectId}/tasks/${task.id}`;

  // 줄 어디를 눌러도 ⑪로 간다. 키보드는 제목 링크로 이동한다
  return (
    <li className="task-row" onClick={() => router.push(href)}>
      <div className="task-date">
        <span className="task-day">{task.due.date === null ? "—" : formatDay(task.due.date)}</span>
        <DueMark due={task.due} />
      </div>
      <div className="task-main">
        <p className="task-title">
          <Link href={href} onClick={(event) => event.stopPropagation()}>{task.title}</Link>
          {task.flags.includes("CHANGES_REQUESTED") && <> <span className="chip chip--revise">수정 요청</span></>}
          {task.endLabel !== null && <> <span className="chip chip--ended">{END_LABELS[task.endLabel]}</span></>}
          {task.status === "DONE" && <> <span className="chip chip--done">완료</span></>}
        </p>
        <p className="task-meta">
          <Assignee assignee={task.assignee} />
          {task.size !== null && <> · {SIZE_LABELS[task.size]}</>}
        </p>
      </div>
    </li>
  );
}
