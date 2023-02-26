package com.anyview.gdb.utils.debugger.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
@AllArgsConstructor
public class ExeInputFormat {
    private Integer eID;
    private String inputStr;
    private Boolean isTeacher;
    private Integer kind;
}
