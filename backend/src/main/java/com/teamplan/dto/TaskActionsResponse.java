package com.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** TaskDetail.actions (api-spec 9장). 각 값이 null이면 버튼을 숨긴다 */
@Getter
@AllArgsConstructor
public class TaskActionsResponse {

    private ActionResponse start;
    private ActionResponse requestReview;
    private ActionResponse cancelReview;
    private ActionResponse complete;
    private ActionResponse requestChanges;
    private ActionResponse reopen;
    private ActionResponse assign;
    private ActionResponse edit;
    private ActionResponse delete;
}
