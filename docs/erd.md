# 팀플랜 첫 버전 데이터베이스 설계

- 작성일: 2026-12-23
- 상태: 합의 완료 (2026-12-23)
- 기준 문서: `docs/prd.md`, `docs/features.md`(기능, 5장 권한, 6장 정책 P1~P34), `docs/ui-spec.md`, `docs/architecture.md`, `prototype/`
- DB: MySQL 8.0.16 이상(CHECK 제약 적용 버전), Spring Data JPA

이 문서는 MySQL에 저장할 테이블과 제약, 데이터를 등록·수정·삭제할 때 지킬 규칙을 정한다. 규칙 옆의 괄호는 근거가 되는 정책(P번호)과 기능 번호다.

## 1. 개요

### 1.1 결정 사항 (2026-12-23)

| 구분 | 항목 | 결정 | 이유 |
|---|---|---|---|
| 기획 | 재참여 | 나가거나 내보내진 사람은 초대 링크로 다시 신청하고 팀장이 승인한다. 제외된 참여자는 만든 사람이 다시 추가할 수 있다(P32) | 처음 참여할 때와 같은 흐름을 쓴다. 원하지 않는 신청은 거절하거나 링크를 새로 만든다(P28) |
| 기획 | 담당자가 빠진 업무 | 담당자와 함께 마감일·크기도 비운다(P33) | "셋 다 있거나 셋 다 없다"는 하나의 규칙이 된다. 미정 업무가 임박·지연으로 잡히지 않는다 |
| 기획 | 프로젝트 생성 요청 취소 | 프로젝트를 삭제한다 | 승인 전이라 업무가 없고, 취소된 프로젝트를 보여 줄 화면도 없다 |
| 기획 | 글자 수 상한 | 사용자 이름 20, 팀 이름 30, 프로젝트 이름 50, 업무 제목 100, 설명 2,000, 이유·사유 500 | 휴대폰 화면에 맞는 길이다. DB 컬럼과 서버 검사(`@Size`)에 같은 값을 쓴다 |
| 설계 | PK | `BIGINT AUTO_INCREMENT` | 단순하고 JPA 기본 방식이다. 다른 팀의 번호를 넣어도 소속 확인으로 X1을 보여 준다 |
| 설계 | 참여 신청 기록 | 신청마다 새 행. 대기 중인 신청은 팀·사람당 하나 | "이미 처리된 요청" 판단이 분명하고 재신청이 자연스럽다 |
| 설계 | 팀원·참여자 기록 | 사람당 한 행. 떠나면 표시하고 돌아오면 지운다 | "현재 팀원" 조회와 "나간 팀원" 표시가 단순하다 |
| 설계 | 팀 삭제 | 서비스가 순서대로 지우고, FK는 모두 `RESTRICT` | 삭제 규칙이 코드에 드러나고, 실수로 상위 행만 지우는 것을 DB가 막는다 |
| 설계 | 수정 요청·되돌리기 이유 | `tasks`에 최근 이유만 저장 | 화면 ⑪은 최근 이유만 보여 준다. 활동 기록은 보류 기능이다 |
| 설계 | 종료 요청 | `close_requests` 별도 테이블 | 요청마다 행이 있어 참여 신청과 같은 방식으로 처리 여부를 판단한다 |
| 설계 | 상태값 | `VARCHAR` + Java enum(`@Enumerated(EnumType.STRING)`) | 값을 추가해도 테이블을 바꿀 필요가 없다 |

### 1.2 공통 규칙

| 항목 | 규칙 |
|---|---|
| 문자셋 | `utf8mb4`, 정렬 `utf8mb4_0900_ai_ci` |
| PK | 모든 테이블 `id BIGINT NOT NULL AUTO_INCREMENT` |
| 시각 | `DATETIME(6)`, UTC로 저장(`hibernate.jdbc.time_zone=UTC`). 화면에는 한국 시간으로 바꿔 보여 준다 |
| 날짜 | 마감일은 `DATE`. 한국 날짜로 해석한다 |
| 생성·수정 시각 | 모든 테이블에 `created_at`. 내용을 고칠 수 있는 테이블(users, teams, team_members, projects, project_participants, tasks)에 `updated_at`. 한 번 처리되면 끝나는 요청·토큰 테이블은 `updated_at` 대신 decided_at·used_at에 처리 시각을 남긴다. JPA Auditing으로 채운다 |
| 동시 수정 | `teams`, `projects`, `join_requests`, `close_requests`, `tasks`에 `version BIGINT NOT NULL DEFAULT 0`(`@Version`) |
| FK | 모두 `ON DELETE RESTRICT ON UPDATE RESTRICT` |
| 삭제 | `users` 행은 지우지 않는다(P26). 업무 삭제(P11), 팀 삭제(B6), 프로젝트 생성 취소·거절 후 삭제는 실제로 지운다 |
| 길이 | 1.1의 글자 수 상한을 `VARCHAR` 길이로 쓴다 |

### 1.3 ERD

PK, FK와 주요 컬럼을 표시했다. 2장의 표에 있는 `created_at`·`updated_at`·`version`, 설명 컬럼(`description`), tasks의 `feedback_at`, close_requests의 `decided_at`은 그림에서 생략했다. 전체 컬럼은 2장을 따른다.

