package com.anyview.gdb.utils.debugger.core.dto.basic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author hjq
 * @date 2022/12/3 15:41
 * @Modified wzq
 * @Modified time 20231023
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SkipOutInfo {
    private Long exerciseId;
    private Boolean isTeacher;
}
