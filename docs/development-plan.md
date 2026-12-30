# 팀플랜 첫 버전 개발 계획

- 작성일: 2026-12-23
- 상태: 초안. 프로젝트와 코드는 아직 만들지 않았다
- 기준 문서
  - 기능·정책: `docs/prd.md`, `docs/features.md`(5장 권한, 6장 P1~P34)
  - 화면: `docs/ui-spec.md`, `docs/design-guide.md`, `prototype/`
  - 설계: `docs/architecture.md`, `docs/erd.md`, `docs/api-spec.md`

이 문서는 첫 버전(MVP)을 만드는 작업 순서를 정한다. 기능과 정책은 위 문서를 따르며, 이 문서에서 새로 정한 기능은 없다. "제안"이라고 적은 것은 확정이 아니며 착수 전에 사용자가 정한다.

## 현재 단계 (2026-12-28, 2026-12-29 인증 추가)

업무 등록과 업무 목록 조회, 회원가입·로그인, 업무 상태 변경을 구현한다. 실제 MySQL·JPA 연결은 다음 개발 단계에서 진행한다. 코드는 `CLAUDE.md`의 "개발 업무 규칙"을 따른다.

**범위**
- 업무 등록: TASK-1(D1). 요청, 응답, 검증, 오류는 api-spec 9장 TASK-1을 따른다.
- 업무 목록 조회: TASK-12(`GET /api/projects/{projectId}/tasks`, TaskRow 목록). 화면은 ⑩ 프로젝트의 업무 목록과 업무 추가 입력란이다.
- 저장: `@Repository`를 붙인 일반 클래스와 `ArrayList`를 쓴다. 로컬에서만 실행한다.
- 테스트 데이터: 사용자, 팀, 팀원, ACTIVE 프로젝트, 참여자, 업무를 서버에만 두고 모든 요청이 같은 저장소를 쓴다. 서버를 다시 켜면 처음 상태로 돌아간다.
- 현재 사용자: 검증된 JWT의 `sub`로 찾은 회원이다. 개발용 고정 사용자는 지웠다(2026-12-29).
- 회원가입·로그인(2026-12-29): AUTH-1, AUTH-4, AUTH-8과 ①②③(임시) 화면. Bearer Access JWT(30분, HS256), BCrypt, 5번 실패 잠금. 가입한 계정은 메모리 저장소에 두어 서버를 다시 켜면 사라진다. 가상 계정 1~6은 메일 인증을 마친 계정이다.
- 업무 상태 변경(2026-12-29): TASK-2(업무 상세), TASK-6~11(시작, 검토 요청, 검토 요청 취소, 완료, 수정 요청, 완료 되돌리기), PROJ-12(참여자 목록, 새로 추가)와 ⑪ 업무 상세, W5·W6·W8. ⑩ 업무 줄을 누르면 ⑪로 간다. 상태를 바꾼 뒤 ⑪은 업무를 다시 불러오고, ⑩으로 돌아가면 목록을 다시 불러온다. TaskDetail의 `assign`·`edit`·`delete`는 기능이 없어 `null`이다. 컴퓨터 화면의 오른쪽 패널 배치는 아직 없다.
- 토큰 보관(2026-12-29 변경): React 메모리 상태에만 둔다. 새로고침하면 다시 로그인한다. ⑩ 위쪽 [메뉴] → [로그아웃] → W8 확인 후 토큰을 지우고 ①로 간다.
- 인증에서 보류한 것: Refresh와 30일 로그인 유지(AUTH-5), 서버 로그아웃(AUTH-6), 메일 발송(AUTH-2, AUTH-3), 비밀번호 재설정(AUTH-9, AUTH-10). CSRF(AUTH-7)는 쓰지 않는다.

**작업 분담**

| 담당 | 내용 |
|---|---|
| AI | 프로젝트 구성(`backend/`, `frontend/`), DTO, Controller, 데이터 모델, 임시 Repository, 목록 조회 기능, 프론트엔드, 업무 상태 변경 Service(2026-12-29 사용자 결정) |
| 사용자 | 업무 등록 Service의 핵심 메서드 |

- AI는 Controller가 부를 수 있도록 그 메서드의 이름, 매개변수, 반환형만 만들어 둔다. 본문은 작성하거나 고치지 않는다.

**하지 않는 것**
- MySQL·JPA 연결(`@Entity`, `JpaRepository`, DB 설정)
- 업무 수정·삭제·지정·진행·검토, 프로젝트·팀 API, 메일

**작업 목록과의 관계**
- 5장의 T0-2, T0-3, T0-4 일부와 T1-1·T1-3·T1-5 일부(가입·로그인, 보류한 항목 제외), T3-3(D1 등록만), T3-5(업무 목록과 추가 입력란만)를 로컬 저장소로 먼저 만든다. T1-1~T1-5의 쿠키·CSRF·Refresh 관련 내용은 architecture 7.1(2026-12-29 변경)을 따른다. 남은 부분과 DB 연결은 다음 단계에서 이 작업들을 이어서 진행한다.
- 오늘 코드는 `CLAUDE.md` 개발 업무 규칙(Java 21, Spring Boot 4.1.x, JavaScript, `controller`·`service`·`repository`·`dto`·`entity` 패키지)을 따른다. 3장과 T0-3·T0-4의 기술·구조 표기와 다른 점은 `CLAUDE.md` "알려진 문서 간 차이"에 있으며 아직 정리하지 않았다.

