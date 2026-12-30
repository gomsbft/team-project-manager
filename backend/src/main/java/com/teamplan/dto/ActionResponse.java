package com.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** api-spec 2.5 Action. 권한이 없으면 응답에서 null로 두어 버튼을 숨긴다 */
@Getter
@AllArgsConstructor
public class ActionResponse {

    private boolean allowed;
    private String reason;     // allowed가 false일 때 보여 줄 이유
}
