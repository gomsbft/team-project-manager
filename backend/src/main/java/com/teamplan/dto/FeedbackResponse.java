package com.teamplan.dto;

import com.teamplan.entity.FeedbackType;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** TaskDetail.feedback: 최근 수정 요청 이유 또는 완료를 되돌린 이유 */
@Getter
@AllArgsConstructor
public class FeedbackResponse {

    private FeedbackType type;
    private String reason;
    private UserRef by;
    private String at;         // ISO 8601, 한국 시간 오프셋
}