```mermaid
erDiagram
    users ||--o{ email_tokens : "user_id"
    users ||--o{ refresh_tokens : "user_id"
    users ||--o{ team_members : "user_id"
    teams ||--o{ team_members : "team_id"
    users ||--o{ teams : "leader_id"
    teams ||--o{ join_requests : "team_id"
    users ||--o{ join_requests : "user_id"
    users |o--o{ join_requests : "decided_by"
    teams ||--o{ projects : "team_id"
    users ||--o{ projects : "creator_id"
    projects ||--o{ project_participants : "project_id"
    users ||--o{ project_participants : "user_id"
    projects ||--o{ close_requests : "project_id"
    users ||--o{ close_requests : "requested_by"
    users |o--o{ close_requests : "decided_by"
    projects ||--o{ tasks : "project_id"
    users ||--o{ tasks : "created_by"
    users |o--o{ tasks : "assignee_id"
    users |o--o{ tasks : "reviewer_id"
    users |o--o{ tasks : "completed_by"
    users |o--o{ tasks : "feedback_by"

    users {
        BIGINT id PK
        VARCHAR email UK "NULL: 탈퇴"
        VARCHAR password_hash
        VARCHAR name "20자"
        VARCHAR role "USER, ADMIN"
        DATETIME email_verified_at
        INT failed_login_count
        DATETIME locked_at
        DATETIME withdrawn_at
    }
    email_tokens {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR type "VERIFY, RESET"
        CHAR token_hash UK
        DATETIME expires_at
        DATETIME used_at
    }
    refresh_tokens {
        BIGINT id PK
        BIGINT user_id FK
        CHAR token_hash UK
        DATETIME expires_at
    }
    teams {
        BIGINT id PK
        VARCHAR name "30자"
        BIGINT leader_id FK
        VARCHAR invite_code UK
    }
    team_members {
        BIGINT id PK
        BIGINT team_id FK "UK(team_id, user_id)"
        BIGINT user_id FK
        DATETIME joined_at
        DATETIME left_at "NULL: 현재 팀원"
        VARCHAR left_reason "LEFT, REMOVED, WITHDRAWN"
    }
    join_requests {
        BIGINT id PK
        BIGINT team_id FK "UK(team_id, user_id, pending_key)"
        BIGINT user_id FK
        VARCHAR status "PENDING, APPROVED, REJECTED, CANCELED"
        TINYINT pending_key "생성 컬럼"
        BIGINT decided_by FK
        DATETIME decided_at
    }
    projects {
        BIGINT id PK
        BIGINT team_id FK
        BIGINT creator_id FK
        VARCHAR name "50자"
        DATE due_date
        VARCHAR status "PENDING, REJECTED, ACTIVE, CLOSING, CLOSED"
        VARCHAR reject_reason
        VARCHAR close_type "COMPLETE, INCOMPLETE, DISCARD"
        VARCHAR close_reason
        DATETIME closed_at
    }
    project_participants {
        BIGINT id PK
        BIGINT project_id FK "UK(project_id, user_id)"
        BIGINT user_id FK
        DATETIME added_at
        DATETIME removed_at "NULL: 현재 참여자"
    }
    close_requests {
        BIGINT id PK
        BIGINT project_id FK "UK(project_id, pending_key)"
        BIGINT requested_by FK
        VARCHAR type "COMPLETE, INCOMPLETE, DISCARD"
        VARCHAR reason
        VARCHAR status "PENDING, APPROVED, REJECTED, CANCELED"
        TINYINT pending_key "생성 컬럼"
        VARCHAR reject_reason
        BIGINT decided_by FK
    }
    tasks {
        BIGINT id PK
        BIGINT project_id FK
        VARCHAR title "100자"
        BIGINT created_by FK
        BIGINT assignee_id FK "NULL: 담당자 미정"
        DATE due_date
        VARCHAR size "SMALL, MEDIUM, LARGE"
        VARCHAR status "TODO, IN_PROGRESS, IN_REVIEW, DONE"
        BIGINT reviewer_id FK
        BIGINT completed_by FK
        DATETIME completed_at
        VARCHAR feedback_type "CHANGES, REOPEN"
        VARCHAR feedback_reason
        BIGINT feedback_by FK
    }
```

**읽는 방법**
- `||--o{`: 부모 하나에 자식이 0개 이상(일대다)이며, 자식의 FK는 필수다.
- `|o--o{`: 같은 일대다지만, 자식의 FK가 NULL일 수 있다. 예: 담당자 미정 업무, 아직 처리되지 않은 요청
- 선 위의 글자는 자식 쪽 FK 컬럼이다.
- Mermaid는 여러 컬럼으로 이루어진 UNIQUE를 표시할 수 없어 첫 컬럼의 설명에 적었다.

### 1.4 관계의 종류

| 관계 | 종류 | 구현 | 설명 |
|---|---|---|---|
| users – teams (소속) | 다대다 | team_members | 한 사람이 여러 팀에, 한 팀에 여러 사람이 속한다 |
| users – projects (참여) | 다대다 | project_participants | 한 사람이 여러 프로젝트에, 한 프로젝트에 여러 참여자가 있다 |
| users – teams (신청) | 다대다 | join_requests | 한 사람이 여러 팀에 신청하고, 같은 팀에 여러 번 신청할 수 있다(거절 후 재신청, 재참여) |
| users – teams (팀장) | 일대다 | teams.leader_id | 팀마다 팀장은 한 명, 한 사람은 여러 팀의 팀장일 수 있다 |
| users – projects (만든 사람) | 일대다 | projects.creator_id | 프로젝트마다 만든 사람은 한 명이다 |
| teams – projects | 일대다 | projects.team_id | 한 팀에 여러 프로젝트가 있다 |
| projects – tasks | 일대다 | tasks.project_id | |
| projects – close_requests | 일대다 | close_requests.project_id | 거절·취소 후 다시 요청할 수 있어 여러 행이 생긴다. 대기 중인 요청은 하나다 |
| users – tasks | 일대다 5개 | created_by, assignee_id, reviewer_id, completed_by, feedback_by | 한 업무에 역할별로 사람이 한 명씩 연결된다 |
| users – email_tokens, refresh_tokens | 일대다 | user_id | 재발급과 여러 기기 로그인으로 여러 행이 생긴다 |

**일대일 관계는 없다.**
- 프로젝트와 확정된 종료 결과는 1:1처럼 보이지만, close_type·close_reason·closed_at을 projects에 컬럼으로 둔다. 따로 테이블로 나누지 않는다.
- 여러 번 생기는 종료 요청만 close_requests로 분리했다.

**중간 테이블이 필요한 이유**

