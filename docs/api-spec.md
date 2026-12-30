# 팀플랜 첫 버전 REST API 명세

- 작성일: 2026-12-23
- 상태: 초안
- 기준 문서: `docs/prd.md`, `docs/features.md`(기능 22개, 5장 권한, 6장 정책 P1~P34), `docs/ui-spec.md`, `docs/erd.md`, `docs/architecture.md`, `prototype/`

이 문서는 첫 버전의 REST API를 정한다. 기능과 정책은 기준 문서를 따르며, 각 API의 "규칙"에 근거(P번호, 기능 번호)를 적었다. 테이블과 컬럼은 `docs/erd.md`를 따른다.

## 1. 결정 사항 (2026-12-23)

| 항목 | 결정 |
|---|---|
| 종료 승인 대기(CLOSING) 중 프로젝트 정보 수정 | 막는다. 고치려면 종료 요청을 취소한다 |
| 떠나는 사람이 만든 승인 대기·거절된 프로젝트 | 내보내기·나가기·탈퇴 때 함께 삭제한다. 나가기를 막는 "맡은 일"에는 넣지 않는다(P34) |
| 메일 다시 보내기 제한 | 같은 계정·같은 종류의 메일은 60초에 한 번 |
| 시각 형식 | ISO 8601, 한국 시간 오프셋. 예: `2026-12-22T14:30:00+09:00` |
| 날짜 형식 | `YYYY-MM-DD`. 한국 날짜 |
| 목록 페이지 나누기 | 하지 않는다 |
| JSON 필드 이름 | camelCase |
| 인증 방식 (2026-12-29) | Access JWT(30분)를 응답 본문으로 주고, 화면은 `Authorization: Bearer` 헤더로 보낸다. 쿠키와 CSRF 토큰은 쓰지 않는다. Refresh(30일 유지)는 보류 |
| 메일 인증 (2026-12-29) | 정책(2.2)은 지키고 메일 발송(AUTH-2, AUTH-3)만 보류. 가입한 계정은 메일 인증 전 상태다 |
| 참여자 목록 API (2026-12-29) | PROJ-12 `GET /api/projects/{projectId}/participants`를 둔다. PROJ-2를 부르지 않고 W5 검토자 후보를 받는다. 내용은 PROJ-2의 `participants`와 같다 |
| 업무 목록 API (2026-12-28) | TASK-12 `GET /api/projects/{projectId}/tasks`를 둔다. PROJ-2를 부르지 않고 업무 목록만 받을 수 있다. 목록 내용과 순서는 PROJ-2의 `tasks`와 같다 |

## 2. 공통 규칙

### 2.1 요청과 응답

| 항목 | 규칙 |
|---|---|
| 주소 | 모든 API는 `/api`로 시작한다. 로컬에서는 Next.js rewrites로 `http://localhost:8080`에 전달된다 |
| 형식 | 요청·응답 본문은 `application/json; charset=UTF-8` |
| 문자열 | 앞뒤 공백을 지운 뒤 검사한다. 공백만 있으면 빈 값으로 본다 |
| 선택 값 | 값이 없으면 `null`로 보낸다. 응답에서도 없는 값은 `null`이다 |
| ID | 숫자(`number`). DB의 `BIGINT id` |
| 성공 상태 코드 | 조회·변경 `200`, 생성 `201`, 본문 없는 성공 `204` |
| 목록 | 페이지를 나누지 않고 전체를 준다. 정렬은 서버가 정한다 |

### 2.2 인증과 보안

| 항목 | 규칙 |
|---|---|
| 인증 | `Authorization: Bearer <accessToken>` 헤더. Access JWT는 30분 동안 유효하고 `sub`가 회원 ID다. 쿠키는 쓰지 않는다(2026-12-29 변경) |
| 401 처리 | 화면은 토큰을 지우고 `/login?next=`로 보낸다. Refresh(AUTH-5)는 보류 |
| CSRF | 쓰지 않는다. Bearer 헤더 인증에는 필요 없다(2026-12-29 변경) |
| 메일 인증 | 인증하지 않은 계정은 `/api/auth/**`와 `/api/me`만 쓸 수 있다. 그 밖의 API는 `EMAIL_NOT_VERIFIED`를 돌려준다 |
| 팀 소속 | 현재 팀원이 아닌 팀과 그 하위(프로젝트, 업무, 신청)는 이유를 구분하지 않고 `NOT_FOUND`를 돌려준다(X1) |
| 운영자 | `/api/admin/**`는 `users.role = 'ADMIN'`만 호출할 수 있다 |

**인증 표기**

| 표기 | 뜻 |
|---|---|
| 없음 | 로그인하지 않아도 된다 |
| 로그인 | 로그인만 필요하다(메일 인증 전도 가능) |
| 인증 완료 | 로그인하고 메일 인증을 마쳐야 한다 |
| ADMIN | 운영자 계정만 |

**권한 표기**

| 표기 | 뜻 |
|---|---|
| 팀원 | 그 팀의 현재 팀원(`team_members.left_at IS NULL`) |
| 팀장 | `teams.leader_id`인 사람 |
| 참여자 | 현재 팀원이면서 `project_participants.removed_at IS NULL`인 사람 |
| 만든 사람 | `projects.creator_id`인 사람 |
| 담당자 | `tasks.assignee_id`인 사람 |
| 검토자 | `tasks.reviewer_id`인 사람 |

### 2.3 동시 수정

- 업무와 프로젝트를 바꾸는 요청은 마지막으로 받은 `version`을 함께 보낸다.
- DB의 값과 다르면 `STALE`(409)을 돌려준다. 화면은 "업무가 바뀌었어요. 새로 불러올게요"를 보여 준 뒤 다시 조회한다.
- 참여 신청과 종료 요청의 승인·거절·취소는 `version`을 받지 않는다. 대기 중(`PENDING`)이 아니면 `ALREADY_PROCESSED`(409)를 돌려준다.

### 2.4 오류 응답

```json
{
  "code": "VALIDATION",
  "message": "입력한 내용을 확인해 주세요",
  "fields": [
    { "field": "password", "message": "영문과 숫자를 섞어 8자 이상" }
  ],
  "details": null
}
```

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| code | string | Y | 아래 표의 오류 코드 |
| message | string | Y | 사용자에게 보여 줄 문구 |
| fields | array | N | `VALIDATION`일 때 항목별 문구 |
| details | object | N | 화면 처리에 필요한 추가 정보. 예: `reason`, `remainingAttempts` |

| code | HTTP | 뜻 | 화면 처리 |
|---|---|---|---|
| `VALIDATION` | 400 | 입력값이 조건에 맞지 않음 | 입력란 아래에 `fields` 표시 |
| `INVALID_CREDENTIALS` | 401 | 이메일이나 비밀번호가 맞지 않음 | ① "이메일 또는 비밀번호를 확인해 주세요" |
| `UNAUTHENTICATED` | 401 | 로그인 필요, 토큰 없음·만료·위조, 없거나 탈퇴·잠긴 회원 | ① (Refresh는 보류) |
| `EMAIL_NOT_VERIFIED` | 403 | 메일 인증 전 | ③ |
| `LOGIN_LOCKED` | 403 | 5번 연속 실패로 잠김 | ① 재설정 안내 |
| `FORBIDDEN_ACTION` | 403 | 권한이 없거나 지금 상태에서 할 수 없음. `details.reason`에 이유 코드 | 이유 안내 |
| `NOT_FOUND` | 404 | 없거나 볼 수 없음 | X1 |
| `DUPLICATE_EMAIL` | 409 | 이미 가입한 이메일 | ② 입력란 아래 안내 |
| `ALREADY_MEMBER` | 409 | 이미 팀원 | ⑤ "이미 참여한 팀이에요" |
| `ALREADY_REQUESTED` | 409 | 대기 중인 신청이 있음 | ⑤ 승인 대기 상태 |
| `ALREADY_PROCESSED` | 409 | 이미 처리되었거나 취소된 요청 | "이미 처리된 요청이에요" 후 목록 갱신 |
| `STALE` | 409 | 버전이 다름 | 안내 후 다시 조회 |
| `INVALID_LINK` | 410 | 만료되었거나 사용한 메일 링크, 쓸 수 없는 초대 코드 | ③, ④, ⑤ 안내 |
| `TOO_MANY_REQUESTS` | 429 | 60초 안에 메일을 다시 요청함 | "잠시 후 다시 시도해 주세요" |

**`FORBIDDEN_ACTION`의 `details.reason`**

| reason | 상황 | 근거 |
|---|---|---|
| `NO_PERMISSION` | 역할에 허용되지 않은 행동 | features 5장 |
| `PROJECT_NOT_ACTIVE` | 승인 전이거나 종료 대기·종료한 프로젝트에서 바꾸려 함 | P5, P16 |
| `TASK_LOCKED` | 검토 중이거나 완료한 업무를 수정·삭제하려 함 | P7, P9, P11 |
| `INVALID_TRANSITION` | PRD 7.5에 없는 상태 전이 | E1, E2 |
| `UNFINISHED_TASKS` | 끝나지 않은 업무가 있는데 "완료"로 종료하려 함 | G1 |
| `HAS_DUTIES` | 맡은 일이 있어 나갈 수 없음 | P22 |
| `LEADER_CANNOT_LEAVE` | 팀장이 나가려 함 | B5 |
| `TEAM_HAS_MEMBERS` | 다른 팀원이 있는 팀을 삭제하려 함 | P25 |
| `CLOSING_PROJECT_DUTIES` | 종료 승인 대기 프로젝트에 남은 일이 있는 사람을 내보내려 함 | P23 |
| `SUCCESSOR_REQUIRED` | 역할을 이어받을 사람을 지정하지 않음 | B3 |
| `CANNOT_REMOVE_CREATOR` | 만든 사람 자신을 제외하려 함 | P12 |
| `ROLE_REMAINING` | 탈퇴할 사람에게 팀장이나 만든 사람 역할이 남아 있음 | PRD 7.1 |

### 2.5 공통 객체

**UserRef**: 화면에 보일 사람

| 필드 | 자료형 | 필수 | 컬럼과 계산 | 설명 |
|---|---|---|---|---|
| id | number | Y | users.id | |
| name | string \| null | Y | users.name | 탈퇴한 사용자는 `null`. 화면은 "탈퇴한 사용자"로 표시 |
| state | string | Y | 계산 | `ACTIVE`, `LEFT_TEAM`(team_members.left_at 있음), `REMOVED_PARTICIPANT`(project_participants.removed_at 있음), `WITHDRAWN`(users.withdrawn_at 있음) |

