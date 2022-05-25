package com.anyview.gdb.utils.debugger.core.dto.lab;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ojj
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NextStepInfo {
    private String cmd;
    private Integer labExerciseId;
    private Boolean isTeacher;
}