관계형 DB에서는 한 컬럼에 값을 하나만 담을 수 있다. 그래서 다대다 관계를 양쪽 테이블의 FK만으로는 표현할 수 없다.
- users에 team_id를 두면 한 사람이 한 팀에만 속할 수 있다.
- teams에 user_id를 두면 한 팀에 한 사람만 둘 수 있다.

그래서 (팀, 사람) 쌍마다 한 행을 두는 중간 테이블로 다대다를 일대다 두 개로 나눈다. 이 프로젝트의 중간 테이블은 연결만 하지 않고 관계 자체의 정보도 저장한다.

| 중간 테이블 | 관계의 정보 | 이 정보로 하는 일 |
|---|---|---|
| team_members | joined_at, left_at, left_reason | "현재 팀원" 판단, "나간 팀원" 표시, 재참여 때 행 되살리기(P32) |
| project_participants | added_at, removed_at | "현재 참여자" 판단, "제외된 참여자" 표시, 다시 추가(P32) |
| join_requests | status, decided_by, decided_at | 신청마다 처리 결과를 남기고 "이미 처리된 요청"을 판단한다. 같은 (팀, 사람) 쌍에 여러 행이 생길 수 있어, 쌍에 UNIQUE를 걸지 않고 대기 중인 신청에만 UNIQUE를 건다 |

**FK로 표현하지 못해 서비스가 지키는 관계 규칙**
- teams.leader_id는 그 팀의 현재 팀원이어야 한다(2.4).
- projects.creator_id는 그 프로젝트의 현재 참여자여야 한다(2.7, 2.8).
- tasks.assignee_id와 reviewer_id는 그 프로젝트의 현재 참여자여야 한다(2.10).

## 2. 테이블 명세

필수: `Y`는 `NOT NULL`, `N`은 `NULL` 허용.

### 2.1 users

**목적:** 가입한 사람의 계정, 로그인 실패·잠금 상태, 탈퇴 여부를 저장한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| email | VARCHAR(255) | N | - | 소문자로 저장. 탈퇴하면 NULL |
| password_hash | VARCHAR(100) | N | - | BCrypt 해시. 탈퇴하면 NULL |
| name | VARCHAR(20) | N | - | 팀원에게 보일 이름. 탈퇴하면 NULL("탈퇴한 사용자"로 표시) |
| role | VARCHAR(20) | Y | 'USER' | USER, ADMIN |
| email_verified_at | DATETIME(6) | N | - | 메일 인증 시각. NULL이면 인증 전 |
| failed_login_count | INT | Y | 0 | 연속 로그인 실패 횟수 |
| locked_at | DATETIME(6) | N | - | 5번 연속 실패로 잠긴 시각 |
| withdrawn_at | DATETIME(6) | N | - | 탈퇴 시각 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| updated_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |

**제약조건**
- PK(id)
- UNIQUE(email). MySQL은 NULL을 여러 개 허용하므로, 탈퇴한 계정이 여러 개 있어도 문제가 없고 같은 이메일로 다시 가입할 수 있다.
- CHECK(`withdrawn_at IS NOT NULL OR (email IS NOT NULL AND password_hash IS NOT NULL AND name IS NOT NULL)`): 탈퇴하지 않은 계정은 세 값이 모두 있어야 한다.

**규칙**
- **등록:** 이메일 중복, 형식, 비밀번호 조건(영문과 숫자를 섞어 8자 이상)을 확인한다. email_verified_at은 NULL로 만든다(A1).
- **로그인 실패**
  - 실패하면 failed_login_count에 1을 더한다.
  - 5가 되면 locked_at을 채운다. 잠긴 계정은 비밀번호가 맞아도 로그인할 수 없다(ui-spec ①).
- **실패 기록 초기화:** 로그인에 성공하거나 비밀번호 재설정을 마치면 failed_login_count를 0으로, locked_at을 NULL로 되돌린다(A3).
- **탈퇴:** 운영자 API로만 처리하며 순서는 4.2를 따른다. email, password_hash, name을 NULL로 바꾸고 withdrawn_at을 채운다. 행은 지우지 않는다(P26).
- **ADMIN 지정:** DB에서 직접 한다(architecture 4.6).

### 2.2 email_tokens

**목적:** 메일 인증 링크와 비밀번호 재설정 링크의 1회용 토큰을 저장한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| user_id | BIGINT | Y | - | FK → users.id |
| type | VARCHAR(20) | Y | - | VERIFY, RESET |
| token_hash | CHAR(64) | Y | - | 토큰의 SHA-256 해시. 원문은 메일에만 담는다 |
| expires_at | DATETIME(6) | Y | - | VERIFY는 발급 후 24시간, RESET은 1시간 |
| used_at | DATETIME(6) | N | - | 사용했거나 무효로 만든 시각 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |

**제약조건**
- PK(id)
- FK(user_id) → users
- UNIQUE(token_hash)
- INDEX(user_id, type)

**규칙**
- **발급:** 같은 사용자, 같은 종류의 쓰지 않은 토큰에 used_at을 채운 뒤 새 행을 만든다. 마지막으로 보낸 링크만 쓸 수 있다.
- **발급 간격:** 같은 사용자·같은 종류의 마지막 행(created_at)에서 60초가 지나야 새로 발급한다. 인증 메일은 `TOO_MANY_REQUESTS`를 돌려주고, 재설정 메일은 계정 존재를 숨기려고 발송만 건너뛴다(2026-12-23, api-spec AUTH-3·9).
- **사용:** used_at이 NULL이고 expires_at 전이어야 한다. 아니면 `INVALID_LINK`를 돌려준다(③, ④). 사용하면 used_at을 채운다.
- **삭제:** 탈퇴할 때 그 사용자의 행을 지운다.

### 2.3 refresh_tokens

**목적:** "마지막 사용 후 30일 로그인 유지"를 위한 Refresh 토큰을 저장한다(architecture 7.1).

> 보류(2026-12-29). 인증을 Bearer Access 토큰(30분)으로 바꾸고 Refresh를 미뤘다. 30일 유지를 다시 정할 때 이 테이블을 쓸지 함께 정한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| user_id | BIGINT | Y | - | FK → users.id |
| token_hash | CHAR(64) | Y | - | 토큰의 SHA-256 해시 |
| expires_at | DATETIME(6) | Y | - | 발급 후 30일 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |

