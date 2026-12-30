// 업무 API (api-spec 9장). 화면은 URL과 오류 형식을 직접 다루지 않고 이 함수만 부른다.

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL;

const CONNECTION_ERROR_MESSAGE = "서버에 연결할 수 없어요";
const UNKNOWN_ERROR_MESSAGE = "요청을 처리하지 못했어요. 잠시 후 다시 시도해 주세요";

/** 실패한 요청. status는 HTTP 상태 코드, code는 api-spec 2.4의 오류 코드 */
export class ApiError extends Error {
  constructor(status, code, message, fields) {
    super(message);
    this.status = status;
    this.code = code;
    this.fields = fields;
  }
}

async function request(path, options) {
  let response;
  try {
    response = await fetch(API_BASE_URL + path, options);
  } catch (error) {
    throw new ApiError(0, null, CONNECTION_ERROR_MESSAGE, null);
  }

  if (response.ok) {
    return response.json();
  }

  // api-spec 2.4 형식이 아니면(예: 서버 내부 오류) 공통 문구를 쓴다
  let body = null;
  try {
    body = await response.json();
  } catch (error) {
    body = null;
  }
  if (body && body.code && body.message) {
    throw new ApiError(response.status, body.code, body.message, body.fields || null);
  }
  throw new ApiError(response.status, null, UNKNOWN_ERROR_MESSAGE, null);
}

/** TASK-12 업무 목록. TaskRow 배열을 돌려준다 */
export function getProjectTasks(projectId) {
  return request(`/api/projects/${projectId}/tasks`, { method: "GET" });
}

/** TASK-1 업무 등록. 등록한 업무의 TaskRow를 돌려준다 */
export function createTask(projectId, title) {
  return request(`/api/projects/${projectId}/tasks`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ title: title }),
  });
}
