package com.teamplan.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 마감 표시 (api-spec 2.5 Due) */
@Getter
@AllArgsConstructor
public class DueResponse {

    private LocalDate date;     // YYYY-MM-DD
    private Integer daysLeft;   // 음수면 지난 일수
    private String status;      // NONE, NORMAL, SOON, OVERDUE
}