**제약조건**
- PK(id)
- FK(user_id) → users
- UNIQUE(token_hash)
- INDEX(user_id)

**규칙**
- **재발급:** 쓸 때마다 기존 행을 지우고 새 행을 만든다. 새 토큰은 그때부터 30일 동안 유효하다.
- **로그아웃:** 그 행을 지운다.
- **비밀번호 재설정, 탈퇴:** 그 사용자의 행을 모두 지운다.
- **만료:** expires_at이 지난 행은 쓸 때 거부하고 지운다.

### 2.4 teams

**목적:** 팀과 현재 팀장, 초대 링크 코드를 저장한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| name | VARCHAR(30) | Y | - | 팀 이름 |
| leader_id | BIGINT | Y | - | FK → users.id. 현재 팀장 |
| invite_code | VARCHAR(32) | Y | - | 초대 링크 코드(추측하기 어려운 임의 문자열) |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| updated_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| version | BIGINT | Y | 0 | 낙관적 잠금 |

**제약조건**
- PK(id)
- FK(leader_id) → users
- UNIQUE(invite_code)

**규칙**
- **등록:** 이름은 1~30자. leader_id를 만든 사람으로 하고, 같은 트랜잭션에서 team_members 행을 만든다(B1).
- **팀장:** 팀장은 항상 한 명이다. leader_id는 그 팀의 현재 팀원(left_at이 NULL)이어야 한다.
  - 팀장 넘기기는 leader_id만 바꾼다(B4, P29).
  - 대기 중인 승인 요청은 팀장을 기준으로 조회하므로 저절로 새 팀장에게 넘어간다.
- **초대 링크 새로 만들기:** invite_code만 바꾼다.
  - 이전 코드는 바로 쓸 수 없다(P28).
  - 이미 들어온 신청은 그대로 둔다(P30).
- **삭제:** 현재 팀원이 팀장 혼자일 때만 할 수 있다(B6, P25). 다른 팀원이 있는 팀은 운영자 API로만 지운다. 순서는 4.1을 따른다.

### 2.5 team_members

**목적:** 사람과 팀의 소속 관계를 저장한다. 떠난 뒤에도 행을 남겨 "나간 팀원" 표시와 재참여에 쓴다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| team_id | BIGINT | Y | - | FK → teams.id |
| user_id | BIGINT | Y | - | FK → users.id |
| joined_at | DATETIME(6) | Y | - | 가장 최근에 팀원이 된 시각 |
| left_at | DATETIME(6) | N | - | 떠난 시각. NULL이면 현재 팀원 |
| left_reason | VARCHAR(20) | N | - | LEFT(나감), REMOVED(내보냄), WITHDRAWN(탈퇴) |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| updated_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |

**제약조건**
- PK(id)
- FK(team_id) → teams
- FK(user_id) → users
- UNIQUE(team_id, user_id)
- INDEX(user_id)
- CHECK(`(left_at IS NULL) = (left_reason IS NULL)`)

**규칙**
- **등록**
  - 팀을 만들 때(팀장)와 참여 신청을 승인할 때 만든다(B1, B2).
  - 이전에 떠난 사람이 다시 승인되면 새 행을 만들지 않는다. 기존 행의 left_at과 left_reason을 비우고 joined_at을 갱신한다(P32).
- **나가기(B5):** 맡은 일이 없을 때만 할 수 있고 팀장은 할 수 없다. 만든 PENDING·REJECTED 프로젝트를 삭제한 뒤(P34) left_at과 left_reason='LEFT'를 채운다.
  - 맡은 일: 완료 전 담당 업무, 처리하지 않은 검토, ACTIVE·CLOSING 프로젝트의 만든 사람 역할
- **내보내기(B3)**
  - 할 수 없는 경우: 종료 승인을 기다리는 프로젝트에 그 사람의 남은 일이 있으면 막는다(P23). 팀장 자신은 내보낼 수 없다.
  - 처리: 한 트랜잭션에서 다음을 모두 처리한 뒤 left_reason='REMOVED'를 채운다.
    - 만든 사람 역할 승계: projects.creator_id를 바꾸고, 이어받는 사람이 참여자가 아니면 참여자로 추가한다. 종료한 프로젝트는 제외한다(P18).
    - 만든 PENDING·REJECTED 프로젝트 삭제(P34): 2.7의 삭제 규칙을 따른다.
    - 업무 정리: 2.10의 "사람이 빠질 때"를 따른다.
    - 참여자 기록: 그 팀의 모든 프로젝트에서 removed_at을 채운다.
- **탈퇴:** 4.2의 순서로 left_reason='WITHDRAWN'을 채운다.
- **"현재 팀원" 판단:** left_at이 NULL인 행만 현재 팀원으로 본다. 모든 팀 기능의 접근 확인에 쓴다(PRD 7.8).

### 2.6 join_requests

**목적:** 초대 링크로 들어온 참여 신청과 처리 결과를 저장한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| team_id | BIGINT | Y | - | FK → teams.id |
| user_id | BIGINT | Y | - | FK → users.id. 신청한 사람 |
| status | VARCHAR(20) | Y | 'PENDING' | PENDING, APPROVED, REJECTED, CANCELED |
| pending_key | TINYINT | N | 생성 컬럼 | `CASE WHEN status = 'PENDING' THEN 1 ELSE NULL END` (STORED) |
| decided_by | BIGINT | N | - | FK → users.id. 승인·거절한 팀장 |
| decided_at | DATETIME(6) | N | - | 처리하거나 취소한 시각 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| version | BIGINT | Y | 0 | 낙관적 잠금 |

**제약조건**
- PK(id)
- FK(team_id) → teams
- FK(user_id) → users
- FK(decided_by) → users
- UNIQUE(team_id, user_id, pending_key): 대기 중인 신청은 팀·사람당 하나다. 처리된 행은 pending_key가 NULL이라 몇 개든 남을 수 있다.
- INDEX(team_id, status)

