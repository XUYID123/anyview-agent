package com.anyview.gdb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompileFormat {
    private QuestionRes questionRes;
    private Integer eID;
    private String stuCode;
    private Boolean isTeacher;
}