**시작 전에 확인할 것**
- 목록 조회 API: 업무 목록만 돌려주는 TASK-12를 새로 두기로 했다(2026-12-28). api-spec 1장·3장·9장, architecture 4.4에 반영했다.
- 참여자 목록 API: W5 검토자 후보만 돌려주는 PROJ-12를 새로 두기로 했다(2026-12-29). api-spec 1장·3장·7장, architecture 4장에 반영했다.
- TaskRow 계산값 중 정하지 않은 것: flags에서 `CHANGES_REQUESTED`·`PROJECT_CLOSING`의 순서, 완료·종료 업무의 `daysLeft`, 종료한 프로젝트의 flags. 테스트 데이터가 ACTIVE 프로젝트뿐이고 수정 요청 기록이 없으면 오늘 결과에는 영향이 없다.

## 1. 진행 원칙

- **세로로 자른다:** 한 작업이 DB → API → 화면까지 하나의 기능을 끝까지 만든다. 단계가 끝날 때마다 브라우저에서 실제로 써 볼 수 있다.
- **기준 문서를 바꾸지 않고 따른다:** 구현 중 문서와 다르게 만들어야 하면 코드를 먼저 바꾸지 않는다. 사용자에게 묻고 문서를 고친 뒤 구현한다(CLAUDE.md 공통 규칙).
- **권한과 정책은 서버가 지킨다:** 화면은 `actions`로 버튼만 숨긴다. 모든 판단은 Service와 `*Permission`이 다시 확인한다(architecture 3.2).
- **작업 하나 = 확인 가능한 결과 하나:** 각 작업의 "완료 확인"을 통과해야 다음 작업으로 넘어간다.
- **PRD 9장 단계와의 대응:** 아래 작업 단계는 PRD 9장의 1~5단계를 따른다. 다만 B3(내보내기)·B5(나가기)는 features 2장의 의존 관계("C1·D3·E1 이후 완성")에 따라 업무 기능 뒤(5단계 작업)에서 마무리한다.

| 이 문서의 단계 | PRD 9장 | 기능 |
|---|---|---|
| P0 준비 | - | 저장소, 골격, 공통 처리 |
| P1 계정 | 1 | A1, A2, A3, H1(정적 화면) |
| P2 팀 | 1 | B1, B2, B4, B6 |
| P3 프로젝트와 업무 | 2 | C1, C2, D1, D2, D3, D4 |
| P4 진행·검토·현황 | 3 | E1, E2, F1, F2 |
| P5 팀 운영 마무리 | 1(완성) | B3, B5 |
| P6 종료와 기여도 | 4 | G1, G2 |
| P7 운영자와 공개 준비 | 5 | 5.4 운영자 API, 공개 준비, 전체 점검 |

## 2. 착수 전 결정과 문서 정리

검토(2026-12-23)에서 남은 항목이다. 막는 작업이 시작되기 전까지만 정하면 된다. 이 문서는 어느 쪽으로도 정하지 않았다.

### 2.1 사람이 결정할 것

| 번호 | 결정할 내용 | 근거 | 막는 작업 |
|---|---|---|---|
| Q1 | 기준 문서: features.md의 📌 항목(비밀번호 조건, 링크 유효 시간, 지난 날짜, 정렬, 시간대, 반올림)을 ui-spec 2장의 결정으로 옮길지 | CLAUDE.md "알려진 문서 간 차이", features 7장 | T1-2 |
| Q2 | 테스트 도구와 테스트 DB. 제안: JUnit 5 + Spring Boot Test(MockMvc), 로컬 MySQL의 `teamplan_test` DB. 생성 컬럼과 CHECK 때문에 H2는 맞지 않는다 | architecture 7.1에 없음 | T0-3 |
| Q3 | 동시 요청을 막는 잠금 방식. 제안: 상태를 바꾸는 요청은 팀 행을 먼저 `SELECT … FOR UPDATE`로 잠근다 | architecture 3.3은 `@Version`만 있음 | T2-3 이후 모든 변경 API |
| Q4 | 스스로 나갔다 다시 승인된 사람이 예전 프로젝트 참여자로 돌아오는지 | erd 2.5·2.8, features P22·P32 | T2-2(승인), T5-2 |
| Q5 | 역할을 이어받은 뒤 종료 요청을 취소할 수 있는 사람(요청한 사람 / 현재 만든 사람) | features P4, api-spec CLOSE-4 | T6-1 |
| Q6 | 종료 전에 제외된 참여자가 기여도를 볼 수 있는지 | features 5.2, api-spec PROJ-2 | T6-2 |
| Q7 | 업무의 "수정 요청" 표시가 언제 사라지는지 | features P21, api-spec 2.5 | T4-2 |
| Q8 | 업무 줄에 검토자 이름을 보여 줄지 | prototype ⑩, design-guide 4.1, api-spec TaskRow | T3-5, T4-2 |

### 2.2 정책 변경 없이 고칠 문서 오류

| 번호 | 문서와 위치 | 고칠 내용 | 막는 작업 |
|---|---|---|---|
| F1 | api-spec 2.2, architecture 3.3 | 메일 인증 전에도 `GET /api/join/{code}`는 허용(JOIN-1은 인증 "없음") | T2-2 |
| F2 | api-spec TEAM-5 | 승계 대상을 ACTIVE·CLOSING으로(erd 2.5, ui-spec ⑨와 맞춤) | T5-1 |
| F3 | api-spec TASK-3·4, erd 2.10 | "등록한 사람"에 "현재 참여자" 조건 추가(features 5.3) | T3-3 |
| F4 | erd 2.6·2.7·2.9·2.10 | CHECK 보완: 처리자·처리 시각, 프로젝트 종료 사유, 검토자 ≠ 담당자 | T3-1, T3-3 |
| F5 | api-spec PROJ-9 | `version` 추가(PROJ-11과 맞춤) | T3-2 |
| F6 | prototype ⑧ | "조치가 필요한 업무 4개" → 5개, 초대 링크 `/j/` → `/join/` | T2-4 |

### 2.3 공개 전에 정해도 되는 것

