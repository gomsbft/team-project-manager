package com.teamplan.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.teamplan.entity.User;

/** 사용자 임시 저장소. DB를 연결하기 전까지 ArrayList에 두므로 서버를 다시 켜면 가입한 계정이 사라진다 */
@Repository
public class UserRepository {

    private static final long FIRST_ID = 1001L;

    private final List<User> users = new ArrayList<>();
    private long nextId = FIRST_ID;

    /** ID가 없으면 다음 번호를 붙여 저장한다 */
    public synchronized User save(User user) {
        if (user.getId() == null) {
            user.assignId(nextId);
            nextId = nextId + 1;
        }
        users.add(user);
        return user;
    }

    public synchronized Optional<User> findById(Long id) {
        for (User user : users) {
            if (user.getId().equals(id)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    /** 이메일은 소문자로 바꾼 값으로 찾는다. 탈퇴한 계정은 이메일이 없어 찾히지 않는다 */
    public synchronized Optional<User> findByEmail(String email) {
        for (User user : users) {
            if (user.getEmail() != null && user.getEmail().equals(email)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    public synchronized boolean existsByEmail(String email) {
        return findByEmail(email).isPresent();
    }
}
