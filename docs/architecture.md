# 팀플랜 첫 버전 시스템 설계

- 작성일: 2026-12-23
- 상태: 초안 (7.2의 미정 사항 제외). 7.1의 결정은 2026-12-23에 확정했다.
- 기준 문서: `docs/prd.md`, `docs/features.md`(기능 22개, 5장 권한, 6장 정책 P1~P34), `docs/ui-spec.md`(2장 결정 포함), `docs/design-guide.md`, `prototype/`
- 기술: Next.js, Spring Boot, Spring Data JPA, MySQL

기능, 권한, 정책은 기준 문서를 따른다. 이 문서는 그것을 어떤 기술의 어느 부분에서 처리하고, 데이터가 어떻게 오가는지 정한다.

## 1. 전체 구조

```text
브라우저
  │  화면 요청, 버튼 동작
  ▼
Next.js (frontend, :3000) ── 화면과 화면 상태
  │  /api/* HTTP + JSON, Authorization: Bearer <Access JWT> (2026-12-29 변경, 7.1)
  ▼
Spring Boot (backend, :8080) ── 인증(JWT 발급·검증), 권한·정책, 상태 전이, 계산
  │  Spring Data JPA                └─ SMTP: 인증 메일, 비밀번호 재설정 메일
  ▼
MySQL (:3306) ── 영속 데이터 (Refresh 토큰은 보류)
```

| 기술 | 맡는 일 | 맡지 않는 일 |
|---|---|---|
| Next.js | 화면 ①~⑪, 작은 창 W1~W8, X1. 화면 상태, 사용자 편의를 위한 입력 검사, API 호출 | DB 접근, 권한 판단, 날짜·현황·기여도 계산 |
| Spring Boot | 인증(JWT 발급·검증, Refresh 토큰 관리), 모든 권한·정책 검사, 업무·프로젝트 상태 전이, 현황·처리할 일·기여도 계산, 메일 발송 | 화면 렌더링 |
| Spring Data JPA | Entity와 테이블 연결, 조회 쿼리, 낙관적 잠금(`@Version`) | 비즈니스 규칙 |
| MySQL | 3.4의 테이블(Refresh 토큰 포함) | - |

**규칙의 위치:** 화면에서 하는 검사(빈 입력, 비밀번호 조건)는 편의용이다. 최종 판단은 항상 서버가 한다. 화면을 거치지 않고 API를 직접 호출해도 같은 결과가 나와야 하기 때문이다(PRD 7.8).

**도입하지 않는 것:** Redis, 메시지 큐, 별도 인증 서버, Nginx 같은 별도 웹 서버, 파일 저장소, 상태 관리 라이브러리. Next.js의 API Route나 서버 코드에서 DB에 직접 접근하는 방식(BFF)도 쓰지 않는다. 첫 버전의 기능(PRD 6.1)에는 이것들이 필요 없다.

## 2. 데이터가 오가는 과정

### 2.1 원칙

- 데이터는 항상 `Next.js → Spring API → DB` 순서로 흐른다.
- 오늘 날짜(한국 시간), 남은 날짜, 마감 임박·지연, 조치 분류, 정렬, 기여도는 서버가 계산해 응답에 담는다. 화면은 받은 값을 그대로 보여 준다.
- 응답에 `actions`를 담는다. 화면은 이것을 보고 버튼을 숨기거나 흐리게 표시한다(ui-spec 1장의 버튼 표시 기준).

```json
"actions": {
  "start":         { "allowed": true },
  "requestReview": { "allowed": false, "reason": "검토자로 고를 참여자가 없어요" },
  "edit":          null
}
```

- `null`이면 권한이 없는 것이므로 버튼을 숨긴다.
- `allowed: false`이면 버튼을 흐리게 표시하고, 누르면 `reason`을 보여 준다.

### 2.2 흐름 예시

**① 로그인 (A2)**
1. ① 화면에서 `POST /api/auth/login`을 보낸다.
2. `AuthController` → `AuthService`
   - `UserRepository`로 이메일을 찾는다.
   - 잠긴 계정이면 `LOGIN_LOCKED` 오류를 돌려준다.
   - 비밀번호가 틀리면 실패 횟수를 1 늘린다. 4번째에는 경고를 함께 주고, 5번째에는 잠근다.
   - 맞으면 실패 횟수를 0으로 되돌린다.
   - `JwtEncoder`(HS256)로 Access JWT(30분)를 만든다. `sub`는 회원 ID다.
3. 응답 본문에 Access 토큰이 실린다(api-spec AUTH-4). 화면은 React 메모리 상태(`AuthContext`)에만 두고 요청마다 `Authorization: Bearer` 헤더로 보낸다. 새로고침하면 사라져 다시 로그인한다(2026-12-29). 원래 가려던 주소나 ⑦로 이동하고, 메일 인증 전이면 ③으로 보낸다.
4. Access가 만료되면 다시 로그인한다. Refresh 토큰과 "마지막 사용 후 30일 유지"(ui-spec 2장)는 보류했다(2026-12-29, 7.1).

