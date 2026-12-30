// 프로젝트 API (api-spec 7장)

import { request } from "@/lib/api/request";

/** PROJ-12 현재 참여자 목록. UserRef 배열 (W5 검토자 후보) */
export function getParticipants(token, projectId) {
  return request(`/api/projects/${projectId}/participants`, { method: "GET", token: token });
}
