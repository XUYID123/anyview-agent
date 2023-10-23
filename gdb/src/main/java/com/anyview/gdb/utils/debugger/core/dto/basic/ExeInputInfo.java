package com.anyview.gdb.utils.debugger.core.dto.basic;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 欧家骏
 * @Modified wzq
 * @Modified time 20231023
 */
@NoArgsConstructor
@Data
@AllArgsConstructor
public class ExeInputInfo {
    private Long exerciseId;
    private String inputStr;
    private Boolean isTeacher;
}