**② 홈 열기 (F2)**
1. ⑦ 화면에서 `GET /api/home`을 보낸다.
2. `HomeController` → `HomeService`가 로그인 사용자를 기준으로 모은다.
   - 승인 요청: 내가 팀장인 팀의 참여 신청, 프로젝트 생성·종료 요청
   - 담당자 지정: 내가 만든 프로젝트의 담당자 미정 업무
   - 검토 요청: 내가 검토자인 "검토 중" 업무
   - 내 업무: 여러 팀에서 맡은 완료 전 업무
3. 서버가 마감 표시와 "지연 / 7일 이내 / 그 이후" 구분, 요약 문장에 쓸 개수를 계산한다. 결과를 `HomeResponse`에 담는다.
4. 화면은 받은 묶음을 순서대로 그린다.

**③ 검토 요청 (E1, W5)**
1. ⑪에서 [검토 요청]을 누르면 W5가 열린다. 검토자를 골라 `POST /api/tasks/{id}/review-request`를 보낸다. 본문은 `{ reviewerId, version }`이다.
2. `TaskController`가 입력을 검사한다. `TaskService`는 한 트랜잭션 안에서 다음을 처리한다.
   - 이 업무를 볼 수 있는지 확인한다. 볼 수 없으면 404를 돌려준다.
   - `TaskPermission`으로 다음을 확인한다: 내가 담당자인지, 프로젝트가 진행 중인지, 검토자가 담당자를 뺀 참여자인지.
   - 받은 `version`과 DB의 버전을 비교한다. 다르면 `STALE`(409)를 돌려준다.
   - `task.requestReview(reviewer)`로 상태를 "검토 중"으로 바꾼다.
3. 바뀐 `TaskDetailResponse`를 돌려준다. 화면은 상세 내용을 다시 그리고 짧은 안내를 보여 준다.
4. 409를 받으면 화면은 "업무가 바뀌었어요. 새로 불러올게요"를 보여 준 뒤 다시 조회한다.

**④ 종료 요청 (G1, W7)**
1. W7에서 `POST /api/projects/{id}/close-requests`를 보낸다. 본문은 `{ type, reason, version }`이다.
2. `ProjectService`가 다음을 처리한다.
   - 요청한 사람이 만든 사람인지 확인한다.
   - "완료"를 골랐는데 끝나지 않은 업무가 있으면 막는다.
   - 미완료 마감과 폐기는 사유가 있는지 확인한다.
3. **요청하는 순간** 만든 사람이 팀장이면 바로 종료한다(P31). 아니면 `CloseRequest`를 만들고 프로젝트를 "종료 승인 대기"로 바꾼다.
4. 팀장의 홈 "승인 요청"에는 다음 조회 때 나타난다.

## 3. 백엔드 (backend/)

### 3.1 패키지

기능 단위로 나누고, 각 패키지 안에 계층을 둔다.

```text
com.teamplan
├─ auth        로그인, 가입, 메일 인증, 비밀번호 재설정,
│              JwtProvider, JwtAuthenticationFilter, RefreshToken
├─ user        사용자 정보, 탈퇴 처리용 익명화
├─ team        팀, 팀원, 초대 링크, 참여 신청, 내보내기, 팀장 넘기기
├─ project     프로젝트, 참여자, 생성 승인, 종료 요청, 기여도
├─ task        업무, 담당자 지정, 진행과 검토
├─ home        처리할 일, 현황 조회 (여러 도메인을 읽기만 함)
├─ admin       운영자 API (4.6). 각 도메인의 Service를 호출만 함
└─ common      security, exception, time(Clock), mail, 공통 응답
```

각 도메인 패키지 안의 구성(예: `task`):

```text
task
├─ TaskController.java
├─ TaskService.java
├─ TaskPermission.java          권한 판단과 actions 생성
├─ TaskRepository.java
├─ Task.java, TaskStatus.java, TaskSize.java   Entity, enum
└─ dto/  TaskCreateRequest, AssignRequest, ReviewRequest, ReasonRequest,
         TaskDetailResponse, TaskRowResponse
```

### 3.2 계층별 역할

| 계층 | 하는 일 | 하지 않는 일 | 예 |
|---|---|---|---|
| Controller | URL과 메서드 연결, `@Valid`로 요청 DTO 검사, 로그인 사용자 주입, 응답 DTO 반환 | 권한 판단, Entity 반환 | `TaskController.requestReview(taskId, ReviewRequest, currentUser)` |
| Service | `@Transactional` 경계, 권한·정책 검사, 여러 Entity를 함께 바꾸는 처리, 계산, Entity → DTO 변환 | HTTP 다루기 | `TeamService.removeMember`(B3: 승계, 업무 정리, 팀원 표시를 한 트랜잭션으로), `ContributionService.calculate` |
| Repository | `JpaRepository` 상속, 이름 기반 조회 메서드, 복잡한 조회는 `@Query` | 비즈니스 규칙 | `TaskRepository.findOpenByAssignee(userId)`, `JoinRequestRepository.findPendingByLeader(userId)` |
| Entity | 테이블 대응, 연관관계, **자기 상태를 바꾸는 메서드**와 그 안의 상태 검사, `@Version` | 다른 Entity 조회, 권한 판단 | `Task.start()`, `Task.requestReview(reviewer)`, `Task.complete(actor)`, `Task.reopen(actor, reason)` |
| DTO | 요청·응답의 모양(Java `record`). 화면에 필요한 계산값과 `actions` 포함 | 로직 | `TaskDetailResponse`, `HomeResponse`, `ContributionResponse` |

