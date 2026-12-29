package com.dnsneko.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class EmailChangeStatusVO {

    private Integer intervalDays;

    private Boolean canChange;

    private Long remainingDays;

    private String currentEmail;
}
