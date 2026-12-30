// 업무 API (api-spec 9장). 화면은 URL과 오류 형식을 직접 다루지 않고 이 함수만 부른다.

import { request } from "@/lib/api/request";

/** TASK-12 업무 목록. TaskRow 배열 */
export function getProjectTasks(token, projectId) {
  return request(`/api/projects/${projectId}/tasks`, { method: "GET", token: token });
}

/** TASK-1 업무 등록. 등록한 업무의 TaskRow */
export function createTask(token, projectId, title) {
  return request(`/api/projects/${projectId}/tasks`, {
    method: "POST",
    token: token,
    body: { title: title },
  });
}

/** TASK-2 업무 상세. TaskDetail */
export function getTaskDetail(token, taskId) {
  return request(`/api/tasks/${taskId}`, { method: "GET", token: token });
}

// 상태 변경 (TASK-6~11). 모두 TaskDetail을 돌려준다. version은 마지막으로 받은 업무의 version (api-spec 2.3)

export function startTask(token, taskId, version) {
  return changeStatus(token, taskId, "start", { version: version });
}

export function requestReview(token, taskId, reviewerId, version) {
  return changeStatus(token, taskId, "review-request", { reviewerId: reviewerId, version: version });
}

export function cancelReview(token, taskId, version) {
  return changeStatus(token, taskId, "review-cancel", { version: version });
}

export function completeTask(token, taskId, version) {
  return changeStatus(token, taskId, "complete", { version: version });
}

export function requestChanges(token, taskId, reason, version) {
  return changeStatus(token, taskId, "request-changes", { reason: reason, version: version });
}

export function reopenTask(token, taskId, reason, version) {
  return changeStatus(token, taskId, "reopen", { reason: reason, version: version });
}

function changeStatus(token, taskId, action, body) {
  return request(`/api/tasks/${taskId}/${action}`, { method: "POST", token: token, body: body });
}