architecture 7.2의 배포 도메인, 메일 발송 서비스, 스키마 관리 도구. 그리고 features 7장의 이용약관과 개인정보 보관 기준. 모두 T7-2에서 다룬다.

## 3. 디렉터리 구성 (제안)

기존 `docs/`, `prototype/`, `design-captures/`, `CLAUDE.md`는 위치와 내용을 그대로 둔다.

```text
team-project-manager/
├─ CLAUDE.md
├─ README.md                  실행 방법 요약 (T0-2)
├─ .gitignore                 비밀 값·빌드 결과 제외
├─ docs/                      기존 문서 + development-plan.md
├─ prototype/                 기존 정적 화면 (수정하지 않고 참고만)
├─ design-captures/           기존 참고 화면
├─ backend/                   Spring Boot (Java 17, Gradle)
│  ├─ build.gradle, settings.gradle, gradlew
│  └─ src/
│     ├─ main/java/com/teamplan/
│     │  ├─ TeamplanApplication.java
│     │  ├─ common/           security, exception(ErrorCode, ApiException, 오류 응답),
│     │  │                    time(Clock), mail(MailSender, LogMailSender), web(로그인 사용자 주입)
│     │  ├─ auth/             가입, 메일 인증, 로그인, 토큰, 재설정
│     │  ├─ user/             User, 탈퇴 익명화
│     │  ├─ team/             Team, TeamMember, JoinRequest, 내보내기, 팀장 넘기기
│     │  ├─ project/          Project, ProjectParticipant, CloseRequest, 기여도
│     │  ├─ task/             Task, 지정, 진행과 검토, 사람이 빠질 때 정리
│     │  ├─ home/             처리할 일 (읽기 전용)
│     │  └─ admin/            운영자 API
│     ├─ main/resources/
│     │  ├─ application.yml
│     │  ├─ application-local.example.yml   Git에 올림
│     │  └─ application-local.yml           Git에 올리지 않음
│     └─ test/java/com/teamplan/            도메인 패키지별 테스트
└─ frontend/                  Next.js (App Router, TypeScript)
   ├─ package.json, next.config.ts, .env.local(NEXT_PUBLIC_API_BASE_URL), tsconfig.json
   ├─ .env.example            Git에 올림 (.env.local은 올리지 않음)
   ├─ app/                    architecture 5.1의 경로
   │  ├─ (public)/login, signup, verify-email, reset-password, join/[code], privacy
   │  ├─ (app)/layout.tsx     로그인 확인, 3영역 배치
   │  ├─ (app)/page.tsx       ⑦ 홈
   │  ├─ (app)/teams/[teamId]/..., projects/[projectId]/...
   │  └─ not-found.tsx        X1
   ├─ components/             task/, people/, sheets/, common/ (architecture 5.2)
   ├─ lib/api/                fetch 래퍼, 도메인별 호출 함수
   ├─ lib/hooks/              조회·갱신 훅
   ├─ types/                  api-spec의 요청·응답 타입
   └─ styles/globals.css      prototype/styles.css의 :root 변수와 구성 요소
```

- `(public)`, `(app)`은 Next.js 경로 묶음으로, 주소에는 나타나지 않는다. 로그인 전후 레이아웃을 나누는 용도다.
- 공개 전 마이그레이션 SQL을 쓰기로 하면 `backend/src/main/resources/db/`를 추가한다(T7-2).

## 4. 작업 순서와 의존 관계

```mermaid
flowchart TD
  T01[T0-1 결정·문서 정리] --> T03
  T02[T0-2 저장소] --> T03[T0-3 backend 골격] & T04[T0-4 frontend 골격]
  T03 --> T11[T1-1 보안·내 정보]
  T11 --> T12[T1-2 가입·메일 인증] --> T13[T1-3 로그인·토큰] --> T14[T1-4 재설정]
  T04 --> T15[T1-5 계정 화면]
  T12 & T13 & T14 --> T15
  T15 --> CA((확인 A))
  CA --> T21[T2-1 팀 기본] --> T22[T2-2 초대·참여 신청] --> T23[T2-3 팀장 넘기기·팀 삭제]
  T21 & T22 & T23 --> T24[T2-4 팀 화면] --> CB((확인 B))
  CB --> T31[T3-1 프로젝트] --> T32[T3-2 참여자]
  T31 --> T33[T3-3 업무 등록·수정·지정]
  T33 --> T34[T3-4 사람이 빠질 때 정리]
  T32 & T34 --> T35[T3-5 프로젝트·업무 화면] --> CC((확인 C))
  CC --> T41[T4-1 진행과 검토] --> T42[T4-2 계산값·현황] --> T43[T4-3 홈]
  T41 & T42 & T43 --> T44[T4-4 진행·현황·홈 화면] --> CD((확인 D: 실제 팀 사용))
  CD --> T51[T5-1 내보내기] & T52[T5-2 나가기]
  T51 & T52 --> T53[T5-3 내보내기·나가기 화면]
  CD --> T61[T6-1 종료 요청] --> T62[T6-2 기여도] --> T63[T6-3 종료 화면]
  T53 & T63 --> CE((확인 E))
  CE --> T71[T7-1 운영자 API] --> T72[T7-2 공개 준비·전체 점검]
```

- P5와 P6은 서로 의존하지 않는다. 둘 중 무엇을 먼저 해도 된다.
- 확인 A~E는 그때까지 만든 기능을 브라우저에서 처음부터 끝까지 써 보는 지점이다(6장).

## 5. 작업 목록

각 작업의 항목은 다음과 같다.
- **범위:** 만들 것과 만들지 않을 것
- **참고:** 읽을 문서의 위치
- **코드:** 만들거나 고칠 코드 영역
- **선행:** 먼저 끝나야 하는 작업과 결정
- **완료 확인:** 통과해야 하는 검사