`state`가 여럿에 해당하면 `WITHDRAWN` → `LEFT_TEAM` → `REMOVED_PARTICIPANT` 순으로 하나만 준다. 팀원 이메일은 어떤 응답에도 넣지 않는다(features 5.1).

**Action**: 버튼 표시용

| 값 | 뜻 |
|---|---|
| `null` | 권한이 없다. 버튼을 숨긴다 |
| `{ "allowed": true }` | 누를 수 있다 |
| `{ "allowed": false, "reason": "검토자로 고를 참여자가 없어요" }` | 흐리게 표시하고 누르면 `reason`을 보여 준다 |

**Due**: 마감 표시

| 필드 | 자료형 | 필수 | 계산 | 설명 |
|---|---|---|---|---|
| date | string \| null | Y | tasks.due_date | `YYYY-MM-DD` |
| daysLeft | number \| null | Y | due_date − 오늘(한국 날짜) | 음수면 지난 일수 |
| status | string | Y | 계산 | `NONE`(마감일 없음, 완료, 종료됨), `NORMAL`(4일 이상), `SOON`(3일 전~당일), `OVERDUE`(지남) |

화면은 `status`와 `daysLeft`로 "D-5", "D-1", "오늘 마감", "3일 지남"을 만든다(design-guide 4.2).

**TaskRow**: 업무 줄

| 필드 | 자료형 | 필수 | 컬럼과 계산 |
|---|---|---|---|
| id | number | Y | tasks.id |
| title | string | Y | tasks.title |
| projectId | number | Y | tasks.project_id |
| projectName | string | Y | projects.name |
| assignee | UserRef \| null | Y | tasks.assignee_id. `null`이면 담당자 미정 |
| due | Due | Y | tasks.due_date |
| size | string \| null | Y | tasks.size: `SMALL`, `MEDIUM`, `LARGE` |
| status | string | Y | tasks.status: `TODO`, `IN_PROGRESS`, `IN_REVIEW`, `DONE` |
| flags | string[] | Y | 계산. `OVERDUE`, `SOON`, `REVIEW_WAITING`, `UNASSIGNED`, `CHANGES_REQUESTED`, `PROJECT_CLOSING` 중 해당하는 것을 지연 → 임박 → 검토 대기 → 미정 순으로 |
| endLabel | string \| null | Y | 계산. 종료한 프로젝트의 끝나지 않은 업무에 `INCOMPLETE`(미완료) 또는 `STOPPED`(중단) |
| version | number | Y | tasks.version |

### 2.6 컬럼과 필드 대응

API 필드가 컬럼과 이름이 다르거나 계산값인 것만 적는다. 그 밖의 필드는 컬럼명을 camelCase로 바꾼 이름이다. 예: `due_date` → `dueDate`.

| 테이블.컬럼 | API 필드 | 비고 |
|---|---|---|
| users.password_hash | `password`, `newPassword`(요청) | 원문을 받아 BCrypt로 저장. 응답에는 없음 |
| users.email_verified_at | `emailVerified`(boolean) | NULL이 아니면 true |
| users.failed_login_count | `details.remainingAttempts` | 오류 응답에서 4번째 실패일 때 1 |
| users.locked_at, withdrawn_at | 응답에 없음 | 잠김은 `LOGIN_LOCKED`, 탈퇴는 UserRef.state |
| email_tokens.token_hash | `token`(요청) | 메일 링크의 원문 토큰을 받아 해시로 비교 |
| refresh_tokens.* | 없음 | Refresh는 보류(2026-12-29) |
| teams.leader_id | `leader`(UserRef), `myRole` | `myRole`: 내가 팀장이면 `LEADER`, 아니면 `MEMBER` |
| teams.invite_code | `inviteCode` | 화면이 `/join/{inviteCode}` 주소를 만든다 |
| team_members.left_at, left_reason | UserRef.state | |
| join_requests.id | `requestId` | |
| join_requests.status | `state`(⑤), `status` | ⑤에서는 신청 상태와 팀원 여부를 합쳐 `state`로 준다 |
| projects.creator_id | `creator`(UserRef) | 요청에서 승계자는 `successorUserId` |
| projects.status | `status` | `PENDING`, `REJECTED`, `ACTIVE`, `CLOSING`, `CLOSED` |
| projects.close_type, close_reason, closed_at | `result.closeType`, `result.reason`, `result.closedAt` | |
| project_participants.removed_at | UserRef.state | |
| close_requests.id | `closeRequestId` | |
| close_requests.type | `type`(요청), `closeRequest.type` | `COMPLETE`(완료), `INCOMPLETE`(미완료 마감), `DISCARD`(폐기) |
| tasks.assignee_id | `assigneeId`(요청), `assignee`(응답) | |
| tasks.reviewer_id | `reviewerId`(요청), `reviewer`(응답) | |
| tasks.created_by | `createdBy`(UserRef) | |
| tasks.completed_by, completed_at | `completedBy`, `completedAt` | |
| tasks.feedback_type, feedback_reason, feedback_by, feedback_at | `feedback.type`, `feedback.reason`, `feedback.by`, `feedback.at` | `type`: `CHANGES`(수정 요청), `REOPEN`(완료 되돌리기) |
| tasks.size | `size`, `points` | `points`는 기여도 화면에서 1·3·5 |

### 2.7 입력값 검증

| 필드 | 조건 | 오류 문구 예 |
|---|---|---|
| email | 필수, 이메일 형식, 255자 이하. 소문자로 바꿔 저장 | "이메일 형식을 확인해 주세요" |
| password, newPassword | 필수, 영문과 숫자를 모두 포함해 8자 이상, 72바이트 이하(BCrypt 한계) | "영문과 숫자를 섞어 8자 이상" |
| name(사용자) | 필수, 1~20자 | "20자까지 입력할 수 있어요" |
| name(팀) | 필수, 1~30자 | "30자까지 입력할 수 있어요" |
| name(프로젝트) | 필수, 1~50자 | "50자까지 입력할 수 있어요" |
| title(업무) | 필수, 1~100자 | "제목을 입력해 주세요" |
| description | 선택, 2,000자 이하 | "2,000자까지 입력할 수 있어요" |
| reason(이유·사유) | 필요한 곳에서 필수, 1~500자 | "이유를 입력해 주세요" |
| dueDate | `YYYY-MM-DD`, 오늘(한국 날짜) 이후. 값이 바뀌지 않았으면 지난 날짜도 그대로 둔다 | "오늘 이후 날짜를 골라 주세요" |
| size | `SMALL`, `MEDIUM`, `LARGE` 중 하나 | |
| version | 필수, 0 이상의 정수 | |

## 3. API 목록

| 번호 | 메서드 | URL | 기능 | 화면 | 인증 |
|---|---|---|---|---|---|
| AUTH-1 | POST | `/api/auth/signup` | A1 | ② | 없음 |
| AUTH-2 | POST | `/api/auth/verify-email` | A1 | ③ | 없음 |
| AUTH-3 | POST | `/api/auth/verify-email/resend` | A1 | ③ | 로그인 |
| AUTH-4 | POST | `/api/auth/login` | A2 | ① | 없음 |
| AUTH-5 | POST | `/api/auth/refresh` | A2 | 공통 | 보류 |
| AUTH-6 | POST | `/api/auth/logout` | A2 | 공통 메뉴 | 보류(화면이 토큰을 지운다) |
| AUTH-7 | GET | `/api/auth/csrf` | 공통 | 공통 | 쓰지 않음 |
| AUTH-8 | GET | `/api/me` | 공통 | 공통 | 로그인 |
| AUTH-9 | POST | `/api/auth/password-reset` | A3 | ④ | 없음 |
| AUTH-10 | POST | `/api/auth/password-reset/confirm` | A3 | ④ | 없음 |
| HOME-1 | GET | `/api/home` | F2 | ⑦ | 인증 완료 |
| TEAM-1 | GET | `/api/teams` | 공통 | 컴퓨터 왼쪽 영역 | 인증 완료 |
| TEAM-2 | POST | `/api/teams` | B1 | W1 | 인증 완료 |
| TEAM-3 | GET | `/api/teams/{teamId}` | B1~B6, C1 | ⑧ | 인증 완료 |
| TEAM-4 | POST | `/api/teams/{teamId}/invite-link` | B1 | ⑧ | 인증 완료 |
| TEAM-5 | GET | `/api/teams/{teamId}/members/{userId}/removal-preview` | B3 | ⑨ | 인증 완료 |
| TEAM-6 | POST | `/api/teams/{teamId}/members/{userId}/remove` | B3 | ⑨ | 인증 완료 |
| TEAM-7 | POST | `/api/teams/{teamId}/leader` | B4 | ⑧, W8 | 인증 완료 |
| TEAM-8 | GET | `/api/teams/{teamId}/leave-check` | B5 | ⑧ | 인증 완료 |
| TEAM-9 | POST | `/api/teams/{teamId}/leave` | B5 | ⑧, W8 | 인증 완료 |
| TEAM-10 | DELETE | `/api/teams/{teamId}` | B6 | ⑧, W8 | 인증 완료 |
| JOIN-1 | GET | `/api/join/{code}` | B2 | ⑤ | 없음 |
| JOIN-2 | POST | `/api/join/{code}` | B2 | ⑤ | 인증 완료 |
| JOIN-3 | POST | `/api/join-requests/{requestId}/approve` | B2 | ⑦, ⑧ | 인증 완료 |
| JOIN-4 | POST | `/api/join-requests/{requestId}/reject` | B2 | ⑦, ⑧ | 인증 완료 |
| JOIN-5 | POST | `/api/join-requests/{requestId}/cancel` | B2 | ⑤ | 인증 완료 |
| PROJ-1 | POST | `/api/teams/{teamId}/projects` | C1 | W2 | 인증 완료 |
| PROJ-2 | GET | `/api/projects/{projectId}` | C1, D4, F1, G2 | ⑩, W3 | 인증 완료 |
| PROJ-3 | PUT | `/api/projects/{projectId}` | C1 | W3 | 인증 완료 |
| PROJ-4 | DELETE | `/api/projects/{projectId}` | C1 | ⑧, ⑩ | 인증 완료 |
| PROJ-5 | POST | `/api/projects/{projectId}/approve` | C1 | ⑦, ⑩ | 인증 완료 |
| PROJ-6 | POST | `/api/projects/{projectId}/reject` | C1 | ⑩, W6 | 인증 완료 |
| PROJ-7 | POST | `/api/projects/{projectId}/resubmit` | C1 | W2 | 인증 완료 |
| PROJ-8 | POST | `/api/projects/{projectId}/cancel` | C1 | ⑩, W8 | 인증 완료 |
| PROJ-9 | POST | `/api/projects/{projectId}/participants` | C2 | W3 | 인증 완료 |
| PROJ-10 | GET | `/api/projects/{projectId}/participants/{userId}/removal-preview` | C2 | W3, W8 | 인증 완료 |
| PROJ-11 | DELETE | `/api/projects/{projectId}/participants/{userId}` | C2 | W3 | 인증 완료 |
| PROJ-12 | GET | `/api/projects/{projectId}/participants` | E1 | W5 | 인증 완료 |
| CLOSE-1 | POST | `/api/projects/{projectId}/close-requests` | G1 | W7, W8 | 인증 완료 |
| CLOSE-2 | POST | `/api/close-requests/{closeRequestId}/approve` | G1 | ⑦, ⑩ | 인증 완료 |
| CLOSE-3 | POST | `/api/close-requests/{closeRequestId}/reject` | G1 | ⑩, W6 | 인증 완료 |
| CLOSE-4 | POST | `/api/close-requests/{closeRequestId}/cancel` | G1 | ⑩, W8 | 인증 완료 |
| TASK-1 | POST | `/api/projects/{projectId}/tasks` | D1 | ⑩ | 인증 완료 |
| TASK-2 | GET | `/api/tasks/{taskId}` | D2, E1, E2 | ⑪ | 인증 완료 |
| TASK-3 | PUT | `/api/tasks/{taskId}` | D2 | ⑪ | 인증 완료 |
| TASK-4 | DELETE | `/api/tasks/{taskId}?version=` | D2 | ⑪, W8 | 인증 완료 |
| TASK-5 | PUT | `/api/tasks/{taskId}/assignment` | D3 | W4 | 인증 완료 |
| TASK-6 | POST | `/api/tasks/{taskId}/start` | E1 | ⑪ | 인증 완료 |
| TASK-7 | POST | `/api/tasks/{taskId}/review-request` | E1 | W5 | 인증 완료 |
| TASK-8 | POST | `/api/tasks/{taskId}/review-cancel` | E1 | ⑪, W8 | 인증 완료 |
| TASK-9 | POST | `/api/tasks/{taskId}/complete` | E1, E2 | ⑪, W8 | 인증 완료 |
| TASK-10 | POST | `/api/tasks/{taskId}/request-changes` | E2 | W6 | 인증 완료 |
| TASK-11 | POST | `/api/tasks/{taskId}/reopen` | E2 | W6 | 인증 완료 |
| TASK-12 | GET | `/api/projects/{projectId}/tasks` | D4 | ⑩ | 인증 완료 |
| ADMIN-1 | GET | `/api/admin/users?email=` | 5.4 | 없음 | ADMIN |
| ADMIN-2 | GET | `/api/admin/teams/{teamId}` | 5.4 | 없음 | ADMIN |
| ADMIN-3 | POST | `/api/admin/teams/{teamId}/leader` | P20 | 없음 | ADMIN |
| ADMIN-4 | DELETE | `/api/admin/teams/{teamId}` | P25 | 없음 | ADMIN |
| ADMIN-5 | POST | `/api/admin/users/{userId}/withdraw` | P26 | 없음 | ADMIN |

