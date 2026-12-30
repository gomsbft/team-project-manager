# 팀플랜 (team-project-manager)

팀 프로젝트의 업무 분담과 진행 상황을 관리하는 웹 서비스. 대상은 대학생과 부트캠프 수강생이며, 혼자 AI와 함께 약 1개월 안에 첫 버전을 만드는 것이 목표다.

현재 단계: 기획, 화면 설계, 시스템 설계, 개발 계획(`docs/development-plan.md`)을 마쳤다. 개발에 쓰는 기술은 아래 "개발 업무 규칙"의 기술 스택을 따른다. 코드는 아직 없다.

현재 작업 범위(2026-12-28, 2026-12-29 인증 추가, 자세한 내용은 `docs/development-plan.md` "현재 단계"):
- 업무 등록(TASK-1), 업무 목록 조회(TASK-12), 회원가입·로그인(AUTH-1, AUTH-4, AUTH-8), 업무 상세와 상태 변경(TASK-2, TASK-6~11, 참여자 목록 PROJ-12)을 구현한다. `@Repository` 일반 클래스와 `ArrayList`로 로컬에서만 개발하고, MySQL·JPA 연결은 다음 단계에서 한다.
- 인증은 Bearer Access JWT(30분)다. 화면은 토큰을 React 메모리 상태에만 둔다. Refresh와 30일 로그인 유지, 메일 발송은 보류했다(architecture 7.1).
- AI: 프로젝트 구성, DTO, Controller, 데이터 모델, 임시 Repository, 목록 조회 기능, 프론트엔드, 업무 상태 변경 Service(2026-12-29 사용자 결정)
- 사용자: 업무 등록 Service의 핵심 메서드. AI는 이 메서드의 이름·매개변수·반환형만 만들고 본문은 작성하거나 고치지 않는다.

## 문서 구조

| 파일 | 역할 |
|---|---|
| `docs/idea.md` | 처음 서비스 아이디어 |
| `docs/service-proposal.md` | 서비스의 목적과 방향 |
| `docs/prd.md` | 첫 버전(MVP) 범위, 요구사항, 완료 기준, 개발 순서. 범위가 기획서와 다르면 PRD를 따른다 |
| `docs/features.md` | 기능 22개(A1~H1)의 요구사항, 확정한 결정(4장), 권한(5장), 공통 정책 P1~P34(6장) |
| `docs/ui-spec.md` | 화면 목록과 이동, 화면별 정보와 버튼, 예외 화면. 2장에 이 문서에서 확정한 결정이 있다 |
| `docs/design-guide.md` | 레이아웃, 구성 요소, 색, 글자, 간격, 접근성 |
| `docs/architecture.md` | 시스템 설계: 기술별 역할, 계층 구조, Entity, API 목록, 인증(JWT)·CSRF, 로컬 환경. 7.1 결정한 내용, 7.2 남은 결정 |
| `docs/api-spec.md` | REST API 명세: 요청·응답 필드, 컬럼 대응, 권한, 검증, 오류 예시 |
| `docs/erd.md` | MySQL 테이블, 컬럼, 제약, 관계, 등록·수정·삭제 규칙 |
| `docs/development-plan.md` | 개발 작업 목록(T0-1~T7-2), 순서와 의존 관계, 완료 확인 방법, 착수 전 결정(2장), 디렉터리 구성 |
| `prototype/index.html`, `prototype/styles.css` | 디자인 가이드를 적용한 정적 화면 예시. 색과 크기는 `styles.css`의 `:root` 변수에 모여 있다 |
| `design-captures/` | 참고 서비스 화면. 정보 배치와 사용 방식만 참고하고 로고, 디자인, 아이콘, 색 조합은 가져오지 않는다 |

서비스 정책은 현재 `docs/features.md` 5장(권한)과 6장(P1~P34)에서 관리한다. `docs/policies.md`는 아직 없으며, 만들면 정책의 기준 문서로 삼는다.

### 알려진 문서 간 차이