공통 완료 조건(모든 작업): 백엔드 테스트가 모두 통과한다. 프론트엔드 타입 검사와 빌드가 통과한다. 비밀 값이 커밋에 없다. 문서와 다르게 만든 곳이 없다.

### P0 준비

#### T0-1 착수 전 결정과 문서 정리
- **범위:** 2.1의 Q1·Q2를 정하고 2.2의 F1~F6 중 P1~P3에 걸린 것(F1, F3, F4, F5, F6)을 문서에 반영한다. 나머지 결정은 막는 작업 전에 정한다.
- **참고:** 이 문서 2장
- **코드:** 없음(문서만)
- **선행:** 없음
- **완료 확인:** 2장 표에서 반영한 항목에 날짜가 적혀 있다. 관련 문서끼리 내용이 같다.

#### T0-2 저장소 구성
- **범위:** 3장의 최상위 폴더, `.gitignore`(`application-local.yml`, `.env.local`, `build/`, `node_modules/`, `.next/`), `README.md`의 실행 순서(architecture 6.3)
- **참고:** architecture 6.2
- **코드:** 루트 파일
- **선행:** 없음
- **완료 확인:** `git status`에 비밀 값 파일이 나타나지 않는다. `docs/`와 `prototype/`에 변경이 없다.

#### T0-3 backend 골격과 공통 처리
- **범위**
  - Spring Boot 3, Java 17, Gradle 프로젝트. 의존성은 Web, Validation, Security, Data JPA, MySQL, Mail, 테스트
  - `local` 프로필, MySQL `teamplan` 연결, `ddl-auto`, `hibernate.jdbc.time_zone=UTC`
  - `common`: 오류 응답 형식과 `ErrorCode`(api-spec 2.4), `@RestControllerAdvice`, `Clock` 빈(Asia/Seoul), `MailSender` 인터페이스와 로그 출력 구현
  - 입력값 공통 처리: 문자열 앞뒤 공백 제거, enum 변환 실패와 JSON 형식 오류를 `VALIDATION`으로
  - 시각 직렬화: `+09:00` 오프셋의 ISO 8601(api-spec 1장)
- **만들지 않을 것:** 도메인 Entity와 API
- **참고:** architecture 3.1~3.3, 6장, api-spec 1장·2.1·2.4·2.7, erd 1.2·7장
- **코드:** `backend/` 전체 골격, `common/`
- **선행:** T0-2, Q2
- **완료 확인**
  - 앱이 `local` 프로필로 뜨고 MySQL에 연결된다.
  - 테스트: 없는 경로를 부르면 api-spec 2.4 형식의 오류가 온다. 고정한 `Clock`으로 "오늘"을 바꿀 수 있다.

#### T0-4 frontend 골격과 공통 구성 요소
- **범위**
  - Next.js(App Router, TypeScript) 프로젝트, `NEXT_PUBLIC_API_BASE_URL`로 백엔드(`127.0.0.1:8080`)를 직접 부르고 백엔드에 CORS 허용(architecture 6.1)
  - `styles/globals.css`: prototype `styles.css`의 `:root` 변수와 구성 요소 클래스를 옮긴다. `board`, `frame` 같은 보드 전용 클래스는 뺀다
  - `lib/api` fetch 래퍼: CSRF 헤더, 401이면 refresh 후 한 번 재시도, 오류 코드를 화면용 값으로 변환
  - `components/common`: Button, Field, TopBar, Toast, EmptyState. `components/sheets`: 작은 창 틀과 ConfirmDialog(W8)
  - X1 화면(`not-found`)
- **만들지 않을 것:** 화면별 기능, CSS 라이브러리
- **참고:** architecture 5장, design-guide 전체, ui-spec 5장(W8)·예외 화면, prototype
- **코드:** `frontend/` 전체 골격
- **선행:** T0-2
- **완료 확인**
  - `127.0.0.1:3000`에서 X1 화면과 공통 구성 요소가 prototype과 같은 색·글자·간격으로 보인다(나란히 열어 비교).
  - CSS에 색·크기 값을 직접 쓴 곳이 없다(`:root` 변수만 사용).
  - 휴대폰 폭(360px)과 컴퓨터 폭에서 깨지지 않는다.

### P1 계정 (A1~A3, H1)

#### T1-1 보안 설정과 내 정보
- **범위:** `User` Entity(erd 2.1), Security 설정(STATELESS, CSRF 쿠키), `JwtProvider`·`JwtAuthenticationFilter`, 로그인 사용자 주입, 인증 전 계정 막기(F1 반영). AUTH-7, AUTH-8
- **참고:** architecture 3.3·7.1, api-spec 2.2·AUTH-7·8, erd 2.1
- **코드:** `common/security`, `auth/`, `user/`
- **선행:** T0-3, T0-1(F1)
- **완료 확인:** 테스트 — 토큰 없이 AUTH-8은 `UNAUTHENTICATED`. 잘못 서명한 토큰과 만료 토큰은 401. 인증 전 계정은 `/api/me`만 통과한다. CSRF 헤더가 없는 POST는 거부된다.

#### T1-2 가입과 메일 인증 (A1)
- **범위:** AUTH-1~3, `email_tokens`(erd 2.2), 토큰 해시, 24시간 만료, 이전 토큰 무효화, 60초 발급 간격, 비밀번호·이름·이메일 검증
- **참고:** features A1, ui-spec ②③, api-spec AUTH-1~3·2.7, erd 2.1·2.2
- **코드:** `auth/`, `common/mail`
- **선행:** T1-1, Q1
- **완료 확인:** 테스트 — 중복 이메일 `DUPLICATE_EMAIL`, 비밀번호 조건 실패, 만료·사용한 링크 `INVALID_LINK`, 60초 안 재요청 `TOO_MANY_REQUESTS`. 로그에 찍힌 링크로 인증하면 `emailVerified`가 true가 된다.

