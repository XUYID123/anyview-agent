package com.anyview.gdb.utils.debugger.core.dto.lab;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ojj
 */

@NoArgsConstructor
@Data
@AllArgsConstructor
public class QuitDebugInfo {
    private Integer labExerciseId;
    private Boolean isTeacher;
}
