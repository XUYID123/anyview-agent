package com.anyview.gdb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NextStepFormat {
    private String cmd;
    private Integer eID;
    private Boolean isTeacher;
}
