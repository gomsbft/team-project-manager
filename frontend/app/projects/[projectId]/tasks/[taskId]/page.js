import { Suspense } from "react";

import TaskDetail from "@/components/task/TaskDetail";

// ⑪ 업무 상세 (TASK-2, 상태 변경 TASK-6~11)
// 주소의 값은 요청 때 정해지므로 Suspense 안에서 읽는다 (next.config의 cacheComponents)
export default function TaskPage({ params }) {
  return (
    <Suspense fallback={null}>
      <TaskDetailWithIds params={params} />
    </Suspense>
  );
}

async function TaskDetailWithIds({ params }) {
  const { projectId, taskId } = await params;
  return <TaskDetail projectId={projectId} taskId={taskId} />;
}