#### T1-3 로그인, 토큰 재발급, 로그아웃 (A2)
- **범위:** AUTH-4~6, `refresh_tokens`(erd 2.3), 재발급할 때 교체, 5번 실패 잠금
- **참고:** features A2, ui-spec ①, api-spec AUTH-4~6, architecture 2.2 로그인 흐름
- **코드:** `auth/`
- **선행:** T1-2
- **완료 확인:** 테스트 — 4번째 실패에 `remainingAttempts: 1`, 5번째 뒤 `LOGIN_LOCKED`. 한 번 쓴 Refresh로 다시 요청하면 401. 로그아웃 뒤 Refresh가 무효다.

#### T1-4 비밀번호 재설정 (A3)
- **범위:** AUTH-9·10. 가입하지 않은 이메일에도 같은 응답, 1시간 만료, 성공하면 잠금 해제와 Refresh 전부 삭제
- **참고:** features A3, ui-spec ④, api-spec AUTH-9·10
- **코드:** `auth/`
- **선행:** T1-3
- **완료 확인:** 테스트 — 없는 이메일도 202. 재설정 뒤 잠긴 계정이 로그인된다. 다른 기기의 Refresh가 무효가 된다.

#### T1-5 계정 화면과 로그인 흐름
- **범위:** ①②③④ 화면, ⑥ 정적 화면(H1), `(app)` 레이아웃의 로그인 확인(AUTH-8 → 401이면 refresh → `/login?next=`, 인증 전이면 `/verify-email`), 로그아웃(W8)
- **참고:** ui-spec ①~④·⑥, architecture 5.1·5.4, prototype ①②④⑥
- **코드:** `app/(public)/*`, `app/(app)/layout.tsx`, `lib/api/auth`
- **선행:** T0-4, T1-2~T1-4
- **완료 확인:** 확인 A(6장)를 통과한다.

### P2 팀 (B1, B2, B4, B6)

#### T2-1 팀 만들기와 팀 조회 (B1)
- **범위:** `Team`, `TeamMember`(erd 2.4·2.5), TEAM-1·2·3(프로젝트 목록은 빈 배열), `TeamPermission`, 현재 팀원이 아니면 `NOT_FOUND`(X1), 초대 코드 생성
- **참고:** features B1·5.1, api-spec TEAM-1~3, erd 2.4·2.5, architecture 3.2
- **코드:** `team/`
- **선행:** 확인 A
- **완료 확인:** 테스트 — 팀을 만들면 만든 사람이 팀장이자 팀원이 된다. 다른 사람이 TEAM-3을 부르면 404. 응답 어디에도 다른 사람의 이메일이 없다.

#### T2-2 초대 링크와 참여 신청 (B1, B2)
- **범위:** `JoinRequest`(erd 2.6, `pending_key`), JOIN-1~5, TEAM-4. 승인하면 team_members 행을 만들거나 되살린다(P32)
- **참고:** features B2·P1·P4·P28·P30·P32, ui-spec ⑤, api-spec JOIN-1~5·TEAM-4
- **코드:** `team/`
- **선행:** T2-1, Q4(되살릴 때 참여자 처리), Q3
- **완료 확인:** 테스트 — 대기 중 신청이 있으면 `ALREADY_REQUESTED`. 같은 신청을 두 번 승인하면 두 번째는 `ALREADY_PROCESSED`. 새로 만든 링크의 예전 코드는 `INVALID_LINK`, 그 전에 들어온 신청은 남는다. 팀장이 아니면 승인할 수 없다. 거절된 사람과 떠난 사람은 다시 신청할 수 있다.

#### T2-3 팀장 넘기기와 팀 삭제 (B4, B6)
- **범위:** TEAM-7, TEAM-10. 이 시점의 팀 삭제는 팀·팀원·신청만 지운다. 프로젝트와 업무 삭제 순서(erd 4.1)는 T3-3에서 이어 붙인다
- **참고:** features B4·B6·P19·P25·P29, api-spec TEAM-7·10, erd 4.1
- **코드:** `team/`
- **선행:** T2-2, Q3
- **완료 확인:** 테스트 — 넘긴 뒤 예전 팀장은 승인 API가 거부된다. 다른 팀원이 있으면 `TEAM_HAS_MEMBERS`. 팀장 혼자면 삭제된다.

#### T2-4 팀 화면
- **범위:** W1, ⑤(모든 상태), ⑧ 프로젝트 탭(빈 상태)과 팀원 탭(초대 링크 복사·새로 만들기, 참여 신청 승인·거절, 팀장 넘기기, 팀 삭제). 버튼은 응답의 `actions`로 표시
- **참고:** ui-spec W1·⑤·⑧, prototype ⑧, api-spec TEAM-3 예시
- **코드:** `app/(app)/teams/[teamId]`, `app/(public)/join/[code]`, `components/sheets`
- **선행:** T2-1~T2-3, T0-1(F6)
- **완료 확인:** 확인 B(6장)를 통과한다.

### P3 프로젝트와 업무 (C1, C2, D1~D4)

#### T3-1 프로젝트 생성과 승인 (C1)
- **범위:** `Project`, `ProjectParticipant`(erd 2.7·2.8), PROJ-1~8, `ProjectPermission`. 팀장이 만들면 바로 ACTIVE. 정보 수정은 PENDING·REJECTED·ACTIVE에서만. TEAM-3의 프로젝트 목록 채우기
- **참고:** features C1·5.2·P2·P4, ui-spec W2·W3·⑩ 상태 안내 띠, api-spec PROJ-1~8·TEAM-3, erd 2.7·2.8
- **코드:** `project/`, `team/`(TEAM-3 조회)
- **선행:** 확인 B, T0-1(F4)
- **완료 확인:** 테스트 — 승인 대기 프로젝트는 만든 사람과 팀장 외에는 404. 거절에는 이유가 필수다. 요청을 취소하면 행이 삭제된다. 다른 팀원은 정보 수정이 `NO_PERMISSION`이다.