- `docs/ui-spec.md` 2장의 결정(지난 마감일, 정렬, 시간대, 기여도 반올림, 비밀번호 조건, 링크 유효 시간 등)은 `docs/prd.md`·`docs/features.md`에 아직 반영되지 않았다.
- 승인 요청 이메일은 기획서에서는 확정 기능, PRD에서는 "여유가 있으면 포함"이다.
- `docs/architecture.md`(3.1, 3.2, 7.1)와 `docs/development-plan.md`(3장, T0-3, T0-4)는 아래 "개발 업무 규칙"과 기술·구조가 다르다.
  - 버전과 언어: 문서는 Java 17, Spring Boot 3, TypeScript. 규칙은 Java 21, Spring Boot 4.1.x, JavaScript, Gradle Groovy, Lombok
  - 패키지: 문서는 도메인별 패키지(`auth`, `team`, `task` 등) 안에 Controller·Service·Entity를 둔다. 규칙은 `controller`, `service`, `repository`, `dto`, `entity` 패키지로 나눈다
  - DTO: 문서는 Java `record`. 규칙은 Lombok을 쓴 일반 class
  - 저장소: 개발 계획은 처음부터 MySQL과 JPA를 쓴다. 규칙에는 DB 연동 전 ArrayList 저장소 단계가 있다

이 차이를 정리할 때도 어느 쪽을 따를지 먼저 묻는다.

## 공통 규칙

- 작업 유형(기획, 디자인, 설계·개발)에 따라 아래 해당 규칙을 적용한다.
- 작업을 시작하기 전에 관련 문서를 먼저 읽는다.
- 문서 간 내용이 충돌하면 임의로 정하지 말고 질문한다.
- 중요한 결정은 사용자가 내린다. 질문은 한 번에 하나씩, 선택지와 추천 이유를 함께 제시한다.
- 개발 작업에서 무엇을 질문하고 무엇을 직접 정할지는 "개발 업무 규칙 > 작업 범위와 의사결정"을 따른다.
- 확정된 기능, 정책, 디자인을 임의로 바꾸거나 추가하지 않는다. "제안", "검토가 필요한 사항", 📌, "미정"으로 표시된 내용은 확정이 아니다.
- 문서를 바꾸면 관련 문서에도 같은 내용을 일관되게 반영한다.

## 기획 작업

- 아이디어는 `idea.md`, 목적과 방향은 `service-proposal.md`에서 확인한다.
- MVP와 개발 범위는 `prd.md`를 기준으로 관리한다. 6.2(여유가 있으면 포함), 6.3(보류) 기능은 사용자가 결정하기 전에는 범위에 넣지 않는다.
- 기능별 요구사항은 `features.md`, 정책과 예외 상황은 정책 기준 문서(현재 `features.md` 5·6장)로 관리한다.
- 문서의 기존 표기(📌 미정, P번호 정책, † 보완 내용, "만든 사람"의 뜻)를 따른다.

## 디자인 작업

- 기획 문서와 서비스 정책을 바탕으로 디자인한다.
- 화면 구성과 사용자 흐름은 `ui-spec.md`, 시각적 일관성은 `design-guide.md`를 기준으로 하고 `prototype/`을 참고한다.
- 색, 글꼴, 간격, 레이아웃, 구성 요소는 디자인 가이드의 값을 쓴다. 프로토타입에서는 `:root` 변수를 사용하고 값을 직접 쓰지 않는다.
- 휴대폰 한 열 배치가 기준이고 컴퓨터는 3영역 배치다. 디자인 가이드 1장에서 제외한 요소(캘린더, 칸반, 간트, 댓글, 완료율 그래프 등)는 넣지 않는다.
- 디자인을 바꾸면 `design-guide.md`, `ui-spec.md`, `prototype/` 중 관련된 곳에 함께 반영한다.

## 시스템 설계와 개발

사용자가 요청하면 진행한다.

- 기술 구조는 `architecture.md`를 기준으로 한다.
- 데이터베이스 설계는 `erd.md`를 기준으로 한다.
- 요청·응답과 API 동작은 `api-spec.md`를 기준으로 한다.
- 구현할 기능과 권한은 기획 문서(`prd.md`, `features.md`)와 서비스 정책(현재 `features.md` 5·6장)을 따른다.
- 구현은 `development-plan.md`에서 선택한 작업의 범위만 진행한다. 순서와 선행 작업도 이 문서를 따른다.
- 문서가 서로 다르거나 설계를 바꿔야 하면 구현하기 전에 먼저 확인한다. `architecture.md` 7.2, `development-plan.md` 2장처럼 아직 정하지 않은 사항도 먼저 결정을 받는다.
- 설계를 바꾸기로 하면 `architecture.md`, `erd.md`, `api-spec.md` 중 관련된 곳에 함께 반영한다.

