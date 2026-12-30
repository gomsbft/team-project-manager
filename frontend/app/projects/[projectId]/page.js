import { Suspense } from "react";

import ProjectTasks from "@/components/task/ProjectTasks";

// ⑩ 프로젝트 화면 중 업무 구역 (TASK-1 등록, TASK-12 목록)
// 주소의 projectId는 요청 때 정해지므로 Suspense 안에서 읽는다 (next.config의 cacheComponents)
export default function ProjectPage({ params }) {
  return (
    <Suspense fallback={null}>
      <ProjectTasksWithId params={params} />
    </Suspense>
  );
}

async function ProjectTasksWithId({ params }) {
  const { projectId } = await params;
  return <ProjectTasks projectId={projectId} />;
}
