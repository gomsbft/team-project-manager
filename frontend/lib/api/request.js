// 공통 API 요청. 화면은 lib/api/*의 함수만 부르고 URL과 오류 형식을 직접 다루지 않는다 (architecture 5장).

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL;

const CONNECTION_ERROR_MESSAGE = "서버에 연결할 수 없어요";
const UNKNOWN_ERROR_MESSAGE = "요청을 처리하지 못했어요. 잠시 후 다시 시도해 주세요";

/** 실패한 요청. status는 HTTP 상태 코드, code는 api-spec 2.4의 오류 코드 */
export class ApiError extends Error {
  constructor(status, code, message, fields, details) {
    super(message);
    this.status = status;
    this.code = code;
    this.fields = fields;
    this.details = details;
  }
}

/**
 * options: { method, body, token }
 * token이 있으면 Authorization: Bearer 헤더로 보낸다. 쿠키는 쓰지 않는다.
 * 인증 오류의 화면 이동은 AuthContext의 handleAuthError가 맡는다.
 */
export async function request(path, options) {
  const headers = {};
  if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
  }
  if (options.token) {
    headers["Authorization"] = "Bearer " + options.token;
  }

  let response;
  try {
    response = await fetch(API_BASE_URL + path, {
      method: options.method,
      headers: headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch (error) {
    throw new ApiError(0, null, CONNECTION_ERROR_MESSAGE, null, null);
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
  if (!body || !body.code || !body.message) {
    throw new ApiError(response.status, null, UNKNOWN_ERROR_MESSAGE, null, null);
  }
  throw new ApiError(response.status, body.code, body.message, body.fields || null, body.details || null);
}

/** 입력값 오류면 첫 항목 문구, 그 밖에는 서버의 문구 */
export function firstErrorMessage(error) {
  if (error.code === "VALIDATION" && error.fields && error.fields.length > 0) {
    return error.fields[0].message;
  }
  return error.message;
}