**규칙**
- **등록:** 초대 코드가 현재 teams.invite_code와 같아야 한다.
  - 현재 팀원이면 막는다("이미 팀원").
  - 대기 중인 신청이 있으면 막는다("이미 신청함").
  - 거절된 사람(P1)과 떠난 사람(P32)은 새 행으로 다시 신청한다.
- **승인·거절:** 현재 팀장만 할 수 있고, status가 PENDING인 행만 바꿀 수 있다. 아니면 `ALREADY_PROCESSED`를 돌려준다.
  - 승인하면 같은 트랜잭션에서 team_members 행을 만들거나 되살린다.
  - 거절 이유는 받지 않는다(P1).
- **취소:** 신청한 본인만 PENDING 상태에서 CANCELED로 바꿀 수 있다(P4).
- **삭제:** 팀을 삭제할 때만 지운다.

### 2.7 projects

**목적:** 팀 안의 프로젝트와 생성 승인 상태, 종료 결과를 저장한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| team_id | BIGINT | Y | - | FK → teams.id |
| creator_id | BIGINT | Y | - | FK → users.id. 만든 사람(역할을 이어받으면 바뀜) |
| name | VARCHAR(50) | Y | - | 프로젝트 이름 |
| description | VARCHAR(2000) | N | - | 설명 |
| due_date | DATE | N | - | 프로젝트 마감일(선택) |
| status | VARCHAR(20) | Y | - | PENDING, REJECTED, ACTIVE, CLOSING, CLOSED |
| reject_reason | VARCHAR(500) | N | - | 생성 거절 이유 |
| close_type | VARCHAR(20) | N | - | COMPLETE, INCOMPLETE, DISCARD |
| close_reason | VARCHAR(500) | N | - | 종료 사유 |
| closed_at | DATETIME(6) | N | - | 종료 시각 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| updated_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| version | BIGINT | Y | 0 | 낙관적 잠금 |

**제약조건**
- PK(id)
- FK(team_id) → teams
- FK(creator_id) → users
- INDEX(team_id, status)
- CHECK(`(status = 'CLOSED') = (close_type IS NOT NULL AND closed_at IS NOT NULL)`)
- CHECK(`status <> 'REJECTED' OR reject_reason IS NOT NULL`)

**상태 전이**

| 현재 | 행동 | 다음 | 근거 |
|---|---|---|---|
| (없음) | 팀장이 만듦 | ACTIVE | C1 |
| (없음) | 팀원이 만듦 | PENDING | C1 |
| PENDING | 팀장 승인 | ACTIVE | C1 |
| PENDING | 팀장 거절(이유 필수) | REJECTED | P2 |
| PENDING | 만든 사람이 취소 | 행 삭제 | P4 |
| REJECTED | 고쳐서 다시 요청 | PENDING(reject_reason 비움) | P2 |
| REJECTED | 만든 사람이 삭제 | 행 삭제 | P2 |
| ACTIVE | 종료 요청(만든 사람이 팀장 아님) | CLOSING | G1 |
| ACTIVE | 종료(만든 사람이 팀장) | CLOSED | P31 |
| CLOSING | 팀장 승인 | CLOSED | G1 |
| CLOSING | 팀장 거절, 만든 사람 취소 | ACTIVE | P3, P4 |
| CLOSED | - | 변경 불가 | P16, P17 |

**규칙**
- **등록:** 이름은 1~50자. 마감일은 오늘(한국 날짜) 이후만 받는다. 같은 트랜잭션에서 만든 사람의 project_participants 행을 만든다(C2).
- **수정:** 이름·설명·마감일은 만든 사람만 고칠 수 있다. PENDING, REJECTED, ACTIVE에서만 고칠 수 있고 CLOSING과 CLOSED에서는 막는다(2026-12-23).
  - 마감일을 바꿀 때는 오늘 이후만 받는다.
  - 이미 지난 마감일은 다른 항목을 바꿀 때 그대로 둔다(ui-spec 2장).
- **만든 사람 승계:** 내보내기(B3)와 탈퇴 때 creator_id를 바꾼다. CLOSED 프로젝트는 바꾸지 않는다(P18).
- **종료:** CLOSED가 되면 승인된 close_requests 행의 type과 reason을 close_type과 close_reason에 복사하고 closed_at을 채운다.
- **삭제:** PENDING이나 REJECTED 상태에서만 지운다. 생성 요청 취소, 거절된 프로젝트 삭제, 만든 사람이 팀을 떠날 때(P34)가 해당한다. 업무가 없으므로 project_participants와 close_requests를 먼저 지우고 프로젝트를 지운다.
- **보기:** PENDING과 REJECTED는 만든 사람과 팀장만 볼 수 있다(C1).

### 2.8 project_participants

**목적:** 프로젝트에서 업무를 맡을 수 있는 참여자를 저장한다. 제외된 뒤에도 행을 남겨 "제외된 참여자" 표시와 재추가에 쓴다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| project_id | BIGINT | Y | - | FK → projects.id |
| user_id | BIGINT | Y | - | FK → users.id |
| added_at | DATETIME(6) | Y | - | 가장 최근에 참여자가 된 시각 |
| removed_at | DATETIME(6) | N | - | 제외된 시각. NULL이면 현재 참여자 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| updated_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |

**제약조건**
- PK(id)
- FK(project_id) → projects
- FK(user_id) → users
- UNIQUE(project_id, user_id)
- INDEX(user_id)

**규칙**
- **등록:** 만든 사람만 추가할 수 있고, 현재 팀원만 대상이 된다(C2).
  - 이미 현재 참여자면 막는다.
  - 제외되었던 사람이면 removed_at을 비운다(P32).
  - 역할을 이어받는 사람이 참여자가 아니면 자동으로 추가한다(B3).
- **제외:** 만든 사람만 할 수 있고, 만든 사람 자신은 제외할 수 없다. CLOSING이나 CLOSED 상태에서는 막는다(P5, P12).
  - 같은 트랜잭션에서 removed_at을 채우고, 그 사람의 업무를 2.10의 "사람이 빠질 때"에 따라 정리한다.