- **상태 전이는 Entity 메서드에 둔다.** PRD 7.5의 전이 표에 없는 전이는 Entity 안에서 예외로 막는다. 이렇게 하면 어느 Service에서 호출하든 규칙이 같다.
- **권한은 `*Permission` 컴포넌트에 모은다.** Service가 행동 전에 검사할 때와 응답에 `actions`를 만들 때 같은 메서드를 쓴다. 화면에 보이는 버튼과 서버의 판단이 어긋나지 않게 하기 위해서다.
- **Entity를 응답으로 그대로 내보내지 않는다.** 팀원 이메일 같은 숨길 정보(features 5.1)가 새지 않고, 지연 로딩 문제도 피할 수 있다.

### 3.3 공통 처리

| 항목 | 방법 |
|---|---|
| 인증 | `SessionCreationPolicy.STATELESS`로 서버 세션을 쓰지 않는다. Spring Security OAuth2 Resource Server의 `JwtDecoder`가 `Authorization: Bearer` 헤더의 Access JWT를 검증한다(서명 HS256, `iss`, `exp`, 필수 클레임 `sub`·`iat`·`exp`). Controller가 `@AuthenticationPrincipal Jwt`의 `sub`로 회원을 불러오고, 없거나 탈퇴·잠긴 회원이면 401로 막는다(2026-12-29 변경) |
| 로그인 사용자 | 필터가 만든 인증 정보에서 사용자 id를 꺼내 Controller 인자로 주입한다 |
| 메일 인증 전 | 로그인과 `/api/auth/**`, `/api/me`는 허용한다. 그 밖의 API는 `EMAIL_NOT_VERIFIED`로 막는다 |
| CSRF | 쓰지 않는다. 브라우저가 Bearer 헤더를 자동으로 보내지 않아 CSRF 공격이 성립하지 않는다(2026-12-29 변경) |
| 운영자 | `User.role=ADMIN`으로 구분한다. `/api/admin/**`는 ADMIN만 호출할 수 있다 |
| 팀 소속 확인 | 팀·프로젝트·업무를 조회할 때 현재 팀원인지 먼저 확인한다. 아니면 `NOT_FOUND`를 돌려준다(X1은 이유를 구분하지 않음) |
| 시간 | `Clock` 빈(Asia/Seoul)을 주입한다. 마감일은 `LocalDate`, 시각은 `Instant`로 저장한다. 테스트에서 오늘 날짜를 고정할 수 있다 |
| 동시 수정 | `Team`, `Task`, `Project`, `JoinRequest`, `CloseRequest`에 `@Version`을 둔다. 버전 충돌은 `STALE`, 이미 처리된 요청은 `ALREADY_PROCESSED`로 응답한다 |
| 메일 | `spring-boot-starter-mail`(SMTP)을 쓴다. `MailSender` 인터페이스 뒤에 두어, 로컬에서는 링크를 로그에 출력하는 구현으로 바꿔 쓴다 |
| 오류 응답 | `@RestControllerAdvice`에서 아래 형식으로 통일한다 |

```json
{ "code": "STALE", "message": "업무가 바뀌었어요. 새로 불러올게요", "fields": null }
```

| code | HTTP | 화면 처리 |
|---|---|---|
| `VALIDATION` | 400 | `fields`의 항목별 문구를 입력란 아래에 표시 |
| `UNAUTHENTICATED` | 401 | ① 로그인으로 이동, 로그인 후 원래 주소로 돌아옴 |
| `EMAIL_NOT_VERIFIED` | 403 | ③ 메일 인증 안내로 이동 |
| `LOGIN_LOCKED` | 403 | ① 실패 제한 안내와 [비밀번호 재설정] |
| `FORBIDDEN_ACTION` | 403 | 할 수 없는 이유를 안내 |
| `NOT_FOUND` | 404 | X1 접근 불가. 권한 없는 조회도 같은 코드로 응답 |
| `STALE` | 409 | 안내 후 다시 조회 |
| `ALREADY_PROCESSED` | 409 | "이미 처리된 요청이에요" 후 목록 갱신 |
| `INVALID_LINK` | 410 | 인증·재설정 링크 만료(③, ④), 쓸 수 없는 초대 링크(⑤) |

### 3.4 Entity와 테이블

