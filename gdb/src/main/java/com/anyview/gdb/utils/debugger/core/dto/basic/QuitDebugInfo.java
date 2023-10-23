package com.anyview.gdb.utils.debugger.core.dto.basic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ojj
 * @Modified wzq
 * @Modified time 20231023
 */

@NoArgsConstructor
@Data
@AllArgsConstructor
public class QuitDebugInfo {
    private Integer exerciseId;
    private Boolean isTeacher;
}
