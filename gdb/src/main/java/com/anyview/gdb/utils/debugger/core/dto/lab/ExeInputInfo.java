package com.anyview.gdb.utils.debugger.core.dto.lab;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 欧家骏
 */
@NoArgsConstructor
@Data
@AllArgsConstructor
public class ExeInputInfo {
    private Long labExerciseId;
    private String inputStr;
    private Boolean isTeacher;
}