H1(개인정보 안내·문의)은 정적 화면 ⑥과 메일 링크로 처리하므로 API가 없다(features 4장 결정 12).

## 4. 계정 (auth)

### AUTH-1 가입

- **사용:** ② 가입 [가입하기] (A1)
- **인증:** 없음. 성공하면 Access 토큰을 함께 준다. ③에서 인증 메일을 다시 받으려면 로그인 상태가 필요하기 때문이다(architecture 7.1)
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| email | string | Y | users.email | 2.7 |
| password | string | Y | users.password_hash | 2.7 |
| name | string | Y | users.name | 1~20자 |

- **처리:** 계정을 만들고 VERIFY 토큰(24시간)으로 인증 메일을 보낸다(메일 발송은 보류, 2026-12-29). 권한은 항상 `USER`이고 팀 권한은 주지 않는다. 요청 본문의 다른 필드(`role` 등)는 무시한다.
- **성공 `201`:** AUTH-4와 같은 형식

```json
{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 1800,
  "user": { "id": 4, "email": "doyun@example.com", "name": "도윤", "emailVerified": false, "role": "USER" } }
```

- **실패**
  - `400 VALIDATION`: 형식, 길이, 비밀번호 조건
  - `409 DUPLICATE_EMAIL`

```json
{ "code": "DUPLICATE_EMAIL", "message": "이미 가입한 이메일이에요. 로그인해 주세요", "fields": [{ "field": "email", "message": "이미 가입한 이메일이에요. 로그인해 주세요" }], "details": null }
```

### AUTH-2 메일 인증 확인

- **사용:** 메일 링크로 연 `/verify-email?token=` (A1)
- **인증:** 없음. 다른 브라우저에서 링크를 열 수 있기 때문이다
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 |
|---|---|---|---|
| token | string | Y | email_tokens.token_hash(해시로 비교, type=VERIFY) |

- **처리:** 토큰이 유효하면 `users.email_verified_at`과 `email_tokens.used_at`을 채운다.
- **성공 `200`**

```json
{ "emailVerified": true }
```

- **실패:** `410 INVALID_LINK`(만료, 사용함, 없음)

```json
{ "code": "INVALID_LINK", "message": "링크가 만료됐어요", "fields": null, "details": null }
```

### AUTH-3 인증 메일 다시 받기

- **사용:** ③ [인증 메일 다시 받기] (A1)
- **인증:** 로그인. 이미 인증한 계정이면 아무것도 하지 않고 `204`를 돌려준다
- **Request Body:** 없음
- **처리:** 같은 계정의 VERIFY 토큰 중 쓰지 않은 것을 무효로 하고 새 토큰을 보낸다.
- **검증:** 같은 계정의 마지막 VERIFY 발급(`email_tokens.created_at`)에서 60초가 지나야 한다.
- **성공 `204`:** 본문 없음
- **실패**
  - `401 UNAUTHENTICATED`
  - `429 TOO_MANY_REQUESTS`

```json
{ "code": "TOO_MANY_REQUESTS", "message": "잠시 후 다시 시도해 주세요", "fields": null, "details": { "retryAfterSeconds": 42 } }
```

### AUTH-4 로그인

- **사용:** ① [로그인] (A2)
- **인증:** 없음
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 |
|---|---|---|---|
| email | string | Y | users.email |
| password | string | Y | users.password_hash |

- **처리**
  - 잠긴 계정이면 막는다.
  - 틀리면 `failed_login_count`를 1 늘리고, 5가 되면 `locked_at`을 채운다.
  - 맞으면 실패 기록을 초기화하고 Access 토큰(30분)을 발급한다.
  - 5번째 실패는 잠근 뒤 `LOGIN_LOCKED`로 응답한다.
  - 메일 인증 전 계정도 로그인은 된다.
- **성공 `200`:** `accessToken`, `tokenType`(`Bearer`), `expiresIn`(초), `user`(AUTH-8과 같은 본문)

```json
{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 1800,
  "user": { "id": 1, "email": "jimin@example.com", "name": "지민", "emailVerified": true, "role": "USER" } }
```

- **실패**
  - `400 VALIDATION`
  - `401 INVALID_CREDENTIALS`: 무엇이 틀렸는지 알리지 않는다. 4번째 실패면 `details.remainingAttempts: 1`
  - `403 LOGIN_LOCKED`

```json
{ "code": "INVALID_CREDENTIALS", "message": "이메일 또는 비밀번호를 확인해 주세요", "fields": null, "details": { "remainingAttempts": 1 } }
```

```json
{ "code": "LOGIN_LOCKED", "message": "로그인에 여러 번 실패했어요. 비밀번호를 재설정해 주세요", "fields": null, "details": null }
```

### AUTH-5 토큰 재발급

> 보류(2026-12-29). Refresh 토큰과 30일 로그인 유지를 정하는 단계에서 다시 쓴다. 아래는 이전 쿠키 방식의 내용이다.

- **사용:** 공통. 401을 받았을 때 fetch 래퍼가 부른다
- **인증:** `refresh_token` 쿠키
- **Request Body:** 없음
- **처리:** 토큰을 확인하고 기존 `refresh_tokens` 행을 지운 뒤, 새 Access·Refresh를 쿠키로 발급한다. Refresh 유효 기간은 다시 30일이 된다.
- **성공 `204`:** 본문 없음
- **실패:** `401 UNAUTHENTICATED`(없음, 만료, 이미 사용함, 탈퇴·잠긴 계정)

### AUTH-6 로그아웃

> 보류(2026-12-29). 지금은 화면이 보관한 토큰을 지우는 것으로 로그아웃한다. 아래는 이전 쿠키 방식의 내용이다.

- **사용:** 공통 메뉴 [로그아웃] → W8 (A2)
- **인증:** 쿠키. 쿠키가 없어도 성공으로 응답한다
- **처리:** 해당 `refresh_tokens` 행을 지우고 두 쿠키를 만료시킨다.
- **성공 `204`:** 본문 없음
- **실패:** 없음

### AUTH-7 CSRF 토큰 받기

> 쓰지 않는다(2026-12-29). Bearer 헤더 인증에는 CSRF 토큰이 필요 없다.

- **사용:** 앱을 처음 열 때, `XSRF-TOKEN` 쿠키가 없을 때
- **인증:** 없음
- **성공 `204`:** `XSRF-TOKEN` 쿠키가 설정된다
- **실패:** 없음

### AUTH-8 내 정보

- **사용:** 로그인이 필요한 모든 화면의 공통 레이아웃, ⑦ 요약 문장의 이름
- **인증:** 로그인
- **성공 `200`**

| 필드 | 자료형 | 필수 | 컬럼 |
|---|---|---|---|
| id | number | Y | users.id |
| email | string | Y | users.email(본인에게만) |
| name | string | Y | users.name |
| emailVerified | boolean | Y | users.email_verified_at |
| role | string | Y | users.role |

```json
{ "id": 1, "email": "jimin@example.com", "name": "지민", "emailVerified": true, "role": "USER" }
```

- **실패:** `401 UNAUTHENTICATED`

### AUTH-9 비밀번호 재설정 메일 요청

- **사용:** ④ 메일 요청 상태 [재설정 메일 받기] (A3)
- **인증:** 없음
- **Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| email | string | Y | 이메일 형식 |

