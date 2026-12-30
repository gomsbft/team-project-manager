package com.teamplan.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** AUTH-1 가입 요청 (api-spec 2.7 입력값 검증) */
@Getter
@NoArgsConstructor
public class SignupRequest {

    @NotBlank(message = "이메일을 입력해 주세요")
    @Email(message = "이메일 형식을 확인해 주세요")
    @Size(max = 255, message = "이메일 형식을 확인해 주세요")
    private String email;

    @NotBlank(message = "영문과 숫자를 섞어 8자 이상")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9]).{8,}$", message = "영문과 숫자를 섞어 8자 이상")
    private String password;

    @NotBlank(message = "이름을 입력해 주세요")
    @Size(max = 20, message = "20자까지 입력할 수 있어요")
    private String name;
}