#### T3-2 참여자 추가와 제외 (C2)
- **범위:** PROJ-9~11. 제외할 때의 업무 정리는 T3-4를 호출한다(T3-4 전에는 업무가 없는 경우만 확인)
- **참고:** features C2·P12·P32, ui-spec W3, api-spec PROJ-9~11
- **코드:** `project/`
- **선행:** T3-1, T0-1(F5)
- **완료 확인:** 테스트 — 팀원이 아닌 사람은 추가할 수 없다. 만든 사람은 제외할 수 없다. 제외했던 사람을 다시 추가하면 같은 행이 되살아난다.

#### T3-3 업무 등록, 수정, 삭제, 지정 (D1~D3)
- **범위:** `Task`(erd 2.10, CHECK 포함), TASK-1~5, `TaskPermission`, 요청 `version`과 읽은 값의 비교(`STALE`), 프로젝트가 ACTIVE가 아니면 막기. erd 4.1 팀 삭제 순서 완성
- **참고:** features D1~D3·5.3·P7~P9·P11, ui-spec ⑩ 업무 추가·⑪·W4, api-spec TASK-1~5, erd 2.10
- **코드:** `task/`, `team/`(삭제 순서)
- **선행:** T3-1, T3-2, T0-1(F3, F4), Q3
- **완료 확인**
  - 테스트 — 담당자를 바꾸면 TODO로 돌아가고 검토자가 비워진다.
  - 검토 중 업무의 제목 수정과 삭제는 `TASK_LOCKED`, 완료 업무는 모든 변경이 막힌다.
  - 크기가 빠진 지정은 `VALIDATION`. 오래된 `version`이면 `STALE`.
  - 제외된 참여자는 자신이 등록한 업무도 고칠 수 없다.
  - CHECK를 어기는 값을 직접 저장하려 하면 DB가 거부한다.

#### T3-4 사람이 빠질 때 업무 정리 (P33 공통 로직)
- **범위:** erd 2.10 "사람이 빠질 때"를 한 곳의 Service 메서드로 만든다. 담당 업무는 담당자·마감일·크기·검토자를 비우고 TODO로, 검토 업무는 IN_PROGRESS로 바꾼다. 완료 업무는 그대로 둔다. PROJ-10 미리보기 숫자도 같은 로직으로 계산한다
- **참고:** erd 2.10, features P12·P33, api-spec PROJ-10·11
- **코드:** `task/`
- **선행:** T3-3
- **완료 확인:** 테스트 — PROJ-11 뒤 각 업무의 상태와 컬럼이 기대대로 바뀐다. PROJ-10의 숫자와 실제 변경 수가 같다. 완료 업무와 기여도용 값은 그대로다.

#### T3-5 프로젝트와 업무 화면
- **범위:** W2, ⑩(상태 안내 띠, 업무 추가, 상태 묶음 목록, 담당자별 필터), W3, W4, ⑪(정보와 수정·삭제·지정). 업무 줄(TaskRow), 남은 날짜 칩, 상태 칩
- **만들지 않을 것:** ⑩의 현황 영역과 ⑪의 진행 버튼(P4에서)
- **참고:** ui-spec W2·W3·W4·⑩·⑪, design-guide 4장, prototype ⑩·W2·W4·⑪
- **코드:** `app/(app)/projects/...`, `components/task`, `components/people`, `components/sheets`
- **선행:** T3-1~T3-4, Q8
- **완료 확인:** 확인 C(6장)를 통과한다.

### P4 진행·검토·현황 (E1, E2, F1, F2)

#### T4-1 진행과 검토 (E1, E2)
- **범위:** TASK-6~11. PRD 7.5의 전이만 허용, 직접 완료 조건(다른 현재 참여자가 없음), 되돌리기 권한과 P24 처리, feedback 저장
- **참고:** prd 7.5, features E1·E2·5.3·P6·P10·P24, ui-spec ⑪·W5·W6, api-spec TASK-6~11·TaskDetail, erd 2.10 전이 표
- **코드:** `task/`
- **선행:** 확인 C
- **완료 확인:** 테스트 — erd 2.10 전이 표의 모든 행을 성공과 실패로 확인한다. 담당자나 검토자가 아니면 만든 사람과 팀장도 상태를 바꿀 수 없다. 참여자가 둘 이상이면 직접 완료가 막힌다.

#### T4-2 계산값과 프로젝트 현황 (F1)
- **범위:** Due(남은 날짜, NONE·NORMAL·SOON·OVERDUE), flags, actionNeeded(중복 없이 지연 → 임박 → 검토 대기 → 미정), statusSummary, 업무 정렬(ui-spec 2장), TEAM-3의 `actionNeededCount`, `actions` 생성
- **참고:** features F1, ui-spec 2장·⑩ 현황, design-guide 4.2, api-spec 2.5·PROJ-2, erd 5장
- **코드:** `project/`, `task/`(계산 전용 클래스)
- **선행:** T4-1, Q7, Q8
- **완료 확인:** 테스트 — 고정한 `Clock`으로 D-3, 당일, 지난 날을 확인한다. prototype ⑩의 가상 데이터(erd 6장)를 넣으면 지연 1, 임박 2, 검토 대기 1, 미정 2, 조치 필요 5가 나온다.