- **처리**
  - 가입한 이메일이면 RESET 토큰(1시간)으로 메일을 보낸다.
  - 가입하지 않은 이메일이거나 60초 안에 다시 요청한 경우에도 메일만 보내지 않고 같은 성공 응답을 준다. 계정이 있는지 알리지 않기 위해서다(A3).
- **성공 `202`:** 본문 없음. 화면은 "메일을 보냈어요. 받은편지함을 확인해 주세요. 링크는 1시간 동안 쓸 수 있어요"
- **실패:** `400 VALIDATION`(형식)

### AUTH-10 새 비밀번호 저장

- **사용:** ④ 새 비밀번호 상태 [변경] (A3)
- **인증:** 없음
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| token | string | Y | email_tokens.token_hash(type=RESET) | |
| newPassword | string | Y | users.password_hash | 2.7 |

- **처리:** 한 트랜잭션에서 다음을 처리한다.
  - 비밀번호를 바꾼다.
  - 토큰의 used_at을 채운다.
  - failed_login_count를 0으로, locked_at을 NULL로 되돌린다.
  - 그 사용자의 refresh_tokens를 모두 지운다.
- **성공 `204`:** 본문 없음. 화면은 "비밀번호를 바꿨어요" 후 ①로 이동
- **실패**
  - `400 VALIDATION`
  - `410 INVALID_LINK`

## 5. 홈과 팀

### HOME-1 홈

- **사용:** ⑦ 홈 (F2). 처리한 뒤에는 다시 불러온다
- **인증:** 인증 완료
- **권한:** 본인의 일만 준다
- **성공 `200`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| summary.todoCount | number | Y | approvals + assignments + reviews + myTasks 개수 |
| summary.overdueCount | number | Y | myTasks 중 지연 개수. 0이면 화면이 둘째 문장을 뺀다 |
| approvals | array | Y | 내가 팀장인 팀의 승인 요청 |
| approvals[].kind | string | Y | `JOIN`(join_requests), `PROJECT_CREATE`(projects.status=PENDING), `PROJECT_CLOSE`(close_requests.status=PENDING) |
| approvals[].requestId | number | Y | JOIN이면 join_requests.id, PROJECT_CREATE면 projects.id, PROJECT_CLOSE면 close_requests.id |
| approvals[].teamId, teamName | number, string | Y | teams.id, teams.name |
| approvals[].requester | UserRef | Y | join_requests.user_id, projects.creator_id, close_requests.requested_by |
| approvals[].projectId, projectName | number, string \| null | Y | JOIN이면 null |
| approvals[].closeType | string \| null | Y | PROJECT_CLOSE일 때 close_requests.type |
| assignments | TaskRow[] | Y | 내가 만든 진행 중 프로젝트의 담당자 미정 업무. 누르면 W4 |
| reviews | TaskRow[] | Y | 내가 검토자인 IN_REVIEW 업무 |
| myTasks | array | Y | 여러 팀에서 맡은 완료 전 업무. 마감일순(마감일이 같으면 id순) |
| myTasks[].section | string | Y | `OVERDUE`, `WITHIN_7_DAYS`, `LATER` |
| myTasks[].task | TaskRow | Y | 수정 요청을 받은 업무는 flags에 `CHANGES_REQUESTED`, 종료 승인 대기 프로젝트는 `PROJECT_CLOSING` |
| teams | array | Y | 내 팀. 이름순 |
| teams[].id, name | number, string | Y | teams.id, teams.name |
| teams[].myRole | string | Y | `LEADER`, `MEMBER` |

```json
{
  "summary": { "todoCount": 5, "overdueCount": 0 },
  "approvals": [
    { "kind": "JOIN", "requestId": 31, "teamId": 10, "teamName": "2학기 캡스톤 디자인",
      "requester": { "id": 4, "name": "도윤", "state": "ACTIVE" },
      "projectId": null, "projectName": null, "closeType": null }
  ],
  "assignments": [
    { "id": 204, "title": "시연 영상 촬영", "projectId": 100, "projectName": "중간 발표 준비",
      "assignee": null, "due": { "date": null, "daysLeft": null, "status": "NONE" },
      "size": null, "status": "TODO", "flags": ["UNASSIGNED"], "endLabel": null, "version": 0 }
  ],
  "reviews": [],
  "myTasks": [
    { "section": "WITHIN_7_DAYS",
      "task": { "id": 205, "title": "발표 자료 제작", "projectId": 100, "projectName": "중간 발표 준비",
        "assignee": { "id": 1, "name": "지민", "state": "ACTIVE" },
        "due": { "date": "2026-12-24", "daysLeft": 2, "status": "SOON" },
        "size": "LARGE", "status": "IN_REVIEW", "flags": ["SOON", "REVIEW_WAITING"], "endLabel": null, "version": 3 } }
  ],
  "teams": [
    { "id": 10, "name": "2학기 캡스톤 디자인", "myRole": "LEADER" },
    { "id": 11, "name": "데이터베이스 팀플", "myRole": "MEMBER" }
  ]
}
```

- **실패**
  - `401 UNAUTHENTICATED`
  - `403 EMAIL_NOT_VERIFIED`

### TEAM-1 내 팀과 진행 중 프로젝트

- **사용:** 컴퓨터 화면 왼쪽 영역(design-guide 2.2)
- **인증:** 인증 완료
- **성공 `200`**

| 필드 | 자료형 | 필수 | 컬럼 |
|---|---|---|---|
| [].id, name | number, string | Y | teams.id, teams.name |
| [].myRole | string | Y | teams.leader_id |
| [].activeProjects[] | array | Y | status가 ACTIVE·CLOSING인 projects의 id, name |

```json
[ { "id": 10, "name": "2학기 캡스톤 디자인", "myRole": "LEADER",
    "activeProjects": [ { "id": 100, "name": "중간 발표 준비" } ] } ]
```

- **실패:** `401 UNAUTHENTICATED`

### TEAM-2 팀 만들기

- **사용:** W1 [만들기] (B1)
- **인증:** 인증 완료
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| name | string | Y | teams.name | 1~30자 |

- **처리:** 한 트랜잭션에서 teams(leader_id=나, 새 invite_code)와 team_members 행을 만든다.
- **성공 `201`**

```json
{ "id": 10, "name": "2학기 캡스톤 디자인", "myRole": "LEADER", "inviteCode": "a8Kd2Qm7Zx" }
```

- **실패:** `400 VALIDATION`

### TEAM-3 팀 화면

- **사용:** ⑧ 팀의 프로젝트 탭과 팀원 탭(B1~B6, C1)
- **Path Variable:** `teamId` number(teams.id)
- **인증:** 인증 완료
- **권한:** 팀원. 승인 대기·거절된 프로젝트와 참여 신청은 볼 수 있는 사람에게만 담는다
- **성공 `200`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| id, name | number, string | Y | teams |
| myRole | string | Y | `LEADER`, `MEMBER` |
| inviteCode | string | Y | 팀원 모두 볼 수 있다(features 4장 결정 7) |
| projects.active[] | array | Y | ACTIVE·CLOSING 프로젝트. `id`, `name`, `dueDate`, `status`, `actionNeededCount`(조치가 필요한 업무 수) |
| projects.pending[] | array | Y | PENDING. 만든 사람과 팀장에게만. `id`, `name`, `creator` |
| projects.rejected[] | array | Y | REJECTED. 만든 사람과 팀장에게만. `id`, `name`, `creator`, `rejectReason`, `version` |
| projects.closed[] | array | Y | CLOSED. `id`, `name`, `closeType` |
| joinRequests[] | array | Y | 팀장에게만, PENDING만. `requestId`, `user`(UserRef), `createdAt` |
| members[] | array | Y | 현재 팀원. `user`(UserRef), `role`(`LEADER`, `MEMBER`), `actions.remove`, `actions.transferLeader` |
| actions | object | Y | `createProject`, `regenerateInvite`, `leave`, `delete`(Action) |

```json
{
  "id": 10, "name": "2학기 캡스톤 디자인", "myRole": "LEADER", "inviteCode": "a8Kd2Qm7Zx",
  "projects": {
    "active": [ { "id": 100, "name": "중간 발표 준비", "dueDate": "2027-01-10", "status": "ACTIVE", "actionNeededCount": 5 } ],
    "pending": [ { "id": 101, "name": "최종 보고서 작성", "creator": { "id": 3, "name": "서연", "state": "ACTIVE" } } ],
    "rejected": [],
    "closed": [ { "id": 102, "name": "아이디어 스케치", "closeType": "INCOMPLETE" } ]
  },
  "joinRequests": [ { "requestId": 31, "user": { "id": 4, "name": "도윤", "state": "ACTIVE" }, "createdAt": "2026-12-21T19:02:11+09:00" } ],
  "members": [
    { "user": { "id": 1, "name": "지민", "state": "ACTIVE" }, "role": "LEADER", "actions": { "remove": null, "transferLeader": null } },
    { "user": { "id": 2, "name": "민수", "state": "ACTIVE" }, "role": "MEMBER", "actions": { "remove": { "allowed": true }, "transferLeader": { "allowed": true } } }
  ],
  "actions": {
    "createProject": { "allowed": true },
    "regenerateInvite": { "allowed": true },
    "leave": { "allowed": false, "reason": "팀장을 먼저 넘겨 주세요" },
    "delete": { "allowed": false, "reason": "다른 팀원이 있으면 삭제할 수 없어요. 문의해 주세요" }
  }
}
```

- **실패:** `404 NOT_FOUND`(팀원이 아님, 없는 팀)

### TEAM-4 초대 링크 새로 만들기

- **사용:** ⑧ 팀원 탭 [새로 만들기] → W8 (B1, P28)
- **Path Variable:** `teamId`
- **인증:** 인증 완료
- **권한:** 팀장
- **처리:** `teams.invite_code`를 새 값으로 바꾼다. 대기 중인 신청은 그대로 둔다(P30).
- **성공 `200`**

```json
{ "inviteCode": "Qp3vT9wLc2" }
```