- **"현재 참여자" 판단:** 현재 팀원이면서 removed_at이 NULL인 행이다. 업무 등록, 담당자·검토자 지정, 기여도 보기 권한에 쓴다.

### 2.9 close_requests

**목적:** 프로젝트 종료 요청과 승인·거절 결과를 저장한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| project_id | BIGINT | Y | - | FK → projects.id |
| requested_by | BIGINT | Y | - | FK → users.id. 요청한 만든 사람 |
| type | VARCHAR(20) | Y | - | COMPLETE, INCOMPLETE, DISCARD |
| reason | VARCHAR(500) | N | - | 종료 사유 |
| status | VARCHAR(20) | Y | 'PENDING' | PENDING, APPROVED, REJECTED, CANCELED |
| pending_key | TINYINT | N | 생성 컬럼 | `CASE WHEN status = 'PENDING' THEN 1 ELSE NULL END` (STORED) |
| reject_reason | VARCHAR(500) | N | - | 거절 이유 |
| decided_by | BIGINT | N | - | FK → users.id. 처리한 팀장 |
| decided_at | DATETIME(6) | N | - | 처리하거나 취소한 시각 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| version | BIGINT | Y | 0 | 낙관적 잠금 |

**제약조건**
- PK(id)
- FK(project_id) → projects
- FK(requested_by) → users
- FK(decided_by) → users
- UNIQUE(project_id, pending_key): 대기 중인 종료 요청은 프로젝트당 하나다.
- CHECK(`type = 'COMPLETE' OR reason IS NOT NULL`): 미완료 마감과 폐기는 사유가 필수다(P15).
- CHECK(`status <> 'REJECTED' OR reject_reason IS NOT NULL`): 거절 이유가 필수다(P3).

**규칙**
- **등록:** ACTIVE 프로젝트에서 만든 사람만 요청할 수 있다(G1).
  - type이 COMPLETE면 완료되지 않은 업무가 하나도 없어야 한다. 있으면 미완료 마감을 안내한다(features 4장 결정 3).
  - 요청하는 시점에 요청한 사람이 팀장이면 status='APPROVED', decided_by=본인으로 만들고, 같은 트랜잭션에서 프로젝트를 CLOSED로 바꾼다(P31).
  - 팀장이 아니면 PENDING으로 만들고 프로젝트를 CLOSING으로 바꾼다.
- **처리:** 현재 팀장만 PENDING 행을 처리할 수 있다. 아니면 `ALREADY_PROCESSED`를 돌려준다.
  - 승인: 프로젝트를 CLOSED로 바꾼다.
  - 거절: reject_reason이 필수이고, 프로젝트를 ACTIVE로 되돌린다.
- **취소:** 요청한 사람(현재 만든 사람)이 PENDING 상태에서 CANCELED로 바꾸고, 프로젝트를 ACTIVE로 되돌린다(P4).
- **삭제:** 팀이나 프로젝트를 지울 때만 지운다.

### 2.10 tasks

**목적:** 업무 내용, 담당자·마감일·크기, 진행 상태, 검토와 완료 기록, 최근 수정 요청·되돌리기 이유를 저장한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | Y | AUTO_INCREMENT | PK |
| project_id | BIGINT | Y | - | FK → projects.id |
| title | VARCHAR(100) | Y | - | 업무 제목 |
| description | VARCHAR(2000) | N | - | 설명 |
| created_by | BIGINT | Y | - | FK → users.id. 등록한 사람 |
| assignee_id | BIGINT | N | - | FK → users.id. 담당자. NULL이면 담당자 미정 |
| due_date | DATE | N | - | 업무 마감일 |
| size | VARCHAR(10) | N | - | SMALL(1점), MEDIUM(3점), LARGE(5점) |
| status | VARCHAR(20) | Y | 'TODO' | TODO, IN_PROGRESS, IN_REVIEW, DONE |
| reviewer_id | BIGINT | N | - | FK → users.id. 검토자 |
| completed_by | BIGINT | N | - | FK → users.id. 완료 처리한 사람 |
| completed_at | DATETIME(6) | N | - | 완료 시각 |
| feedback_type | VARCHAR(20) | N | - | CHANGES(수정 요청), REOPEN(완료 되돌리기) |
| feedback_reason | VARCHAR(500) | N | - | 최근 이유 |
| feedback_by | BIGINT | N | - | FK → users.id. 이유를 남긴 사람 |
| feedback_at | DATETIME(6) | N | - | 이유를 남긴 시각 |
| created_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| updated_at | DATETIME(6) | Y | CURRENT_TIMESTAMP(6) | |
| version | BIGINT | Y | 0 | 낙관적 잠금 |

**제약조건**
- PK(id)
- FK(project_id) → projects
- FK(created_by, assignee_id, reviewer_id, completed_by, feedback_by) → users
- INDEX(project_id, status)
- INDEX(assignee_id, status): 홈의 "내 업무"
- INDEX(reviewer_id, status): 홈의 "검토 요청"
- CHECK 제약

| 이름 | 조건 | 뜻 |
|---|---|---|
| ck_task_assignment | `(assignee_id IS NULL AND due_date IS NULL AND size IS NULL) OR (assignee_id IS NOT NULL AND due_date IS NOT NULL AND size IS NOT NULL)` | 담당자·마감일·크기는 함께 있거나 함께 없다(D3, P33) |
| ck_task_unassigned_todo | `assignee_id IS NOT NULL OR status = 'TODO'` | 담당자 미정 업무는 할 일이다 |
| ck_task_reviewer | `(status = 'IN_REVIEW') = (reviewer_id IS NOT NULL)` | 검토 중일 때만 검토자가 있다 |
| ck_task_done | `(status = 'DONE') = (completed_by IS NOT NULL AND completed_at IS NOT NULL)` | 완료일 때만 완료 기록이 있다 |
| ck_task_feedback | `(feedback_type IS NULL AND feedback_reason IS NULL AND feedback_by IS NULL AND feedback_at IS NULL) OR (feedback_type IS NOT NULL AND feedback_reason IS NOT NULL AND feedback_by IS NOT NULL AND feedback_at IS NOT NULL)` | 이유의 종류, 내용, 작성자, 시각은 함께 저장한다 |