테이블, 컬럼, 제약, 등록·수정·삭제 규칙의 상세는 `docs/erd.md`를 따른다. 아래는 Entity 요약이다.

| Entity | 주요 필드 | 연관관계·비고 |
|---|---|---|
| `User` | email(고유), passwordHash, name, role(USER/ADMIN), emailVerifiedAt, failedLoginCount, lockedAt, withdrawnAt | 탈퇴하면 email·name을 지우고 행은 남긴다(P26). 실패 횟수는 계정별로 센다 |
| `RefreshToken` | user, tokenHash, expiresAt, createdAt | 쓸 때마다 새 토큰으로 바꾼다. 로그아웃하면 그 토큰을, 비밀번호를 재설정하거나 탈퇴하면 그 사용자의 토큰을 모두 지운다 |
| `EmailToken` | user, type(VERIFY/RESET), tokenHash, expiresAt, usedAt | 인증 24시간, 재설정 1시간(ui-spec 2장) |
| `Team` | name, leader(User), inviteCode | `@Version` |
| `TeamMember` | team, user, joinedAt, leftAt, leftReason(LEFT/REMOVED/WITHDRAWN) | 사람당 한 행. 떠난 뒤에도 남겨 "나간 팀원" 표시에 쓰고, 다시 승인되면 되살린다(P32) |
| `JoinRequest` | team, user, status(PENDING/APPROVED/REJECTED/CANCELED), pendingKey(생성 컬럼), decidedBy, decidedAt | `@Version`. 신청마다 새 행, 대기 중인 신청은 팀·사람당 하나 |
| `Project` | team, creator(User), name, description, dueDate, status(PENDING/REJECTED/ACTIVE/CLOSING/CLOSED), rejectReason, closeType, closeReason, closedAt | `@Version`. creator는 역할 승계 때 바뀐다 |
| `CloseRequest` | project, requestedBy, type(COMPLETE/INCOMPLETE/DISCARD), reason, status, pendingKey(생성 컬럼), rejectReason, decidedBy, decidedAt | `@Version`. 거절된 뒤 다시 요청할 수 있어 별도 테이블로 둔다 |
| `ProjectParticipant` | project, user, addedAt, removedAt | 사람당 한 행. 제외된 뒤에도 남겨 "제외된 참여자" 표시에 쓰고, 다시 추가하면 되살린다 |
| `Task` | project, title, description, createdBy, assignee, dueDate, size(SMALL/MEDIUM/LARGE), status(TODO/IN_PROGRESS/IN_REVIEW/DONE), reviewer, completedBy, completedAt, feedbackType(CHANGES/REOPEN), feedbackReason, feedbackBy, feedbackAt | `@Version`. 담당자·마감일·크기는 함께 있거나 함께 없다(P33) |

**저장하지 않고 계산하는 값**
- 기여도와 점수: 작음 1, 보통 3, 큼 5
- 마감 표시와 조치 분류
- 업무의 "미완료"·"중단" 표시: 프로젝트의 종료 방식과 업무 상태로 계산한다
- 완료 시점의 담당자·크기(P14): 완료한 업무는 바뀌지 않고(P9), 되돌리면 더 이상 완료가 아니므로 현재 값으로 계산하면 된다

연관관계는 `@ManyToOne(fetch = LAZY)`를 기본으로 한다. 목록 조회는 필요한 연관만 `fetch join`이나 DTO 조회로 가져온다.

## 4. API 목록

요청·응답 필드, 권한, 검증, 오류 예시는 `docs/api-spec.md`를 기준으로 한다. 이 장은 전체 목록만 보인다.

- 모든 경로는 `/api` 아래에 둔다.
- 요청과 응답은 JSON이다.
- 상태를 바꾸는 요청 중 동시 수정을 확인하는 대상은 본문에 `version`을 담는다.

### 4.1 계정 (auth)
| 메서드 | 경로 | 기능 | 화면 |
|---|---|---|---|
| POST | `/api/auth/signup` | A1 | ② |
| POST | `/api/auth/verify-email` | A1 메일 링크 확인 | ③ |
| POST | `/api/auth/verify-email/resend` | A1 다시 보내기 | ③ |
| POST | `/api/auth/login` | A2 | ① |
| POST | `/api/auth/refresh` | A2 토큰 재발급(30일 연장) | 공통 |
| POST | `/api/auth/logout` | A2 | 공통 메뉴 |
| GET | `/api/auth/csrf` | CSRF 토큰 쿠키 받기 | 공통 |
| GET | `/api/me` | 로그인 상태와 내 정보 | 공통 |
| POST | `/api/auth/password-reset` | A3 메일 요청 | ④ |
| POST | `/api/auth/password-reset/confirm` | A3 새 비밀번호 | ④ |