- **실패**
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`)
  - `404 NOT_FOUND`

### TEAM-5 내보내기 점검

- **사용:** ⑨ 팀원 내보내기의 단계 구성 (B3)
- **Path Variable:** `teamId`, `userId`(users.id, 내보낼 사람)
- **인증:** 인증 완료
- **권한:** 팀장. 대상은 팀장이 아닌 현재 팀원
- **성공 `200`**

| 필드 | 자료형 | 필수 | 설명 | 단계 |
|---|---|---|---|---|
| user | UserRef | Y | 내보낼 사람 | |
| blockingProjects[] | array | Y | CLOSING 프로젝트 중 이 사람의 남은 일이 있는 것. `projectId`, `name`. 하나라도 있으면 내보낼 수 없다(P23) | 1 |
| successionProjects[] | array | Y | 이 사람이 만든 ACTIVE 프로젝트. `projectId`, `name`, `candidates`(UserRef[], 이 사람을 뺀 현재 팀원) | 2 |
| deletedProjects[] | array | Y | 이 사람이 만든 PENDING·REJECTED 프로젝트. `projectId`, `name`, `status`. 함께 삭제된다(P34) | 3 |
| taskChanges.unassignCount | number | Y | 담당자 미정이 될 업무 수(P33) | 3 |
| taskChanges.reviewResetCount | number | Y | 진행 중으로 돌아갈 검토 업무 수 | 3 |

```json
{
  "user": { "id": 3, "name": "서연", "state": "ACTIVE" },
  "blockingProjects": [],
  "successionProjects": [],
  "deletedProjects": [ { "projectId": 101, "name": "최종 보고서 작성", "status": "PENDING" } ],
  "taskChanges": { "unassignCount": 1, "reviewResetCount": 0 }
}
```

- **실패**
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`, 팀장 자신을 고름)
  - `404 NOT_FOUND`

### TEAM-6 팀원 내보내기

- **사용:** ⑨ 3단계 [내보내기] (B3)
- **Path Variable:** `teamId`, `userId`
- **인증:** 인증 완료
- **권한:** 팀장
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| successors | array | Y | | TEAM-5의 successionProjects를 모두 포함해야 한다. 없으면 빈 배열 |
| successors[].projectId | number | Y | projects.id | |
| successors[].successorUserId | number | Y | projects.creator_id(새 값) | 내보낼 사람이 아닌 현재 팀원 |

- **처리:** 한 트랜잭션에서 다음을 처리한다(erd 2.5).
  - 승계: creator_id를 바꾸고, 이어받는 사람이 참여자가 아니면 참여자로 추가한다.
  - PENDING·REJECTED 프로젝트를 삭제한다(P34).
  - 업무를 정리한다(P33).
  - project_participants.removed_at을 채운다.
  - team_members.left_reason을 REMOVED로 채운다.
- **성공 `204`:** 본문 없음. 화면은 "○○님을 내보냈어요" 후 ⑧ 팀원 탭으로 이동
- **실패**
  - `400 VALIDATION`
  - `403 FORBIDDEN_ACTION`(`CLOSING_PROJECT_DUTIES`, `SUCCESSOR_REQUIRED`, `NO_PERMISSION`)
  - `404 NOT_FOUND`
  - `409 STALE`: 점검 뒤 상황이 바뀜. 화면은 TEAM-5를 다시 부른다

```json
{ "code": "FORBIDDEN_ACTION", "message": "종료 요청을 먼저 승인하거나 거절해 주세요", "fields": null, "details": { "reason": "CLOSING_PROJECT_DUTIES", "projectIds": [100] } }
```

### TEAM-7 팀장 넘기기

- **사용:** ⑧ 팀원 탭 [팀장 넘기기] → W8 (B4)
- **Path Variable:** `teamId`
- **인증:** 인증 완료
- **권한:** 팀장
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| userId | number | Y | teams.leader_id(새 값) | 자신이 아닌 현재 팀원 |

- **처리:** 상대의 수락 없이 leader_id를 바꾼다(P29).
- **성공 `200`:** TEAM-3과 같은 본문. 나는 `MEMBER`가 된다
- **실패**
  - `400 VALIDATION`(팀원이 아님, 자신)
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`)
  - `404 NOT_FOUND`

### TEAM-8 나가기 점검

- **사용:** ⑧ 팀원 탭 [팀 나가기]를 누를 때 (B5)
- **Path Variable:** `teamId`
- **인증:** 인증 완료
- **권한:** 팀원
- **성공 `200`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| canLeave | boolean | Y | |
| reason | string \| null | Y | `LEADER_CANNOT_LEAVE`, `HAS_DUTIES`, null |
| isAlone | boolean | Y | 팀장 혼자인 팀이면 true. 화면이 [팀 삭제]를 안내한다 |
| duties.tasks | TaskRow[] | Y | 완료하지 않은 담당 업무 |
| duties.reviews | TaskRow[] | Y | 처리하지 않은 검토 |
| duties.projects[] | array | Y | 만든 ACTIVE·CLOSING 프로젝트의 `id`, `name` |
| deletedProjects[] | array | Y | 나가면 함께 삭제될 PENDING·REJECTED 프로젝트의 `projectId`, `name`, `status`(P34) |

```json
{ "canLeave": false, "reason": "HAS_DUTIES", "isAlone": false,
  "duties": { "tasks": [ { "id": 201, "title": "설문지 만들기", "projectId": 100, "projectName": "중간 발표 준비",
      "assignee": { "id": 2, "name": "민수", "state": "ACTIVE" }, "due": { "date": "2026-12-23", "daysLeft": 1, "status": "SOON" },
      "size": "SMALL", "status": "TODO", "flags": ["SOON"], "endLabel": null, "version": 1 } ],
    "reviews": [], "projects": [] },
  "deletedProjects": [] }
```

- **실패:** `404 NOT_FOUND`

### TEAM-9 팀 나가기

- **사용:** W8 "팀을 나갈까요? 완료한 업무와 기여도는 남아요" → 확인 (B5)
- **Path Variable:** `teamId`
- **인증:** 인증 완료
- **권한:** 팀장이 아닌 팀원
- **처리:** 맡은 일이 없으면, 내가 만든 PENDING·REJECTED 프로젝트를 삭제한다(P34). 그리고 team_members.left_reason을 LEFT로 채운다.
- **성공 `204`:** 본문 없음. 화면은 ⑦로 이동
- **실패**
  - `403 FORBIDDEN_ACTION`(`LEADER_CANNOT_LEAVE`, `HAS_DUTIES`)
  - `404 NOT_FOUND`

### TEAM-10 팀 삭제

- **사용:** ⑧ 팀원 탭 [팀 삭제] → W8 (B6)
- **Path Variable:** `teamId`
- **인증:** 인증 완료
- **권한:** 팀장. 현재 팀원이 팀장 혼자일 때만
- **처리:** erd 4.1의 순서로 모두 지운다.
- **성공 `204`:** 본문 없음. 화면은 ⑦로 이동
- **실패**
  - `403 FORBIDDEN_ACTION`(`TEAM_HAS_MEMBERS`, `NO_PERMISSION`)
  - `404 NOT_FOUND`

## 6. 참여 신청 (join)

### JOIN-1 초대 링크 확인

- **사용:** ⑤ 참여 신청 화면을 열 때 (B2)
- **Path Variable:** `code` string(teams.invite_code)
- **인증:** 없음. 로그인했으면 내 상태를 함께 준다
- **성공 `200`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| teamName | string | Y | teams.name. 팀원 목록과 프로젝트는 주지 않는다 |
| state | string | Y | `LOGIN_REQUIRED`, `EMAIL_NOT_VERIFIED`, `CAN_APPLY`(신청 전이거나 전에 떠났거나 취소함, P32), `PENDING`, `REJECTED`(마지막 신청이 거절됨), `MEMBER` |
| requestId | number \| null | Y | PENDING일 때 join_requests.id(취소용) |
| teamId | number \| null | Y | MEMBER일 때만 teams.id([팀으로 이동]용) |

```json
{ "teamName": "2학기 캡스톤 디자인", "state": "PENDING", "requestId": 31, "teamId": null }
```

- **실패:** `410 INVALID_LINK`(없는 코드, 새로 만들어 막힌 코드)

```json
{ "code": "INVALID_LINK", "message": "사용할 수 없는 초대 링크예요. 팀원에게 새 링크를 받아 주세요", "fields": null, "details": null }
```

### JOIN-2 참여 신청

- **사용:** ⑤ [참여 신청], [다시 신청] (B2, P1, P32)
- **Path Variable:** `code`
- **인증:** 인증 완료
- **Request Body:** 없음
- **처리:** join_requests에 PENDING 행을 새로 만든다.
- **성공 `201`**

```json
{ "requestId": 32, "state": "PENDING" }
```

- **실패**
  - `409 ALREADY_MEMBER`
  - `409 ALREADY_REQUESTED`
  - `410 INVALID_LINK`

### JOIN-3 참여 승인

- **사용:** ⑦ 승인 요청 [승인], ⑧ 참여 신청 [승인] (B2)
- **Path Variable:** `requestId` number(join_requests.id)
- **인증:** 인증 완료
- **권한:** 그 팀의 현재 팀장
- **처리:** status를 APPROVED로 바꾸고, decided_by와 decided_at을 채운다. 같은 트랜잭션에서 team_members 행을 만들거나 되살린다(P32).
- **성공 `204`:** 본문 없음
- **실패**
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`)
  - `404 NOT_FOUND`
  - `409 ALREADY_PROCESSED`

```json
{ "code": "ALREADY_PROCESSED", "message": "이미 처리된 요청이에요", "fields": null, "details": null }
```

### JOIN-4 참여 거절

- **사용:** ⑦, ⑧ [거절] (B2, P1)
- **Path Variable:** `requestId`
- **인증:** 인증 완료
- **권한:** 그 팀의 현재 팀장
- **Request Body:** 없음. 거절 이유는 받지 않는다(P1)
- **성공 `204`:** 본문 없음
- **실패:** JOIN-3과 같다

### JOIN-5 신청 취소