**상태 전이 (PRD 7.5)**

| 현재 | 행동 | 할 수 있는 사람 | 다음 | 함께 바뀌는 값 |
|---|---|---|---|---|
| TODO | 시작 | 담당자 | IN_PROGRESS | - |
| IN_PROGRESS | 검토 요청 | 담당자 | IN_REVIEW | reviewer_id(담당자를 뺀 현재 참여자) |
| IN_REVIEW | 검토 요청 취소 | 담당자 | IN_PROGRESS | reviewer_id 비움(P6) |
| IN_REVIEW | 완료 | 지정된 검토자 | DONE | reviewer_id 비움, completed_by·completed_at 채움 |
| IN_REVIEW | 수정 요청(이유 필수) | 지정된 검토자 | IN_PROGRESS | reviewer_id 비움, feedback_*='CHANGES' |
| IN_PROGRESS | 직접 완료 | 담당자(다른 현재 참여자가 없을 때) | DONE | completed_by=담당자 |
| DONE | 완료 되돌리기(이유 필수) | 완료 처리한 사람. 그 사람이 현재 참여자가 아니면 만든 사람 | IN_PROGRESS | completed_* 비움, feedback_*='REOPEN'(P10) |
| DONE | 완료 되돌리기, 담당자가 현재 참여자가 아님 | 위와 같음 | TODO | 담당자·마감일·크기도 비움(P24, P33) |

**규칙**
- **공통:** 프로젝트가 ACTIVE일 때만 등록·수정·삭제·상태 변경을 할 수 있다. PENDING, REJECTED, CLOSING, CLOSED에서는 모두 막는다(P5, P16).
- **등록(D1):** 현재 참여자만 할 수 있다.
  - 제목은 1~100자다.
  - assignee_id, due_date, size는 NULL, status는 TODO로 만든다.
- **제목·설명 수정, 삭제(D2):** 등록한 사람과 만든 사람만 할 수 있고, TODO와 IN_PROGRESS 상태에서만 할 수 있다(P7, P9, P11).
  - 삭제는 행을 실제로 지우며 복구할 수 없다.
- **담당자·마감일·크기 지정(D3):** 만든 사람만 할 수 있다.
  - 세 값을 모두 받는다. 크기는 기본값 없이 직접 고른다.
  - 담당자는 현재 참여자여야 한다.
  - 새 마감일은 오늘 이후만 받는다. 이미 지난 마감일은 바꾸지 않으면 그대로 둔다.
  - DONE 상태에서는 바꿀 수 없다(P9).
  - 담당자가 바뀌면 status를 TODO로, reviewer_id를 NULL로 바꾼다(P8). IN_REVIEW 상태에서도 바꿀 수 있다(P7).
- **사람이 빠질 때:** 팀원을 내보내거나(B3) 참여자를 제외할 때(P12), 그 프로젝트의 DONE이 아닌 업무를 다음처럼 바꾼다.
  - 그 사람이 담당자인 업무: assignee_id, due_date, size, reviewer_id를 비우고 TODO로 바꾼다(P33).
  - 그 사람이 검토자인 업무: reviewer_id를 비우고 IN_PROGRESS로 바꾼다.
  - DONE 업무는 그대로 둔다. 기여도는 완료 당시의 담당자·크기로 계산된다(P13, P14).
- **동시 수정:** 상태를 바꾸는 요청은 version을 함께 받는다. 다르면 `STALE`을 돌려준다(ui-spec ⑪).

## 3. 관계 요약

| 부모 | 자식 | 관계 | FK | 비고 |
|---|---|---|---|---|
| users | email_tokens | 1:N | email_tokens.user_id | |
| users | refresh_tokens | 1:N | refresh_tokens.user_id | |
| users | team_members | 1:N | team_members.user_id | 한 사람이 여러 팀에 참여 |
| teams | team_members | 1:N | team_members.team_id | users와 teams의 N:M 연결 |
| users | teams | 1:N | teams.leader_id | 팀장은 팀마다 한 명 |
| teams | join_requests | 1:N | join_requests.team_id | |
| users | join_requests | 1:N | join_requests.user_id, decided_by | |
| teams | projects | 1:N | projects.team_id | 한 팀에 여러 프로젝트 |
| users | projects | 1:N | projects.creator_id | |
| projects | project_participants | 1:N | project_participants.project_id | users와 projects의 N:M 연결 |
| users | project_participants | 1:N | project_participants.user_id | |
| projects | close_requests | 1:N | close_requests.project_id | |
| users | close_requests | 1:N | close_requests.requested_by, decided_by | |
| projects | tasks | 1:N | tasks.project_id | |
| users | tasks | 1:N(5개) | created_by, assignee_id, reviewer_id, completed_by, feedback_by | |

## 4. 삭제와 탈퇴 순서

### 4.1 팀 삭제 (B6, P25)

FK가 모두 RESTRICT이므로 `TeamService`가 한 트랜잭션에서 아래 순서로 지운다.

1. tasks: 팀의 모든 프로젝트의 업무
2. close_requests
3. project_participants
4. projects
5. join_requests
6. team_members
7. teams

users와 다른 팀의 데이터는 바뀌지 않는다.

### 4.2 탈퇴 (운영자 API, PRD 7.1, P26)

선행 조건:
- 탈퇴할 사람이 팀장인 팀이 없어야 한다.
- ACTIVE·CLOSING 프로젝트에서 만든 사람인 경우가 없어야 한다.
- 혼자인 팀은 먼저 삭제한다.