## 개발 업무 규칙

코드를 작성할 때 적용한다. 기획에서 결정한 기능과 정책은 이 규칙으로 바꾸지 않는다.

### 기술 스택

- 백엔드는 Java 21, Spring Boot 4.1.x의 안정 버전, Gradle Groovy, Lombok을 쓴다.
- 프론트엔드는 Next.js App Router, React, JavaScript, CSS, npm을 기본으로 한다.
- DB를 연동하는 단계에서는 MySQL 8과 Spring Data JPA를 쓴다.
- `architecture.md`와 이 기술이 충돌하면 적용하기 전에 알린다. 현재 알려진 충돌은 "알려진 문서 간 차이"에 있다.
- 현재 작업에 필요한 기술만 쓰고, 미래 기능을 미리 구현하지 않는다.

### 패키지와 클래스 구조

- 패키지는 `controller`, `service`, `repository`, `dto`, `entity`로 나눈다. 보안 설정(`SecurityConfig`)만 `config` 패키지에 둔다(2026-12-29 승인).
- Controller
  - `@RestController`와 `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping` 중 필요한 것을 쓴다.
  - 요청은 `@PathVariable`, `@RequestParam`, `@RequestBody`로 받는다.
  - 응답은 `ResponseEntity`와 `HttpStatus`로 명세에 맞게 돌려준다.
- Service
  - `@Service`를 붙인 일반 클래스로 작성하고, 비즈니스 로직은 Service에서 처리한다.
  - Service 인터페이스와 Impl 클래스는 만들지 않는다.
- 의존성 주입
  - Controller와 Service에 `@RequiredArgsConstructor`를 붙이고, 의존 객체를 `private final` 필드로 선언해 생성자 주입을 쓴다.
  - 생성자를 따로 작성하거나 `@Autowired` 필드 주입을 쓰지 않는다.
- DTO
  - 일반 class로 만들고 필드는 `private`으로 둔다.
  - 요청 DTO에는 `@Getter`, `@NoArgsConstructor`, 필요한 경우 `@Setter`를 쓴다.
  - 응답 DTO에는 `@Getter`, `@AllArgsConstructor`를 쓴다.
  - Lombok이 만드는 getter, setter, 생성자를 직접 다시 작성하지 않는다.
- 데이터 모델
  - 필드와 자료형은 `erd.md`와 `api-spec.md`를 확인해 정한다.
  - 값을 바꿔야 하는 필드는 의미가 분명한 수정 메서드로 바꾼다.
- 변환
  - Service에서 getter와 `new` 생성자로 DTO와 데이터 모델을 직접 변환한다.
  - 별도 Mapper 클래스나 매핑 프레임워크는 기본적으로 쓰지 않는다.

### Java 문법과 명명 규칙

- if/else, for, 향상된 for, 일반 메서드, 생성자, getter를 우선 쓴다.
- 컬렉션은 `ArrayList`와 `List`를 기본으로 하고, 필요할 때 `HashMap`과 `HashSet`을 쓴다.
- 정해진 상태값은 필요할 때 enum으로 나타낸다.
- 람다식과 Stream은 코드가 단순해질 때만 쓴다. 복잡한 체이닝이나 중첩 람다 대신 조건문과 반복문을 쓴다.
- 불필요한 추상 클래스, 인터페이스, 제네릭 공통 클래스, `record`, Builder는 만들지 않는다.
- Lombok은 `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@RequiredArgsConstructor`를 용도에 맞게 쓴다.
- 이름 규칙
  - 클래스는 PascalCase, 변수와 메서드는 camelCase, 패키지는 소문자, 상수는 UPPER_SNAKE_CASE로 쓴다.
  - 이름은 기능을 설명하도록 짓는다.

### Repository와 데이터 저장

