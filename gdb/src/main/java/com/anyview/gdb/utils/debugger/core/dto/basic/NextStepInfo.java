package com.anyview.gdb.utils.debugger.core.dto.basic;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ojj
 * @Modified wzq
 * @Modified time 20231023
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NextStepInfo {
    private String cmd;
    private Long exerciseId;
    private Boolean isTeacher;
}