- **사용:** ⑤ 승인 대기 [신청 취소] → W8 (P4)
- **Path Variable:** `requestId`
- **인증:** 인증 완료
- **권한:** 신청한 본인
- **처리:** status를 CANCELED로 바꾼다.
- **성공 `204`:** 본문 없음
- **실패**
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`)
  - `404 NOT_FOUND`
  - `409 ALREADY_PROCESSED`

## 7. 프로젝트

### PROJ-1 프로젝트 만들기

- **사용:** W2 [만들기] (C1)
- **Path Variable:** `teamId`
- **인증:** 인증 완료
- **권한:** 팀원
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| name | string | Y | projects.name | 1~50자 |
| description | string \| null | N | projects.description | 2,000자 이하 |
| dueDate | string \| null | N | projects.due_date | 오늘 이후 |

- **처리:** 내가 팀장이면 ACTIVE, 아니면 PENDING으로 만든다. 같은 트랜잭션에서 project_participants에 나를 추가한다.
- **성공 `201`**

```json
{ "id": 101, "status": "PENDING" }
```

- **실패**
  - `400 VALIDATION`
  - `404 NOT_FOUND`

### PROJ-2 프로젝트 화면

- **사용:** ⑩ 프로젝트 전체, W3 프로젝트 정보, W4·W5의 참여자 목록 (C1, C2, D4, F1, G1, G2)
- **Path Variable:** `projectId` number(projects.id)
- **인증:** 인증 완료
- **권한:** 팀원. PENDING·REJECTED는 만든 사람과 팀장만 볼 수 있고, 그 밖의 사람에게는 `404`를 준다
- **성공 `200`**

| 필드 | 자료형 | 필수 | 컬럼과 설명 |
|---|---|---|---|
| id, name, description, dueDate | | Y | projects |
| status | string | Y | projects.status |
| teamId, teamName | number, string | Y | projects.team_id, teams.name |
| creator | UserRef | Y | projects.creator_id |
| version | number | Y | projects.version |
| myRole.isParticipant, isCreator, isLeader | boolean | Y | 계산 |
| rejectReason | string \| null | Y | REJECTED일 때 projects.reject_reason |
| closeRequest | object \| null | Y | PENDING인 종료 요청: `closeRequestId`, `type`, `reason`, `requestedBy`. 없으면 마지막으로 거절된 요청의 `rejectReason`만 담는다 |
| participants[] | array | Y | 현재 참여자 UserRef. W4 담당자와 W5 검토자 후보 |
| addableMembers[] | array | Y | 만든 사람에게만. 참여자가 아닌 현재 팀원 UserRef. 다른 사람에게는 빈 배열 |
| statusSummary | object \| null | Y | ACTIVE·CLOSING일 때 `overdue`, `soon`, `reviewWaiting`, `unassigned` 개수. 한 업무를 분류마다 센다 |
| actionNeeded | TaskRow[] | Y | ACTIVE·CLOSING일 때. 한 업무는 한 번만, 지연 → 임박 → 검토 대기 → 미정 순 |
| tasks | TaskRow[] | Y | 전체 업무. TASK-12와 같은 목록. 상태 묶음(TODO → IN_PROGRESS → IN_REVIEW → DONE) 안에서 마감일이 가까운 순. 담당자 미정은 TODO 맨 아래에 등록순(ui-spec 2장). PENDING·REJECTED면 빈 배열 |
| result | object \| null | Y | CLOSED일 때만. 아래 표 |
| actions | object | Y | `edit`, `addParticipant`, `removeParticipant`, `requestClose`, `approve`, `reject`, `resubmit`, `cancel`, `delete`, `approveClose`, `rejectClose`, `cancelClose`, `addTask`(Action) |

**result** (CLOSED)

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| closeType | string | Y | projects.close_type |
| reason | string \| null | Y | projects.close_reason |
| closedAt | string | Y | projects.closed_at |
| contribution | array \| null | Y | COMPLETE·INCOMPLETE이고 내가 참여자일 때만. `user`, `percent`(정수 반올림), `points`, `tasks`(완료 업무의 `id`, `title`, `size`). 완료한 업무가 없으면 빈 배열 |
| discardRecord | array \| null | Y | DISCARD이고 내가 참여자일 때만. `user`, `tasks`. 비율이 없다 |
| unfinishedTasks | TaskRow[] | Y | 끝나지 않은 업무. endLabel이 `INCOMPLETE` 또는 `STOPPED` |

참여자가 아니면 `contribution`과 `discardRecord`는 `null`이다. 화면은 그 구역을 숨긴다(G2, features 4장 결정 14).

```json
{
  "id": 102, "name": "아이디어 스케치", "description": null, "dueDate": null, "status": "CLOSED",
  "teamId": 10, "teamName": "2학기 캡스톤 디자인",
  "creator": { "id": 1, "name": "지민", "state": "ACTIVE" }, "version": 7,
  "myRole": { "isParticipant": true, "isCreator": false, "isLeader": false },
  "rejectReason": null, "closeRequest": null,
  "participants": [ { "id": 1, "name": "지민", "state": "ACTIVE" }, { "id": 3, "name": "서연", "state": "ACTIVE" } ],
  "addableMembers": [], "statusSummary": null, "actionNeeded": [], "tasks": [],
  "result": {
    "closeType": "INCOMPLETE", "reason": "기말 일정으로 범위를 줄였어요", "closedAt": "2026-12-18T21:10:00+09:00",
    "contribution": [
      { "user": { "id": 1, "name": "지민", "state": "ACTIVE" }, "percent": 60, "points": 6,
        "tasks": [ { "id": 301, "title": "발표 초안", "size": "LARGE" }, { "id": 302, "title": "주제 정리", "size": "SMALL" } ] },
      { "user": { "id": 3, "name": "서연", "state": "ACTIVE" }, "percent": 30, "points": 3,
        "tasks": [ { "id": 303, "title": "사례 조사", "size": "MEDIUM" } ] },
      { "user": { "id": 5, "name": "하린", "state": "LEFT_TEAM" }, "percent": 10, "points": 1,
        "tasks": [ { "id": 304, "title": "키워드 정리", "size": "SMALL" } ] }
    ],
    "discardRecord": null,
    "unfinishedTasks": [ { "id": 305, "title": "참고 사례 표 정리", "projectId": 102, "projectName": "아이디어 스케치",
      "assignee": { "id": 3, "name": "서연", "state": "ACTIVE" }, "due": { "date": "2026-12-12", "daysLeft": -10, "status": "NONE" },
      "size": "MEDIUM", "status": "IN_PROGRESS", "flags": [], "endLabel": "INCOMPLETE", "version": 2 } ]
  },
  "actions": { "edit": null, "addParticipant": null, "removeParticipant": null, "requestClose": null,
    "approve": null, "reject": null, "resubmit": null, "cancel": null, "delete": null,
    "approveClose": null, "rejectClose": null, "cancelClose": null, "addTask": null }
}
```

종료한 프로젝트의 업무 목록은 읽기 전용으로 `tasks`에 담는다. 위 예시에서는 길이를 줄이려고 비웠다.

- **실패:** `404 NOT_FOUND`

### PROJ-3 프로젝트 정보 수정

- **사용:** W3 [수정] → [저장] (C1)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 만든 사람. PENDING, REJECTED, ACTIVE에서만 할 수 있다. CLOSING과 CLOSED에서는 막는다(1장 결정)
- **Request Body:** 세 항목을 모두 보낸다(PUT)

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| name | string | Y | projects.name | 1~50자 |
| description | string \| null | Y | projects.description | 2,000자 이하. null이면 비움 |
| dueDate | string \| null | Y | projects.due_date | 바뀐 경우 오늘 이후. null이면 비움 |
| version | number | Y | projects.version | |

- **성공 `200`:** PROJ-2와 같은 본문
- **실패**
  - `400 VALIDATION`
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`, `PROJECT_NOT_ACTIVE`)
  - `404 NOT_FOUND`
  - `409 STALE`

### PROJ-4 거절된 프로젝트 삭제

- **사용:** ⑧ 거절됨 [삭제], ⑩ 상태 안내 띠 [삭제] → W8 (C1, P2)
- **Path Variable:** `projectId`
- **Query Parameter:** `version` number, 필수(projects.version)
- **인증:** 인증 완료
- **권한:** 만든 사람. REJECTED에서만
- **처리:** project_participants와 close_requests를 지운 뒤 projects 행을 지운다.
- **성공 `204`:** 본문 없음. 화면은 ⑧로 이동
- **실패**
  - `403 FORBIDDEN_ACTION`
  - `404 NOT_FOUND`
  - `409 STALE`

### PROJ-5 프로젝트 생성 승인

- **사용:** ⑦ 승인 요청 → ⑩ 상태 안내 띠 [승인] (C1)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 그 팀의 현재 팀장. PENDING에서만
- **처리:** status를 ACTIVE로 바꾼다.
- **성공 `200`:** PROJ-2와 같은 본문
- **실패**
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`)
  - `404 NOT_FOUND`
  - `409 ALREADY_PROCESSED`(PENDING이 아님. 취소되어 삭제되었으면 `404`)

### PROJ-6 프로젝트 생성 거절

- **사용:** ⑩ [거절] → W6 (C1, P2)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 그 팀의 현재 팀장. PENDING에서만
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| reason | string | Y | projects.reject_reason | 1~500자 |

- **성공 `200`:** PROJ-2와 같은 본문(status=REJECTED)
- **실패:** `400 VALIDATION`, 그 밖은 PROJ-5와 같다

### PROJ-7 고쳐서 다시 요청

- **사용:** ⑧·⑩ [고쳐서 다시 요청] → W2 [다시 요청] (C1, P2)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 만든 사람. REJECTED에서만
- **Request Body:** PROJ-3과 같다(name, description, dueDate, version)
- **처리:** 정보를 바꾸고 status를 PENDING으로, reject_reason을 NULL로 바꾼다. 만든 사람이 그사이 팀장이 되었으면 바로 ACTIVE로 바꾼다.
- **성공 `200`:** PROJ-2와 같은 본문
- **실패**
  - `400 VALIDATION`
  - `403 FORBIDDEN_ACTION`
  - `404 NOT_FOUND`
  - `409 STALE`

### PROJ-8 생성 요청 취소

- **사용:** ⑩ 승인 대기 [요청 취소] → W8 "프로젝트가 삭제돼요" (C1, P4)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 만든 사람. PENDING에서만
- **처리:** 프로젝트를 삭제한다(features 4장 결정 18).
- **성공 `204`:** 본문 없음. 화면은 ⑧로 이동
- **실패**
  - `403 FORBIDDEN_ACTION`
  - `404 NOT_FOUND`
  - `409 ALREADY_PROCESSED`(이미 승인·거절됨)

### PROJ-9 참여자 추가

- **사용:** W3 [참여자 추가] (C2)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 만든 사람. ACTIVE에서만(W3 잠금)
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| userId | number | Y | project_participants.user_id | 현재 팀원이면서 현재 참여자가 아님 |

- **처리:** 행을 만들거나, 제외되었던 사람이면 removed_at을 비운다(P32).
- **성공 `200`:** PROJ-2와 같은 본문
- **실패**
  - `400 VALIDATION`(팀원이 아님, 이미 참여자)
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`, `PROJECT_NOT_ACTIVE`)
  - `404 NOT_FOUND`

### PROJ-10 참여자 제외 점검

- **사용:** W3 참여자 옆 [제외] → W8에서 바뀌는 업무 보여 주기 (C2, P12)
- **Path Variable:** `projectId`, `userId`
- **인증:** 인증 완료
- **권한:** 만든 사람
- **성공 `200`**