### 4.2 홈과 팀 (home, team)
| 메서드 | 경로 | 기능 | 화면 |
|---|---|---|---|
| GET | `/api/home` | F2 처리할 일, 내 팀 | ⑦ |
| GET | `/api/teams` | 내 팀과 진행 중 프로젝트 | 컴퓨터 왼쪽 영역 |
| POST | `/api/teams` | B1 팀 만들기 | W1 |
| GET | `/api/teams/{teamId}` | 팀 정보, 프로젝트 탭(구역별), 팀원 탭 | ⑧ |
| POST | `/api/teams/{teamId}/invite-link` | B1 링크 새로 만들기 | ⑧ |
| GET | `/api/join/{code}` | B2 팀 이름과 내 신청 상태 | ⑤ |
| POST | `/api/join/{code}` | B2 참여 신청 | ⑤ |
| POST | `/api/join-requests/{id}/approve`, `/reject`, `/cancel` | B2 승인·거절·취소 | ⑦, ⑧, ⑤ |
| GET | `/api/teams/{teamId}/members/{userId}/removal-preview` | B3 단계별 점검(종료 대기, 승계 대상, 바뀌는 업무) | ⑨ |
| POST | `/api/teams/{teamId}/members/{userId}/remove` | B3 내보내기(본문: 프로젝트별 승계자. DELETE 본문은 지원이 고르지 않아 POST) | ⑨ |
| POST | `/api/teams/{teamId}/leader` | B4 팀장 넘기기 | ⑧ |
| GET | `/api/teams/{teamId}/leave-check` | B5 맡은 일 확인 | ⑧ |
| POST | `/api/teams/{teamId}/leave` | B5 나가기 | ⑧ |
| DELETE | `/api/teams/{teamId}` | B6 팀 삭제 | ⑧ |

### 4.3 프로젝트 (project)
| 메서드 | 경로 | 기능 | 화면 |
|---|---|---|---|
| POST | `/api/teams/{teamId}/projects` | C1 만들기 | W2 |
| GET | `/api/projects/{projectId}` | 프로젝트, 상태 요약 띠, 현황, 업무 목록, 종료 결과 | ⑩ |
| PUT | `/api/projects/{projectId}` | C1 이름·설명·마감일 수정(세 항목 모두 보냄) | W3 |
| DELETE | `/api/projects/{projectId}` | C1 거절된 프로젝트 삭제 | ⑧, ⑩ |
| POST | `/api/projects/{projectId}/approve`, `/reject`, `/resubmit`, `/cancel` | C1 승인·거절(이유)·다시 요청·취소 | ⑦, ⑩, W2, W6 |
| POST | `/api/projects/{projectId}/participants` | C2 추가 | W3 |
| GET | `/api/projects/{projectId}/participants` | E1 W5 검토자 후보(현재 참여자 목록, 2026-12-29 추가) | W5 |
| GET | `/api/projects/{projectId}/participants/{userId}/removal-preview` | C2 제외 시 바뀌는 업무 | W3, W8 |
| DELETE | `/api/projects/{projectId}/participants/{userId}` | C2 제외 | W3 |
| POST | `/api/projects/{projectId}/close-requests` | G1 종료 요청 또는 바로 종료 | W7 |
| POST | `/api/close-requests/{id}/approve`, `/reject`, `/cancel` | G1 승인·거절(이유)·취소 | ⑦, ⑩, W6 |

기여도(G2)는 `GET /api/projects/{projectId}`의 종료 결과에 담는다. 참여자가 아니면 그 필드를 비워 보낸다.

### 4.4 업무 (task)
| 메서드 | 경로 | 기능 | 화면 |
|---|---|---|---|
| POST | `/api/projects/{projectId}/tasks` | D1 등록 | ⑩ |
| GET | `/api/projects/{projectId}/tasks` | D4 업무 목록(프로젝트 조회의 업무 목록과 같음) | ⑩ |
| GET | `/api/tasks/{taskId}` | 업무 상세와 actions | ⑪ |
| PUT | `/api/tasks/{taskId}` | D2 제목·설명 수정(두 항목 모두 보냄) | ⑪ |
| DELETE | `/api/tasks/{taskId}` | D2 삭제 | ⑪ |
| PUT | `/api/tasks/{taskId}/assignment` | D3 담당자·마감일·크기 | W4 |
| POST | `/api/tasks/{taskId}/start` | E1 시작 | ⑪ |
| POST | `/api/tasks/{taskId}/review-request` | E1 검토 요청 | W5 |
| POST | `/api/tasks/{taskId}/review-cancel` | E1 검토 요청 취소 | ⑪ |
| POST | `/api/tasks/{taskId}/complete` | E1 직접 완료, E2 검토 완료 | ⑪ |
| POST | `/api/tasks/{taskId}/request-changes` | E2 수정 요청(이유) | W6 |
| POST | `/api/tasks/{taskId}/reopen` | E2 완료 되돌리기(이유) | W6 |

### 4.5 기능별 확인