#### T4-3 홈 (F2)
- **범위:** HOME-1. 승인 요청(참여 신청, 프로젝트 생성), 담당자 지정, 검토 요청, 내 업무(여러 팀, 마감일순, 구분선). 종료 승인 요청은 T6-1에서 추가
- **참고:** features F2·P21, ui-spec ⑦, api-spec HOME-1, prototype ⑦
- **코드:** `home/`
- **선행:** T4-2
- **완료 확인:** 테스트 — 두 팀에 속한 사람의 업무가 한 목록에 마감일순으로 나온다. 내가 팀장이 아닌 팀의 승인 요청은 나오지 않는다.

#### T4-4 진행·현황·홈 화면
- **범위:** ⑪ 아래 고정 영역의 진행 버튼과 W5·W6·W8, ⑩ 상태 요약 띠와 조치가 필요한 업무, ⑦ 홈, 컴퓨터 3영역 배치(TEAM-1 왼쪽 영역, ⑪ 오른쪽 패널), `STALE`을 받으면 안내 후 다시 불러오기
- **참고:** ui-spec ⑦·⑩·⑪·W5·W6·W8, design-guide 2장, prototype ⑦·⑩·⑪·컴퓨터 화면
- **코드:** `app/(app)/page.tsx`, `app/(app)/projects/...`, `components/task`
- **선행:** T4-1~T4-3
- **완료 확인:** 확인 D(6장)를 통과한다. PRD 9장에 따라 이 시점에 실제 팀과 사용해 본다.

### P5 팀 운영 마무리 (B3, B5)

#### T5-1 팀원 내보내기 (B3)
- **범위:** TEAM-5·6. 종료 대기 프로젝트에 남은 일이 있으면 막기(P23), ACTIVE·CLOSING 프로젝트의 승계(F2 반영), PENDING·REJECTED 삭제(P34), T3-4 업무 정리, 참여자·팀원 기록을 한 트랜잭션에서
- **참고:** features B3·P18·P23·P33·P34, ui-spec ⑨, api-spec TEAM-5·6, erd 2.5
- **코드:** `team/`, `project/`, `task/`
- **선행:** 확인 D, T0-1(F2), Q3
- **완료 확인:** 테스트 — 승계자를 빠뜨리면 `SUCCESSOR_REQUIRED`. 승계자가 참여자가 아니면 자동으로 추가된다. 종료한 프로젝트의 만든 사람은 바뀌지 않는다. 중간에 실패하면 아무것도 바뀌지 않는다(롤백).

#### T5-2 팀 나가기 (B5)
- **범위:** TEAM-8·9. 맡은 일 확인(완료 전 담당 업무, 처리하지 않은 검토, ACTIVE·CLOSING 프로젝트의 만든 사람), 팀장은 불가, PENDING·REJECTED 삭제(P34)
- **참고:** features B5·P22·P34, ui-spec ⑧ [팀 나가기], api-spec TEAM-8·9, erd 2.5
- **코드:** `team/`
- **선행:** 확인 D, Q4, Q3
- **완료 확인:** 테스트 — 맡은 일이 하나라도 있으면 `HAS_DUTIES`. 팀장은 `LEADER_CANNOT_LEAVE`. 나간 뒤 팀의 모든 API가 404. 다시 승인되면 Q4의 결정대로 참여 자격이 처리된다.

#### T5-3 내보내기와 나가기 화면
- **범위:** ⑨ 단계 화면(해당 없는 단계 건너뛰기), ⑧의 나가기 흐름(남은 일 목록, 삭제될 프로젝트 안내)
- **참고:** ui-spec ⑨·⑧·2장(P34 안내)
- **코드:** `app/(app)/teams/[teamId]/remove/[userId]`, `app/(app)/teams/[teamId]`
- **선행:** T5-1, T5-2
- **완료 확인:** 확인 E(6장)의 내보내기·나가기 항목을 통과한다.

### P6 종료와 기여도 (G1, G2)

#### T6-1 종료 요청 (G1)
- **범위:** `CloseRequest`(erd 2.9), CLOSE-1~4. 팀장이면 바로 종료(P31), "완료"는 끝나지 않은 업무가 있으면 막기, 사유 필수(P15), CLOSING 동안 업무·참여자·정보 변경 잠금(P5), HOME-1에 종료 승인 요청 추가
- **참고:** features G1·P3~P5·P15~P17·P31, ui-spec W7·⑩ 상태 안내 띠, api-spec CLOSE-1~4·HOME-1, erd 2.9
- **코드:** `project/`, `home/`
- **선행:** 확인 D, Q5, Q3
- **완료 확인:** 테스트 — 종료 대기 중에는 업무 API가 `PROJECT_NOT_ACTIVE`. 거절하면 ACTIVE로 돌아가고 이유가 남는다. 종료한 프로젝트는 어떤 변경도 막힌다. 요청 시점에 팀장이면 바로 CLOSED가 된다.

#### T6-2 기여도와 종료 결과 (G2)
- **범위:** PROJ-2의 `result`. 기여도(작음 1·보통 3·큼 5, 정수 반올림), 폐기 기록, 끝내지 못한 업무의 "미완료"·"중단" 표시, 나간 팀원·제외된 참여자 표시, 참여자에게만 공개
- **참고:** features G2·P13·P14·P16·5.2, ui-spec ⑩ 종료한 프로젝트, api-spec PROJ-2 result, erd 5장·6장
- **코드:** `project/`
- **선행:** T6-1, Q6
- **완료 확인:** 테스트 — erd 6장의 "아이디어 스케치" 데이터로 지민 60%·6점, 서연 30%·3점, 하린 10%·1점(나간 팀원)이 나온다. 참여하지 않은 팀장에게는 `contribution`이 null이다.