```json
{ "user": { "id": 2, "name": "민수", "state": "ACTIVE" },
  "taskChanges": { "unassignCount": 1, "reviewResetCount": 1 } }
```

- **실패**
  - `403 FORBIDDEN_ACTION`(`CANNOT_REMOVE_CREATOR`, `NO_PERMISSION`)
  - `404 NOT_FOUND`

### PROJ-11 참여자 제외

- **사용:** W8 확인 (C2, P12)
- **Path Variable:** `projectId`, `userId`
- **Query Parameter:** `version` number, 필수(projects.version)
- **인증:** 인증 완료
- **권한:** 만든 사람. ACTIVE에서만(P5)
- **처리:** removed_at을 채우고 그 사람의 업무를 정리한다(P33).
- **성공 `200`:** PROJ-2와 같은 본문
- **실패**
  - `403 FORBIDDEN_ACTION`(`CANNOT_REMOVE_CREATOR`, `PROJECT_NOT_ACTIVE`, `NO_PERMISSION`)
  - `404 NOT_FOUND`
  - `409 STALE`

### PROJ-12 참여자 목록 (2026-12-29 추가)

- **사용:** W5 검토자 후보. PROJ-2 전체를 부르지 않고 참여자만 받는다
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 팀원. PENDING·REJECTED 프로젝트는 만든 사람과 팀장만(PROJ-2와 같다)
- **성공 `200`:** UserRef[]. 현재 참여자만, 추가된 순서대로. PROJ-2의 `participants`와 같다. 화면이 담당자를 빼고 W5에 보여 준다

```json
[ { "id": 1, "name": "지민", "state": "ACTIVE" }, { "id": 2, "name": "민수", "state": "ACTIVE" } ]
```

- **실패:** `404 NOT_FOUND`

## 8. 종료 요청

### CLOSE-1 종료 요청 또는 바로 종료

- **사용:** W7 [종료 요청], 팀장인 만든 사람은 W7 [종료] → W8 (G1, P31)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 만든 사람. ACTIVE에서만
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| type | string | Y | close_requests.type | `COMPLETE`, `INCOMPLETE`, `DISCARD` |
| reason | string \| null | 조건 | close_requests.reason | INCOMPLETE·DISCARD일 때 필수, 1~500자. COMPLETE면 무시하고 null로 저장(P15) |
| version | number | Y | projects.version | |

- **처리**
  - 요청 시점에 내가 팀장이면 APPROVED 요청을 만들고 바로 CLOSED로 바꾼다.
  - 팀장이 아니면 PENDING 요청을 만들고 CLOSING으로 바꾼다.
- **성공 `201`**

```json
{ "closeRequestId": 41, "status": "PENDING", "projectStatus": "CLOSING" }
```

```json
{ "closeRequestId": 42, "status": "APPROVED", "projectStatus": "CLOSED" }
```

- **실패**
  - `400 VALIDATION`
  - `403 FORBIDDEN_ACTION`(`UNFINISHED_TASKS`, `PROJECT_NOT_ACTIVE`, `NO_PERMISSION`)
  - `404 NOT_FOUND`
  - `409 STALE`

```json
{ "code": "FORBIDDEN_ACTION", "message": "끝나지 않은 업무가 있어요. 미완료 마감을 선택해 주세요", "fields": null, "details": { "reason": "UNFINISHED_TASKS", "unfinishedCount": 3 } }
```

### CLOSE-2 종료 승인

- **사용:** ⑦ 승인 요청 → ⑩ 상태 안내 띠 [승인] (G1)
- **Path Variable:** `closeRequestId` number(close_requests.id)
- **인증:** 인증 완료
- **권한:** 그 팀의 현재 팀장
- **처리:** 요청을 APPROVED로 바꾸고, 프로젝트를 CLOSED로 바꾼 뒤 close_type, close_reason, closed_at을 채운다.
- **성공 `200`:** PROJ-2와 같은 본문
- **실패**
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`)
  - `404 NOT_FOUND`
  - `409 ALREADY_PROCESSED`

### CLOSE-3 종료 거절

- **사용:** ⑩ [거절] → W6 (G1, P3)
- **Path Variable:** `closeRequestId`
- **인증:** 인증 완료
- **권한:** 그 팀의 현재 팀장
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| reason | string | Y | close_requests.reject_reason | 1~500자 |

- **처리:** 요청을 REJECTED로 바꾸고, 프로젝트를 ACTIVE로 되돌린다.
- **성공 `200`:** PROJ-2와 같은 본문
- **실패:** `400 VALIDATION`, 그 밖은 CLOSE-2와 같다

### CLOSE-4 종료 요청 취소

- **사용:** ⑩ 상태 안내 띠 [요청 취소] → W8 (P4, P5)
- **Path Variable:** `closeRequestId`
- **인증:** 인증 완료
- **권한:** 현재 만든 사람
- **처리:** 요청을 CANCELED로 바꾸고, 프로젝트를 ACTIVE로 되돌린다.
- **성공 `200`:** PROJ-2와 같은 본문
- **실패**
  - `403 FORBIDDEN_ACTION`
  - `404 NOT_FOUND`
  - `409 ALREADY_PROCESSED`

## 9. 업무

**TaskDetail**: TASK-2부터 TASK-11까지가 돌려주는 본문

| 필드 | 자료형 | 필수 | 컬럼과 설명 |
|---|---|---|---|
| (TaskRow의 모든 필드) | | Y | 2.5 |
| description | string \| null | Y | tasks.description |
| createdBy | UserRef | Y | tasks.created_by |
| reviewer | UserRef \| null | Y | tasks.reviewer_id |
| completedBy | UserRef \| null | Y | tasks.completed_by |
| completedAt | string \| null | Y | tasks.completed_at |
| feedback | object \| null | Y | `type`, `reason`, `by`(UserRef), `at`. tasks.feedback_* |
| projectStatus | string | Y | projects.status. CLOSING·CLOSED면 화면이 잠금 안내를 보여 준다 |
| actions | object | Y | `start`, `requestReview`, `cancelReview`, `complete`, `requestChanges`, `reopen`, `assign`, `edit`, `delete`(Action) |

`actions.complete`는 두 경우를 함께 나타낸다. 검토자의 완료이거나, 다른 현재 참여자가 없을 때 담당자의 직접 완료다. 직접 완료가 가능하면 `requestReview`는 `null`이다(ui-spec ⑪).

```json
{
  "id": 205, "title": "발표 자료 제작", "projectId": 100, "projectName": "중간 발표 준비",
  "assignee": { "id": 1, "name": "지민", "state": "ACTIVE" },
  "due": { "date": "2026-12-24", "daysLeft": 2, "status": "SOON" },
  "size": "LARGE", "status": "IN_REVIEW", "flags": ["SOON", "REVIEW_WAITING"], "endLabel": null, "version": 3,
  "description": "중간 발표용 슬라이드 15장. 조사 내용과 설문 결과를 반영합니다.",
  "createdBy": { "id": 3, "name": "서연", "state": "ACTIVE" },
  "reviewer": { "id": 2, "name": "민수", "state": "ACTIVE" },
  "completedBy": null, "completedAt": null, "feedback": null, "projectStatus": "ACTIVE",
  "actions": { "start": null, "requestReview": null, "cancelReview": null,
    "complete": { "allowed": true }, "requestChanges": { "allowed": true }, "reopen": null,
    "assign": null, "edit": null, "delete": null }
}
```

위 예시는 검토자 민수가 본 응답이다(prototype ⑪ 검토자 시점).

**업무 API의 공통 규칙**
- 프로젝트가 ACTIVE가 아니면 조회 외의 모든 업무 API는 `FORBIDDEN_ACTION`(`PROJECT_NOT_ACTIVE`)을 돌려준다(P5, P16).
- 상태를 바꾸는 요청은 Request Body의 `version`(tasks.version)이 필수다.

### TASK-1 업무 등록

- **사용:** ⑩ 업무 추가 입력란 [추가] (D1)
- **Path Variable:** `projectId`
- **인증:** 인증 완료
- **권한:** 참여자. ACTIVE에서만
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| title | string | Y | tasks.title | 1~100자 |

- **처리:** created_by=나, status=TODO, 담당자·마감일·크기는 NULL로 만든다.
- **성공 `201`:** TaskRow

```json
{ "id": 206, "title": "발표 리허설", "projectId": 100, "projectName": "중간 발표 준비", "assignee": null,
  "due": { "date": null, "daysLeft": null, "status": "NONE" }, "size": null, "status": "TODO",
  "flags": ["UNASSIGNED"], "endLabel": null, "version": 0 }
```

- **실패**
  - `400 VALIDATION`("제목을 입력해 주세요")
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`, `PROJECT_NOT_ACTIVE`)
  - `404 NOT_FOUND`

### TASK-2 업무 상세

- **사용:** ⑪ 업무 상세, 컴퓨터 화면 오른쪽 패널
- **Path Variable:** `taskId` number(tasks.id)
- **인증:** 인증 완료
- **권한:** 팀원. 프로젝트를 볼 수 있어야 한다
- **성공 `200`:** TaskDetail
- **실패:** `404 NOT_FOUND`

### TASK-3 제목·설명 수정

- **사용:** ⑪ 더 보기 [수정] → [저장] (D2)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** 등록한 사람 또는 만든 사람. TODO·IN_PROGRESS에서만(P7, P9)
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| title | string | Y | tasks.title | 1~100자 |
| description | string \| null | Y | tasks.description | 2,000자 이하 |
| version | number | Y | tasks.version | |

- **성공 `200`:** TaskDetail
- **실패**
  - `400 VALIDATION`
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`, `TASK_LOCKED`, `PROJECT_NOT_ACTIVE`)
  - `404 NOT_FOUND`
  - `409 STALE`

### TASK-4 업무 삭제

- **사용:** ⑪ 더 보기 [삭제] → W8 "삭제한 업무는 되돌릴 수 없어요" (D2, P11)
- **Path Variable:** `taskId`
- **Query Parameter:** `version` number, 필수(tasks.version)
- **인증:** 인증 완료
- **권한:** 등록한 사람 또는 만든 사람. TODO·IN_PROGRESS에서만
- **처리:** 행을 실제로 지운다.
- **성공 `204`:** 본문 없음. 화면은 ⑩으로 이동
- **실패:** TASK-3과 같다(`400` 제외)

### TASK-5 담당자·마감일·크기 지정과 변경

- **사용:** W4 [저장]. ⑦ 담당자 지정, ⑩, ⑪에서 연다 (D3)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** 만든 사람. DONE이 아닌 업무(P9). IN_REVIEW에서도 할 수 있다(P7)
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| assigneeId | number | Y | tasks.assignee_id | 현재 참여자 |
| dueDate | string | Y | tasks.due_date | 바뀐 경우 오늘 이후. 그대로면 지난 날짜도 허용 |
| size | string | Y | tasks.size | `SMALL`, `MEDIUM`, `LARGE`. 기본값 없음 |
| version | number | Y | tasks.version | |

- **처리:** 담당자가 바뀌면 status를 TODO로, reviewer_id를 NULL로 바꾼다(P8).
- **성공 `200`:** TaskDetail
- **실패**
  - `400 VALIDATION`(빈 항목, 참여자가 아님, 지난 날짜)
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`, `TASK_LOCKED`, `PROJECT_NOT_ACTIVE`)
  - `404 NOT_FOUND`
  - `409 STALE`