한 트랜잭션에서 처리한다.
1. 만든 PENDING·REJECTED 프로젝트를 삭제한다(P34). 속한 모든 팀에서 업무를 정리한다(2.10의 "사람이 빠질 때").
2. project_participants에 removed_at을 채운다.
3. team_members에 left_at과 left_reason='WITHDRAWN'을 채운다.
4. PENDING인 join_requests를 CANCELED로 바꾼다.
5. email_tokens와 refresh_tokens를 지운다.
6. users의 email, password_hash, name을 NULL로 바꾸고 withdrawn_at을 채운다.

완료한 업무의 assignee_id와 completed_by는 그대로 둔다. 화면에는 "탈퇴한 사용자"로 보이고, 남은 팀원의 기여도는 바뀌지 않는다(H1).

## 5. 저장하지 않고 계산하는 값

| 값 | 계산 방법 |
|---|---|
| 남은 날짜, 마감 임박·지연 | DONE이 아니고 프로젝트가 CLOSED가 아닌 업무의 due_date와 오늘(한국 날짜)을 비교 |
| 조치 분류 | 지연, 임박, 검토 대기(IN_REVIEW), 담당자 미정(assignee_id IS NULL) |
| 기여도 | CLOSED이면서 close_type이 COMPLETE나 INCOMPLETE인 프로젝트에서, DONE 업무의 size 점수를 assignee_id별로 더한 값 ÷ 전체 합 |
| 폐기 기록 | close_type이 DISCARD인 프로젝트의 DONE 업무를 담당자별로 묶음(참여자에게만) |
| "미완료"·"중단" 표시 | CLOSED 프로젝트의 DONE이 아닌 업무. INCOMPLETE면 "미완료", DISCARD면 "중단" |
| 나간 팀원, 제외된 참여자, 탈퇴한 사용자 | team_members.left_at, project_participants.removed_at, users.withdrawn_at |
| 수정 요청을 받은 업무 | status가 IN_PROGRESS이고 feedback_type이 CHANGES |

## 6. 프로토타입 가상 데이터 대응 예

프로토타입의 "오늘은 12월 22일"을 기준으로, 가상 데이터를 행으로 옮긴 예다.

**users:** 1 지민, 2 민수, 3 서연, 4 도윤, 5 하린

**teams**
- 10 "2학기 캡스톤 디자인", leader_id=1
- 11 "데이터베이스 팀플"

**team_members (팀 10)**

| user_id | left_at | left_reason | 비고 |
|---|---|---|---|
| 1 | NULL | NULL | |
| 2 | NULL | NULL | |
| 3 | NULL | NULL | |
| 5 | 값 있음 | LEFT | "나간 팀원" 하린 |

**join_requests:** (team 10, user 4 도윤, PENDING). ⑦과 ⑧에 보이는 참여 신청이다.

**projects (팀 10)**

| id | 이름 | creator_id | status | 그 밖의 값 |
|---|---|---|---|---|
| 100 | 중간 발표 준비 | 1 | ACTIVE | due_date=2027-01-10 |
| 101 | 최종 보고서 작성 | 3 | PENDING | |
| 102 | 아이디어 스케치 | 1 (예시 값) | CLOSED | close_type=INCOMPLETE, close_reason="기말 일정으로 범위를 줄였어요" |

**tasks (프로젝트 100)**

| 제목 | 담당자 | 크기 | 상태 | 그 밖의 값 |
|---|---|---|---|---|
| 설문지 만들기 | 2 | SMALL | TODO | due 12/23 |
| 시연 영상 촬영 | NULL | NULL | TODO | 마감일 NULL |
| 발표 대본 작성 | NULL | NULL | TODO | 마감일 NULL |
| 자료 조사 정리 | 3 | MEDIUM | IN_PROGRESS | due 12/20 → 지연으로 계산 |
| 발표 자료 제작 | 1 | LARGE | IN_REVIEW | reviewer_id=2, created_by=3 |
| 주제 선정 | 1 | SMALL | DONE | due 12/15 |
| 역할 분담표 | 3 | SMALL | DONE | due 12/16 |

**tasks (프로젝트 102)**

| 제목 | 담당자 | 크기 | 상태 |
|---|---|---|---|
| 발표 초안 | 1 | LARGE | DONE |
| 주제 정리 | 1 | SMALL | DONE |
| 사례 조사 | 3 | MEDIUM | DONE |
| 키워드 정리 | 5 하린 | SMALL | DONE |
| 참고 사례 표 정리 | 3 | MEDIUM | IN_PROGRESS |

담당자가 있는 업무이므로 모두 마감일이 있다(ck_task_assignment). 예: "참고 사례 표 정리" 12/12.

- 기여도: 지민 6점 60%, 서연 3점 30%, 하린 1점 10%. 하린은 team_members.left_at이 있어 "나간 팀원"으로 표시된다.
- "참고 사례 표 정리"는 DONE이 아니고 close_type이 INCOMPLETE이므로 "미완료"로 표시된다.

## 7. JPA와 ddl-auto 참고

- 개발 초기에는 `ddl-auto`로 테이블을 만든다(architecture 7.1). 아래는 ddl-auto가 만들지 않으므로 따로 처리한다.

| 항목 | 개발 중 | 공개 전 |
|---|---|---|
| pending_key 생성 컬럼과 그 UNIQUE | `@Column(columnDefinition = "TINYINT GENERATED ALWAYS AS (...) STORED", insertable = false, updatable = false)`와 `@Table(uniqueConstraints)` | 마이그레이션 SQL로 관리 |
| CHECK 제약 | Entity의 상태 전이 메서드에서 같은 조건을 검사 | 마이그레이션 SQL에 CHECK 추가 |
| 기본값(DEFAULT) | Entity 필드 초깃값으로 지정 | DDL에 DEFAULT 명시 |
| ON DELETE RESTRICT | MySQL 기본 동작과 같음 | DDL에 명시 |

- enum은 `@Enumerated(EnumType.STRING)`만 쓴다. `ORDINAL`은 쓰지 않는다.
- 연관관계는 `@ManyToOne(fetch = LAZY)`를 기본으로 하고, 컬렉션 매핑(`@OneToMany`)은 꼭 필요한 곳에만 둔다. cascade 삭제는 쓰지 않는다(1.1 팀 삭제 결정).