- DB 연동 전
  - `@Repository`를 붙인 일반 클래스에 `ArrayList`를 두고, `add`와 반복문으로 저장과 조회를 구현한다.
  - 테스트 데이터는 서버에만 두고, 모든 요청이 같은 저장소를 공유한다.
- JPA Entity
  - `@Entity`, `@Id`를 쓴다. 자동 증가 PK로 설계했다면 `@GeneratedValue(strategy = GenerationType.IDENTITY)`를 쓴다.
  - `@Getter`, `@NoArgsConstructor`를 쓴다. 필요한 매개변수 생성자와 수정 메서드는 Entity의 필드와 ID 생성 방식에 맞춰 작성한다.
  - Entity 전체에 `@Setter`나 `@Data`를 붙이지 않는다.
- JPA Repository
  - `JpaRepository<Entity, ID 타입>`을 상속하는 인터페이스로 작성한다.
  - ID 타입은 `erd.md`에 맞춘다. BIGINT 식별자는 `Long`을 쓴다.
  - `save`, `findAll`, `findById`, `deleteById`와 필요한 `findBy...` 쿼리 메서드를 우선 쓴다.
- 수정
  - 필요하면 Service 메서드에 `@Transactional`을 붙인다. Entity를 조회한 뒤 수정 메서드를 불러 변경 감지로 저장한다.
  - `@Transactional`은 `jakarta.transaction.Transactional`을 import한다.
- DB 관계를 Java로 어떻게 매핑할지는 `erd.md`와 정책에 맞춰 연동 단계에서 정한다.
- 실제 데이터가 있는 DB의 테이블과 데이터를 임의로 삭제하거나 초기화하지 않는다.

### 검증과 예외 처리

- 요청 필드의 필수 여부, 길이, 숫자 범위는 명세에 맞게 검사한다. `@Valid`, `@NotBlank`, `@NotNull`, `@Size`, `@Min`, `@Max` 등은 필요한 곳에만 쓴다.
- 권한, 팀 소속, 자료의 존재 여부, 비즈니스 규칙은 Service에서 검사한다.
- 조회에 실패한 것을 성공 응답의 `null`로 처리하지 않는다.
- 실패한 요청에는 명세에 정한 상태 코드와 오류 응답을 돌려준다.
  - 간단한 비즈니스 오류는 `org.springframework.web.server.ResponseStatusException`과 `HttpStatus`로 전달한다.
  - 명세에 공통 오류 JSON 형식이 있을 때만 `@RestControllerAdvice` 하나와 필요한 `@ExceptionHandler`를 쓴다. 현재 `api-spec.md` 2.4에 공통 오류 형식이 있다.
- 검증이 끝나기 전에 데이터를 저장하거나 수정하지 않는다.

### 프론트엔드

- 기존 HTML과 CSS 디자인(`prototype/`)을 유지하면서 React 컴포넌트로 구현한다.
- `useState`, `useEffect`, 이벤트 처리, `fetch`를 우선 쓴다.
- 실제 API 응답을 표시하고, 실패한 응답을 성공한 것처럼 처리하지 않는다.
- 추가 UI 라이브러리, 전역 상태 관리 라이브러리, 별도 HTTP 요청 라이브러리를 임의로 도입하지 않는다.

### 작업 범위와 의사결정

- 관련 기획·디자인·설계 문서를 읽고, 선택된 기능만 구현한다.
- Redis, Kafka, MapStruct, ModelMapper, QueryDSL, 복잡한 설계 패턴은 현재 요구사항에 필요하지 않으면 쓰지 않는다. 도입할지도 묻지 않는다.
- 변수명, 파일명, 기존 기술 안에서의 구현 방법은 이 규칙에 따라 직접 정한다.
- 아래 경우에만 이유와 영향 범위를 설명하고, 중요한 질문을 한 번에 하나씩 한다.
  - 기능, 정책, API, DB 구조, 기술 스택을 바꿔야 할 때
  - 필수 정보가 부족할 때
- 새로운 기술이 꼭 필요하면 기존 방식으로 해결할 수 없는 이유를 설명하고 승인을 받는다.
- 사용자가 직접 구현한다고 지정한 메서드는 완성하거나 수정하지 않는다.
- 작업을 마치면 변경한 파일, 실제 검증 결과, 검증하지 못한 사항을 알린다.