```json
{ "code": "VALIDATION", "message": "입력한 내용을 확인해 주세요", "fields": [ { "field": "size", "message": "크기를 골라 주세요" } ], "details": null }
```

### TASK-6 시작

- **사용:** ⑪ 아래 고정 영역 [시작] (E1)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** 담당자. TODO에서만
- **Request Body:** `{ "version": number }`
- **성공 `200`:** TaskDetail(status=IN_PROGRESS)
- **실패**
  - `403 FORBIDDEN_ACTION`(`NO_PERMISSION`, `INVALID_TRANSITION`, `PROJECT_NOT_ACTIVE`)
  - `404 NOT_FOUND`
  - `409 STALE`

### TASK-7 검토 요청

- **사용:** ⑪ [검토 요청] → W5 [검토 요청] (E1)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** 담당자. IN_PROGRESS에서만
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| reviewerId | number | Y | tasks.reviewer_id | 담당자를 뺀 현재 참여자 |
| version | number | Y | tasks.version | |

- **성공 `200`:** TaskDetail(status=IN_REVIEW)
- **실패**
  - `400 VALIDATION`(검토자가 참여자가 아니거나 자신)
  - 그 밖은 TASK-6과 같다

### TASK-8 검토 요청 취소

- **사용:** ⑪ [검토 요청 취소] → W8 (E1, P6)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** 담당자. IN_REVIEW에서만
- **Request Body:** `{ "version": number }`
- **처리:** reviewer_id를 비우고 IN_PROGRESS로 바꾼다.
- **성공 `200`:** TaskDetail
- **실패:** TASK-6과 같다

### TASK-9 완료

- **사용:** ⑪ 검토자 [완료], 다른 참여자가 없을 때 담당자 [완료] → W8 (E1, E2)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** 둘 중 하나
  - IN_REVIEW이고 내가 검토자
  - IN_PROGRESS이고 내가 담당자이며, 담당자 외에 다른 현재 참여자가 없음
- **Request Body:** `{ "version": number }`
- **처리:** status를 DONE으로 바꾸고 completed_by=나, completed_at을 채운다. reviewer_id는 비운다.
- **성공 `200`:** TaskDetail
- **실패:** TASK-6과 같다

### TASK-10 수정 요청

- **사용:** ⑪ 검토자 [수정 요청] → W6 (E2)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** 검토자. IN_REVIEW에서만
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| reason | string | Y | tasks.feedback_reason(feedback_type=CHANGES) | 1~500자 |
| version | number | Y | tasks.version | |

- **처리:** IN_PROGRESS로 바꾸고 reviewer_id를 비운다. feedback_type, feedback_reason, feedback_by, feedback_at을 채운다.
- **성공 `200`:** TaskDetail. flags에 `CHANGES_REQUESTED`가 붙는다
- **실패**
  - `400 VALIDATION`
  - 그 밖은 TASK-6과 같다

### TASK-11 완료 되돌리기

- **사용:** ⑪ 더 보기 [완료 되돌리기] → W6 (E2, P10, P24)
- **Path Variable:** `taskId`
- **인증:** 인증 완료
- **권한:** DONE에서만. 완료 처리한 사람(completed_by)이 할 수 있다. 그 사람이 현재 참여자가 아니면 만든 사람이 한다
- **Request Body**

| 필드 | 자료형 | 필수 | 컬럼 | 검증 |
|---|---|---|---|---|
| reason | string | Y | tasks.feedback_reason(feedback_type=REOPEN) | 1~500자 |
| version | number | Y | tasks.version | |

- **처리**
  - completed_by와 completed_at을 비우고 feedback_* 값을 채운다.
  - 담당자가 현재 참여자면 IN_PROGRESS로 바꾼다.
  - 담당자가 현재 참여자가 아니면 담당자·마감일·크기도 비우고 TODO로 바꾼다(P24, P33).
- **성공 `200`:** TaskDetail
- **실패**
  - `400 VALIDATION`
  - 그 밖은 TASK-6과 같다

### TASK-12 업무 목록

- **사용:** ⑩ 프로젝트의 업무 목록 (D4). 업무를 등록한 뒤 목록을 다시 받을 때도 쓴다
- **Path Variable:** `projectId` number(projects.id)
- **인증:** 인증 완료
- **권한:** 팀원. PROJ-2와 같다. PENDING·REJECTED는 만든 사람과 팀장만 볼 수 있고, 그 밖의 사람에게는 `404`를 준다
- **처리**
  - PROJ-2의 `tasks`와 같은 목록을 같은 순서로 준다.
  - 상태 묶음(TODO → IN_PROGRESS → IN_REVIEW → DONE) 안에서 마감일이 가까운 순이다. 담당자 미정은 TODO 맨 아래에 등록순으로 둔다(ui-spec 2장).
  - PENDING·REJECTED 프로젝트면 빈 배열을 준다.
  - 담당자별 필터는 화면에서 한다(D4).
- **성공 `200`:** TaskRow[]

```json
[
  { "id": 206, "title": "발표 리허설", "projectId": 100, "projectName": "중간 발표 준비", "assignee": null,
    "due": { "date": null, "daysLeft": null, "status": "NONE" }, "size": null, "status": "TODO",
    "flags": ["UNASSIGNED"], "endLabel": null, "version": 0 },
  { "id": 205, "title": "발표 자료 제작", "projectId": 100, "projectName": "중간 발표 준비",
    "assignee": { "id": 1, "name": "지민", "state": "ACTIVE" },
    "due": { "date": "2026-12-24", "daysLeft": 2, "status": "SOON" }, "size": "LARGE", "status": "IN_REVIEW",
    "flags": ["SOON", "REVIEW_WAITING"], "endLabel": null, "version": 3 }
]
```

- **실패:** `404 NOT_FOUND`

## 10. 운영자 (admin)

- 관리 화면 없이 운영자가 직접 호출한다(architecture 4.6).
- 모든 API는 인증이 **ADMIN**이다. ADMIN이 아니면 `NOT_FOUND`를 돌려줘 운영자 API가 있다는 사실을 드러내지 않는다.

### ADMIN-1 계정 조회

- **Query Parameter:** `email` string, 필수(users.email, 소문자로 비교)
- **성공 `200`:** 계정과 팀 구성만 준다. 프로젝트와 업무 내용은 주지 않는다(P27)

```json
{ "id": 3, "email": "seoyeon@example.com", "name": "서연", "emailVerified": true, "locked": false, "withdrawn": false,
  "teams": [ { "teamId": 10, "teamName": "2학기 캡스톤 디자인", "role": "MEMBER", "createdActiveProjectCount": 0 } ] }
```

- **실패:** `404 NOT_FOUND`

### ADMIN-2 팀 구성 조회

- **Path Variable:** `teamId`
- **성공 `200`**

```json
{ "id": 10, "name": "2학기 캡스톤 디자인", "leader": { "id": 1, "name": "지민", "state": "ACTIVE" },
  "members": [ { "id": 1, "name": "지민", "email": "jimin@example.com", "role": "LEADER" } ] }
```

- **실패:** `404 NOT_FOUND`

### ADMIN-3 팀장 교체

- **사용:** P20 절차를 마친 뒤. 메일 안내와 3일 이의 확인은 운영자가 직접 한다
- **Path Variable:** `teamId`
- **Request Body:** `{ "userId": number }`(teams.leader_id 새 값, 현재 팀원)
- **성공 `204`:** 본문 없음
- **실패**
  - `400 VALIDATION`
  - `404 NOT_FOUND`

### ADMIN-4 팀 삭제

- **사용:** 다른 팀원이 있는 팀의 삭제 문의(P25)
- **Path Variable:** `teamId`
- **처리:** erd 4.1의 순서로 지운다.
- **성공 `204`:** 본문 없음
- **실패:** `404 NOT_FOUND`

### ADMIN-5 탈퇴 처리

- **사용:** 가입한 이메일로 온 탈퇴 요청(PRD 7.1, P26)
- **Path Variable:** `userId`
- **처리:** erd 4.2의 순서로 처리한다. 만든 PENDING·REJECTED 프로젝트도 삭제한다(P34).
- **성공 `204`:** 본문 없음
- **실패**
  - `403 FORBIDDEN_ACTION`(`ROLE_REMAINING`: 팀장이거나, 만든 ACTIVE·CLOSING 프로젝트가 있음)
  - `404 NOT_FOUND`

```json
{ "code": "FORBIDDEN_ACTION", "message": "팀장이나 만든 사람 역할을 먼저 넘겨야 해요", "fields": null, "details": { "reason": "ROLE_REMAINING", "teamIds": [10], "projectIds": [] } }
```

## 11. 기능별 확인

| 기능 | API |
|---|---|
| A1 | AUTH-1, 2, 3 |
| A2 | AUTH-4, 5, 6, 8 |
| A3 | AUTH-9, 10 |
| B1 | TEAM-2, 3, 4 |
| B2 | JOIN-1~5, HOME-1 |
| B3 | TEAM-5, 6 |
| B4 | TEAM-7 |
| B5 | TEAM-8, 9 |
| B6 | TEAM-10 |
| C1 | PROJ-1~8 |
| C2 | PROJ-9~11 |
| D1 | TASK-1 |
| D2 | TASK-2, 3, 4 |
| D3 | TASK-5 |
| D4 | TASK-12, PROJ-2 `tasks`(필터는 화면에서) |
| E1 | TASK-6~9, PROJ-12(W5 검토자 후보) |
| E2 | TASK-9~11 |
| F1 | PROJ-2 `statusSummary`, `actionNeeded` |
| F2 | HOME-1 |
| G1 | CLOSE-1~4 |
| G2 | PROJ-2 `result` |
| H1 | API 없음(⑥ 정적 화면) |
