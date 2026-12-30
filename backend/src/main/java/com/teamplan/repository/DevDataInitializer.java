package com.teamplan.repository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.teamplan.entity.CloseType;
import com.teamplan.entity.FeedbackType;
import com.teamplan.entity.Project;
import com.teamplan.entity.ProjectParticipant;
import com.teamplan.entity.ProjectStatus;
import com.teamplan.entity.Task;
import com.teamplan.entity.TaskSize;
import com.teamplan.entity.TaskStatus;
import com.teamplan.entity.Team;
import com.teamplan.entity.TeamMember;
import com.teamplan.entity.User;

import lombok.RequiredArgsConstructor;

/**
 * 개발용 가상 데이터. 서버가 켜질 때 임시 저장소에 넣고, 서버를 다시 켜면 처음 상태로 돌아간다.
 * 마감일은 서버를 켠 날(한국 날짜)을 기준으로 정해서 언제 실행해도 임박·지연 표시가 같다.
 *
 * 로그인: 사용자 1~6은 메일 인증을 마친 계정이고 비밀번호는 모두 DEV_PASSWORD다. 7은 탈퇴한 계정이라 로그인할 수 없다.
 * 아래 결과는 1 지민(jimin@example.com)으로 로그인했을 때다.
 * 프로젝트 100 ACTIVE·참여      → 등록 201, 목록 200
 * 프로젝트 101 ACTIVE·미참여    → 등록 403 NO_PERMISSION, 목록 200
 * 프로젝트 102 CLOSING·참여     → 등록 403 PROJECT_NOT_ACTIVE, 목록 200 (PROJECT_CLOSING)
 * 프로젝트 103 CLOSED·참여      → 등록 403 PROJECT_NOT_ACTIVE, 목록 200 (endLabel INCOMPLETE)
 * 프로젝트 104 PENDING·민수가 만듦 → 등록·목록 404 (만든 사람과 팀장만 볼 수 있음)
 * 프로젝트 200 다른 팀           → 등록·목록 404
 */
@Component
@RequiredArgsConstructor
public class DevDataInitializer implements CommandLineRunner {

    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");
    /** 가상 계정 전용 비밀번호. 실제 비밀 값이 아니며 서버 메모리에만 해시로 둔다 */
    private static final String DEV_PASSWORD = "teamplan1234";

    private final UserRepository userRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final ProjectRepository projectRepository;
    private final ProjectParticipantRepository projectParticipantRepository;
    private final TaskRepository taskRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Instant now = Instant.now();
        Instant weekAgo = now.minus(Duration.ofDays(7));
        LocalDate today = LocalDate.now(KOREA_ZONE);

        // 사용자
        String devPasswordHash = passwordEncoder.encode(DEV_PASSWORD);
        userRepository.save(new User(1L, "jimin@example.com", devPasswordHash, "지민", weekAgo, null, weekAgo));
        userRepository.save(new User(2L, "minsu@example.com", devPasswordHash, "민수", weekAgo, null, weekAgo));
        userRepository.save(new User(3L, "seoyeon@example.com", devPasswordHash, "서연", weekAgo, null, weekAgo));
        userRepository.save(new User(4L, "doyun@example.com", devPasswordHash, "도윤", weekAgo, null, weekAgo));
        userRepository.save(new User(5L, "harin@example.com", devPasswordHash, "하린", weekAgo, null, weekAgo));
        userRepository.save(new User(6L, "jiho@example.com", devPasswordHash, "지호", weekAgo, null, weekAgo));
        userRepository.save(new User(7L, null, null, null, weekAgo, weekAgo, weekAgo));   // 탈퇴한 사용자

        // 팀 10: 팀장 서연, 팀원 지민·민수·서연·도윤, 나간 팀원 하린, 탈퇴한 사용자 7
        teamRepository.save(new Team(10L, "2학기 캡스톤 디자인", 3L));
        teamMemberRepository.save(new TeamMember(1L, 10L, 1L, weekAgo, null));
        teamMemberRepository.save(new TeamMember(2L, 10L, 2L, weekAgo, null));
        teamMemberRepository.save(new TeamMember(3L, 10L, 3L, weekAgo, null));
        teamMemberRepository.save(new TeamMember(4L, 10L, 4L, weekAgo, null));
        teamMemberRepository.save(new TeamMember(5L, 10L, 5L, weekAgo, now.minus(Duration.ofDays(2))));
        teamMemberRepository.save(new TeamMember(6L, 10L, 7L, weekAgo, now.minus(Duration.ofDays(1))));

        // 팀 20: 지민이 속하지 않은 팀
        teamRepository.save(new Team(20L, "다른 팀", 6L));
        teamMemberRepository.save(new TeamMember(7L, 20L, 6L, weekAgo, null));

