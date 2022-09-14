package com.anyview.gdb.utils.debugger.core.dto.lab;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 欧家骏
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InitInfo {

    /**
     * 编程语言id
     */
    private Integer languageId;

    /**
     * 编程类型
     */
    private Integer workType;
}
