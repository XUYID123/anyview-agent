package com.anyview.gdb.utils.debugger.core.dto.basic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author kyr
 * @Modified wzq
 * @Modified time 20231023
 */
@NoArgsConstructor
@Data
@AllArgsConstructor
public class RestartInfo {
    private Long exerciseId;
    private Boolean isTeacher;
}