#### T6-3 종료 화면
- **범위:** W7(종료 방식과 사유), 팀장의 바로 종료 W8, ⑩ 종료 대기 상태와 종료한 프로젝트 화면(기여도, 끝내지 못한 업무)
- **참고:** ui-spec W7·⑩, prototype ⑩ 종료한 프로젝트
- **코드:** `app/(app)/projects/...`, `components/sheets`
- **선행:** T6-1, T6-2
- **완료 확인:** 확인 E(6장)의 종료 항목을 통과한다.

### P7 운영자와 공개 준비

#### T7-1 운영자 API (5.4)
- **범위:** ADMIN-1~5. ADMIN이 아니면 404. 탈퇴는 erd 4.2 순서. 팀 삭제는 erd 4.1을 재사용한다
- **참고:** features 5.4·P20·P25~P27, api-spec 10장, erd 4.1·4.2, architecture 4.6
- **코드:** `admin/`, `user/`
- **선행:** 확인 E
- **완료 확인:** 테스트 — 일반 계정은 404. 탈퇴하면 이름이 "탈퇴한 사용자"로 보이고 남은 팀원의 기여도가 그대로다. 팀장 역할이 남아 있으면 `ROLE_REMAINING`. 응답에 프로젝트·업무 내용이 없다(P27).

#### T7-2 공개 준비와 전체 점검
- **범위:** 2.3의 결정(배포 도메인, 메일 서비스, 스키마 관리 도구), ⑥의 운영자 이메일과 개인정보 문구, 마이그레이션 SQL에 CHECK·생성 컬럼·DEFAULT(erd 7장), 전체 점검
- **만들지 않을 것:** PRD 6.2(여유가 있으면 포함), 6.3(보류) 기능. 6.2는 이 작업이 끝난 뒤 사용자가 정한다
- **참고:** prd 10장, architecture 7.2, erd 7장, features 7장
- **코드:** 설정, `db/`(정한 경우)
- **선행:** T7-1, 2.3의 결정
- **완료 확인:** 6장의 접근 제한 표 전체, 휴대폰 화면, 접근성(design-guide 접근성 장) 점검을 통과한다. 실제 메일로 가입부터 종료까지 한 번 진행한다.

## 6. 중간 확인 지점

각 확인은 로컬에서 backend와 frontend를 띄우고 브라우저로 진행한다. 계정은 prototype의 인물(지민, 민수, 서연, 도윤, 하린)로 만든다.

| 확인 | 시나리오 | 통과 기준 |
|---|---|---|
| A 계정 | 가입 → 로그에 찍힌 링크로 인증 → 로그아웃 → 로그인 → 5번 틀려 잠김 → 재설정 → 로그인 | 각 화면의 안내 문구가 ui-spec과 같다. 인증 전에는 ③으로만 간다 |
| B 팀 | 지민이 팀을 만듦 → 도윤이 링크로 신청 → 지민이 승인 → 팀장 넘기기 → 링크 새로 만들기 → 예전 링크가 막힘 | 팀원이 아닌 계정으로 팀 주소를 열면 X1. 버튼이 역할에 맞게 보이거나 숨겨진다 |
| C 프로젝트·업무 | 서연이 프로젝트 생성 → 지민 승인 → 참여자 추가 → 업무 등록 → W4로 지정 → 필터 → 참여자 제외 | 승인 대기 프로젝트가 다른 팀원에게 보이지 않는다. 제외하면 업무가 미정으로 바뀐다 |
| D 진행·현황·홈 | 시작 → 검토 요청 → 수정 요청 → 다시 요청 → 완료 → 되돌리기. 마감일을 바꿔 임박·지연 만들기 | ⑦·⑩이 prototype과 같은 구성. 두 브라우저에서 동시에 바꾸면 `STALE` 안내. 휴대폰 폭과 컴퓨터 3영역이 모두 동작 |
| E 운영·종료 | 만든 사람 내보내기(승계, 승인 전 프로젝트 삭제) → 맡은 일이 있는 사람의 나가기 거부 → 세 종료 방식 각각 → 기여도 확인 | ⑩ 종료 화면이 prototype과 같다. 종료 대기 중에는 업무를 바꿀 수 없다 |

**접근 제한 표 (각 확인에서 해당 행 점검):** features 5장의 권한 표 각 칸을 API로 호출해 본다.
- ○인 칸: 성공해야 한다.
- –인 칸: `FORBIDDEN_ACTION` 또는 `NOT_FOUND`여야 한다.

T7-2에서 이 점검을 자동 테스트로 모은다.

## 7. AI에게 작업을 맡길 때

한 번에 작업 하나(예: T3-3)만 맡긴다. 아래 틀을 쓴다.

```text
docs/development-plan.md의 T3-3을 구현해 줘.
- 먼저 CLAUDE.md와 T3-3의 "참고" 문서를 읽어 줘.
- "범위" 밖의 기능은 만들지 말고, "만들지 않을 것"은 손대지 마.
- 문서와 다르게 만들어야 하거나 문서끼리 충돌하면 구현을 멈추고 질문해 줘.
- 끝나면 "완료 확인"의 각 항목을 어떻게 확인했는지(테스트 이름, 실행 결과) 알려 줘.
```

- 결정(2장 Q)이 남은 작업은 맡기기 전에 먼저 정한다. AI가 임의로 정하지 않게 한다.
- 작업이 끝나면 커밋한다. 커밋 메시지에 작업 번호를 넣는다(예: `T3-3 업무 등록·수정·지정`).
- API를 문서와 다르게 바꿔야 했다면 같은 커밋에서 `docs/api-spec.md`도 고친다.
- 테이블을 바꿨다면 `docs/erd.md`, 구조를 바꿨다면 `docs/architecture.md`도 같은 커밋에서 고친다.