| 기능 | API |
|---|---|
| A1~A3 | 4.1 |
| B1~B6 | 4.2 |
| C1, C2, G1, G2 | 4.3 |
| D1~D3, E1, E2 | 4.4 |
| D4 업무 목록·필터 | 프로젝트 조회에 정렬된 목록을 담고, 필터는 화면에서 처리한다 |
| F1 현황 | 프로젝트 조회에 상태 요약과 조치 목록을 담는다 |
| F2 처리할 일 | `GET /api/home` |
| H1 개인정보·문의 | API 없음. 정적 화면 ⑥에서 운영자 이메일 링크로 문의를 받는다(7.1) |
| 운영자 처리(P20, P25, 탈퇴) | 4.6 |

### 4.6 운영자 (admin)

- 관리 화면은 만들지 않는다. 운영자가 ADMIN 계정으로 로그인한 뒤 API를 직접 호출한다.
- 규칙은 기존 Service를 재사용해 일반 기능과 똑같이 적용한다.
- ADMIN 지정은 DB에서 직접 한다.

| 메서드 | 경로 | 하는 일 | 근거 |
|---|---|---|---|
| GET | `/api/admin/users?email=` | 계정, 소속 팀과 역할만 조회 | P27 |
| GET | `/api/admin/teams/{teamId}` | 팀 구성과 역할만 조회 | P27 |
| POST | `/api/admin/teams/{teamId}/leader` | 팀장 교체. 메일 안내와 3일 이의 확인은 운영자가 직접 마친 뒤 호출 | P20 |
| DELETE | `/api/admin/teams/{teamId}` | 다른 팀원이 있는 팀 삭제 | P25 |
| POST | `/api/admin/users/{userId}/withdraw` | 탈퇴 처리. 팀장이나 만든 사람의 역할이 남아 있으면 거부한다. 남은 업무는 B3과 같게 정리하고 계정을 익명화한다 | PRD 7.1, P26 |

- 프로젝트와 업무 내용을 조회하는 운영자 API는 두지 않는다(P27).
- 문의한 사람이 동의하면, 그 사람의 화면을 함께 보는 방식으로 확인한다.

## 5. 프론트엔드 (frontend/)

### 5.1 화면과 경로 (App Router)

| 경로 | 화면 | 로그인 |
|---|---|---|
| `/login` | ① 로그인 | 전 |
| `/signup` | ② 가입 | 전 |
| `/verify-email` | ③ 메일 인증 안내, 메일 링크 처리(`?token=`) | 전 |
| `/reset-password` | ④ 재설정(메일 요청 / `?token=`이면 새 비밀번호) | 전 |
| `/join/[code]` | ⑤ 참여 신청 | 전·후 |
| `/privacy` | ⑥ 개인정보 안내·문의 | 전·후 |
| `/` | ⑦ 홈 | 후 |
| `/teams/[teamId]` | ⑧ 팀(`?tab=members`로 팀원 탭) | 후 |
| `/teams/[teamId]/remove/[userId]` | ⑨ 팀원 내보내기 | 후 |
| `/projects/[projectId]` | ⑩ 프로젝트 | 후 |
| `/projects/[projectId]/tasks/[taskId]` | ⑪ 업무 상세. 넓은 화면에서는 ⑩ 오른쪽 패널로 보여 준다 | 후 |
| 404 응답 또는 없는 경로 | X1 접근 불가 | 전·후 |

로그인이 필요한 경로는 공통 레이아웃에서 `GET /api/me`로 확인한다.
- `UNAUTHENTICATED`(401)를 받으면 보관한 토큰을 지우고 `/login?next=원래주소`로 보낸다. Refresh는 보류했다(2026-12-29).
- `EMAIL_NOT_VERIFIED`면 `/verify-email`로 보낸다.

### 5.2 폴더

```text
frontend
├─ app/            경로별 화면 (5.1)
├─ components/
│   ├─ task/       TaskRow, DueChip, StatusChip, Stepper, ActionBar
│   ├─ people/     Avatar, PersonName(미정·나간 팀원 표시)
│   ├─ sheets/     W1~W7 작은 창, ConfirmDialog(W8)
│   └─ common/     Button, Field, Toast, EmptyState, TopBar, SideNav
├─ lib/api/        fetch 래퍼(Bearer 헤더, 401이면 토큰을 지우고 ①로, 오류 코드 처리),
│                  도메인별 호출 함수
├─ lib/hooks/      useHome, useProject, useTask 같은 조회·갱신 훅
├─ types/          API 요청·응답 타입
└─ styles/         globals.css (prototype/styles.css에서 옮김)
```

**화면 코드와 API 코드의 경계:** `app/`과 `components/`는 `lib/api/`의 함수만 부르고, URL이나 오류 코드를 직접 다루지 않는다. 백엔드 API가 바뀌어도 고칠 곳이 `lib/api/`와 `types/`로 모인다.

### 5.3 스타일

- `prototype/styles.css`의 `:root` 변수(색, 글자, 간격, 모양)와 구성 요소 클래스를 `styles/globals.css`로 옮겨 쓴다.
- 보드용 클래스(`board`, `frame`)처럼 프로토타입 전용인 것은 뺀다.
- 값은 변수로만 쓰고, design-guide의 값을 바꿀 때는 변수를 고친다.
- CSS 라이브러리는 추가하지 않는다.

