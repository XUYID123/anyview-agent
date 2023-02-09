package com.anyview.gdb.utils.debugger.core.dto.lab;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author hjq
 * @date 2022/12/3 15:41
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SkipOutInfo {
    private Long labExerciseId;
    private Boolean isTeacher;
}
