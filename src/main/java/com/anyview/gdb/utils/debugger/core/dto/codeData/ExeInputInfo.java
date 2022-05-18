package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ojj
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExeInputInfo {
    private Integer labExerciseId;
    private String inputStr;
    private Boolean isTeacher;
}
