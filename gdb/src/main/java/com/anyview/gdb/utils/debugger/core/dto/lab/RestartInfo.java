package com.anyview.gdb.utils.debugger.core.dto.lab;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author kyr
 */
@NoArgsConstructor
@Data
@AllArgsConstructor
public class RestartInfo {
    private Long labExerciseId;
    private Boolean isTeacher;
}