### 5.4 상태

| 종류 | 관리 방법 |
|---|---|
| 서버 데이터(홈, 팀, 프로젝트, 업무) | 훅에서 조회해 React state에 둔다. 화면에 들어올 때와 동작이 성공한 뒤 다시 불러온다 |
| 로그인 사용자 | 공통 레이아웃에서 `GET /api/me`로 한 번 불러와 Context로 공유한다 |
| 화면 상태 | 팀 탭과 선택한 업무(패널)는 URL로 관리한다. 담당자 필터와 완료 묶음 접힘은 컴포넌트 state로 관리한다 |
| 입력과 창 | 입력값, 오류 문구, 열린 작은 창, ⑨의 현재 단계와 고른 승계자, 짧은 안내 |

필터는 프로젝트 하나의 업무만 대상으로 하므로, 서버를 다시 부르지 않고 받은 목록을 화면에서 거른다.

## 6. 로컬 개발 환경

### 6.1 구성

| 대상 | 주소 | 비고 |
|---|---|---|
| Next.js 개발 서버 | `http://127.0.0.1:3000` | 브라우저는 이 주소로 연다. 현재 PC에서만 접속한다 |
| Spring Boot | `http://127.0.0.1:8080` | 현재 PC에서만 접속한다 |
| MySQL | `localhost:3306` | Mac에 직접 설치. DB `teamplan`, 개발용 계정 |

```text
브라우저(127.0.0.1:3000 화면) → 127.0.0.1:8080/api/projects/100/tasks → MySQL
```

- **연결 방식(2026-12-28 변경):** 화면은 환경 변수 `NEXT_PUBLIC_API_BASE_URL`(예: `http://127.0.0.1:8080`)에 `/api/...`를 붙여 백엔드를 직접 부른다. Next.js rewrites는 쓰지 않는다.
- 화면과 API의 출처가 달라서 백엔드에 CORS를 설정한다. 허용하는 출처는 `cors.allowed-origin`(현재 `http://127.0.0.1:3000`) 하나다. `localhost:3000`으로 열면 출처가 달라 막힌다.
- 인증은 Bearer 헤더로 하므로 쿠키를 허용하지 않는다. CORS는 메서드 `GET`·`POST`, 헤더 `Authorization`·`Content-Type`만 허용한다(2026-12-29).

### 6.2 저장소와 설정

```text
team-project-manager/
├─ frontend/     Next.js
├─ backend/      Spring Boot
├─ docs/
└─ prototype/
```

| 위치 | 파일 | 내용 |
|---|---|---|
| backend | `application.yml` | 공통 설정, 시간대 Asia/Seoul |
| backend | `application.yaml` | 공통 설정. `teamplan.jwt.issuer`, `teamplan.jwt.access-token-minutes`(30), `cors.allowed-origin` |
| backend | `application-local.yaml` | Git에 올리지 않는다. JWT 서명 키 `teamplan.jwt.secret`(Base64, 32바이트 이상). 예시는 `application-local.example.yaml`. DB를 연결하면 DB 주소·계정도 둔다 |
| frontend | `.env.local` | 백엔드 주소 `NEXT_PUBLIC_API_BASE_URL`. 예시는 `.env.example` |

- 백엔드는 Java 17과 Gradle, 프론트엔드는 TypeScript로 만든다.
- DB 비밀번호, JWT 서명 키, SMTP 계정 같은 비밀 값은 Git에 올리지 않는다.
- 예시 파일(`application-local.example.yml`, `.env.example`)만 올린다.

### 6.3 실행 순서

1. Homebrew 등으로 설치한 MySQL을 실행하고 `teamplan` DB를 만든다.
2. backend를 `local` 프로필로 실행한다. 개발 초기에는 JPA가 테이블을 만든다.
3. frontend 개발 서버를 실행하고 `http://127.0.0.1:3000`을 연다.
4. 가입하면 인증 메일 대신 backend 로그에 인증 링크가 찍힌다. 그 링크를 열어 인증한다.

## 7. 개발 시 결정

### 7.1 결정한 내용 (2026-12-23)