        // 프로젝트
        projectRepository.save(new Project(100L, 10L, 3L, "중간 발표 준비", ProjectStatus.ACTIVE, null));
        projectRepository.save(new Project(101L, 10L, 2L, "기말 보고서", ProjectStatus.ACTIVE, null));
        projectRepository.save(new Project(102L, 10L, 1L, "시연 영상", ProjectStatus.CLOSING, null));
        projectRepository.save(new Project(103L, 10L, 3L, "아이디어 스케치", ProjectStatus.CLOSED, CloseType.INCOMPLETE));
        projectRepository.save(new Project(104L, 10L, 2L, "홍보 포스터", ProjectStatus.PENDING, null));
        projectRepository.save(new Project(200L, 20L, 6L, "다른 팀 프로젝트", ProjectStatus.ACTIVE, null));

        // 참여자
        projectParticipantRepository.save(new ProjectParticipant(1L, 100L, 1L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(2L, 100L, 2L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(3L, 100L, 3L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(4L, 100L, 4L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(5L, 101L, 2L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(6L, 101L, 4L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(7L, 102L, 1L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(8L, 102L, 2L, weekAgo, now.minus(Duration.ofDays(3))));  // 제외된 참여자
        projectParticipantRepository.save(new ProjectParticipant(9L, 102L, 4L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(10L, 103L, 1L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(11L, 103L, 3L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(12L, 104L, 2L, weekAgo, null));
        projectParticipantRepository.save(new ProjectParticipant(13L, 200L, 6L, weekAgo, null));

        // 프로젝트 100: 여러 상태의 업무
        taskRepository.save(new Task(100L, "발표 리허설", null, 3L,
                null, null, null, TaskStatus.TODO,
                null, null, null, null, null, null, null, weekAgo));
        taskRepository.save(new Task(100L, "자료 조사 정리", null, 3L,
                2L, today.plusDays(5), TaskSize.MEDIUM, TaskStatus.TODO,
                null, null, null, null, null, null, null, weekAgo));
        taskRepository.save(new Task(100L, "설문 결과 분석", null, 3L,
                1L, today.minusDays(1), TaskSize.MEDIUM, TaskStatus.IN_PROGRESS,
                null, null, null, null, null, null, null, weekAgo));
        taskRepository.save(new Task(100L, "발표 자료 제작", "중간 발표용 슬라이드 15장", 3L,
                1L, today.plusDays(2), TaskSize.LARGE, TaskStatus.IN_REVIEW,
                2L, null, null, null, null, null, null, weekAgo));
        taskRepository.save(new Task(100L, "역할 분담표 수정", null, 1L,
                4L, today.plusDays(3), TaskSize.SMALL, TaskStatus.IN_PROGRESS,
                null, null, null, FeedbackType.CHANGES, "표에 마감일을 넣어 주세요", 3L, now.minus(Duration.ofHours(5)), weekAgo));
        taskRepository.save(new Task(100L, "주제 선정", null, 3L,
                3L, today.minusDays(3), TaskSize.SMALL, TaskStatus.DONE,
                null, 2L, now.minus(Duration.ofDays(4)), null, null, null, null, weekAgo));
        taskRepository.save(new Task(100L, "참고 문헌 정리", null, 3L,
                5L, today.minusDays(2), TaskSize.MEDIUM, TaskStatus.DONE,
                null, 3L, now.minus(Duration.ofDays(3)), null, null, null, null, weekAgo));
        taskRepository.save(new Task(100L, "초기 일정표", null, 3L,
                7L, today.minusDays(4), TaskSize.SMALL, TaskStatus.DONE,
                null, 3L, now.minus(Duration.ofDays(5)), null, null, null, null, weekAgo));

        // 프로젝트 101: 지민이 참여하지 않은 프로젝트
        taskRepository.save(new Task(101L, "보고서 목차", null, 2L,
                4L, today.plusDays(7), TaskSize.MEDIUM, TaskStatus.TODO,
                null, null, null, null, null, null, null, weekAgo));

        // 프로젝트 102: 종료 승인 대기
        taskRepository.save(new Task(102L, "영상 편집", null, 1L,
                1L, today.plusDays(1), TaskSize.LARGE, TaskStatus.IN_PROGRESS,
                null, null, null, null, null, null, null, weekAgo));
        taskRepository.save(new Task(102L, "촬영 대본", null, 1L,
                2L, today.minusDays(2), TaskSize.SMALL, TaskStatus.DONE,
                null, 4L, now.minus(Duration.ofDays(4)), null, null, null, null, weekAgo));

        // 프로젝트 103: 미완료 마감으로 종료
        taskRepository.save(new Task(103L, "와이어프레임", null, 3L,
                1L, today.minusDays(12), TaskSize.MEDIUM, TaskStatus.DONE,
                null, 3L, now.minus(Duration.ofDays(12)), null, null, null, null, weekAgo));
        taskRepository.save(new Task(103L, "경쟁 서비스 비교", null, 3L,
                3L, today.minusDays(10), TaskSize.SMALL, TaskStatus.IN_PROGRESS,
                null, null, null, null, null, null, null, weekAgo));

        // 프로젝트 200: 다른 팀
        taskRepository.save(new Task(200L, "다른 팀 업무", null, 6L,
                null, null, null, TaskStatus.TODO,
                null, null, null, null, null, null, null, weekAgo));
    }
}