| 구분 | 항목 | 결정 | 이유 |
|---|---|---|---|
| 인증 | 인증 방식 | Spring Security OAuth2 Resource Server, `JwtEncoder`·`JwtDecoder`(HS256). `Authorization: Bearer` 헤더로 보내고 쿠키는 쓰지 않는다. 화면은 토큰을 React 메모리 상태에만 둔다. 새로고침하거나 탭을 닫으면 다시 로그인하고, 로그아웃하면 지운다(2026-12-29 변경. 처음 결정은 HttpOnly 쿠키, 그다음 sessionStorage) | 사용자 결정. 별도 인증 서버 없이 Stateless API로 만든다. 브라우저 저장소에 두지 않아 저장소를 노리는 XSS로는 읽히지 않지만, 화면 코드는 토큰을 읽을 수 있으므로 다른 곳에 복사하거나 로그로 남기지 않는다 |
| 인증 | 토큰 구성 | Access JWT 30분만 쓴다. Refresh 토큰과 "마지막 사용 후 30일 유지"는 보류하고 DB를 연결하는 단계에서 다시 정한다(2026-12-29) | 사용자 결정. 30분이 지나면 다시 로그인한다 |
| 인증 | CSRF 보호 | 쓰지 않는다(2026-12-29 변경. 이전 결정은 `XSRF-TOKEN` 쿠키) | Bearer 헤더 인증에는 CSRF 공격이 성립하지 않는다 |
| 인증 | 메일 인증 전 계정 | 로그인은 허용하고, 팀 관련 API는 `EMAIL_NOT_VERIFIED`로 막아 ③으로 보낸다 | ③의 "인증 메일 다시 받기"를 로그인한 사용자 기준으로 처리할 수 있다 |
| 인증 | 로그인 실패 횟수 | 계정별 | ui-spec ①의 "같은 계정에 5번 연속" 기준과 같다 |
| 인증 | 비밀번호 저장 | BCrypt | Spring Security 기본 |
| CORS | 로컬 연결 | 화면이 `NEXT_PUBLIC_API_BASE_URL`로 백엔드를 직접 부르고, 백엔드는 로컬 프론트엔드 주소 하나만 CORS로 허용한다(2026-12-28 변경. 이전 결정은 Next.js rewrites 프록시) | 사용자 결정. API 주소를 환경 변수 하나로 관리한다 |
| 기타 | 언어와 빌드 | 프론트 TypeScript, 백엔드 Java 17과 Gradle | API 응답 타입을 화면에서 검사하고, Spring Boot 3의 최소 버전과 기본 빌드 도구를 쓴다 |
| 기타 | 스키마 관리 | 개발 초기에는 `ddl-auto`. 공개 전에 다시 결정(7.2) | 초기에는 Entity 변경이 잦다 |
| 기타 | 로컬 MySQL | Mac에 직접 설치 | 새 도구가 필요 없다 |
| 기획 | H1 문의 방식 | 운영자 이메일 링크. 문의 API 없음 | ui-spec 2장과 같다. 가입한 이메일로 본인을 확인하기 쉽다 |
| 기획 | W4 크기 기본값 | 두지 않음 | 크기가 기여도 점수에 바로 반영되므로 직접 고르게 한다 |
| 기획 | 폐기 프로젝트의 완료 기록 | 참여자에게만 공개 | 기여도와 같은 범위로 맞춘다 |
| 기획 | 운영자 작업 수단 | 관리자 전용 API(4.6), 화면 없음 | 기존 Service 규칙을 재사용해 손으로 DB를 고칠 때의 실수를 막는다 |
| API | 필드 이름 | camelCase | Java DTO와 TypeScript 관례와 같다. 컬럼 대응은 api-spec 2.6 |
| API | 시각 형식 | ISO 8601, 한국 시간 오프셋(`+09:00`). 날짜는 `YYYY-MM-DD` | 화면이 변환 없이 표시한다. DB 저장은 UTC 그대로 |
| API | 목록 페이지 | 나누지 않음 | 팀 단위라 항목이 적고 화면이 전체 목록 기준으로 묶음을 그린다 |
| API | 메일 다시 보내기 | 같은 계정·종류 60초에 한 번 | 발송 한도와 스팸 분류를 막는다. email_tokens.created_at으로 판단 |

**JWT 선택에 따른 한계**
- 로그아웃하거나 비밀번호를 재설정해도, 이미 발급한 Access JWT는 만료(최대 30분)될 때까지 서명상 유효하다.
- 다만 다음 경우의 접근은 즉시 막힌다. 필터가 요청마다 사용자 상태를 DB에서 확인하고, Service가 팀 소속과 권한을 DB에서 확인하기 때문이다.
  - 탈퇴한 사람
  - 잠긴 사람
  - 내보낸 팀원
  - 제외된 참여자
- 로그아웃하면 화면이 보관한 토큰을 지우므로 A2의 "로그아웃한 뒤에는 팀 화면을 열 수 없다"를 지킨다(로그아웃 화면은 아직 없음).

### 7.2 남은 결정

| 항목 | 정할 때 | 참고 |
|---|---|---|
| 배포 때 도메인 | 배포 방식을 정할 때 | 같은 도메인(경로로 나눔)이면 CORS가 필요 없다. 다른 도메인이면 화면 출처만 허용하는 CORS와 `allowCredentials`, 쿠키 `SameSite=None; Secure`가 필요하다 |
| 메일 발송 서비스 | 공개 준비 때(PRD 10.1) | SMTP 설정만 바꾸면 되도록 `MailSender` 뒤에 둔다. 그 전까지는 로그 출력으로 개발한다 |
| 스키마 관리 도구 | 공개 전 | 실제 사용자 데이터가 생기기 전에 마이그레이션 도구(예: Flyway) 도입 여부를 정한다 |
