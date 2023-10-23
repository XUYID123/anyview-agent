package com.anyview.gdb.utils.debugger.core.dto.basic;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ojj
 * @Modified wzq
 * @Modified time 20231023
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DebugInfo extends RunInfo {
    /**
     * 题目名称
     */
    private String questionFullName;
    /**
     * 做题数据id
     */
    private Long exerciseId;
    /**
     * 教师身份标志位
     */
    private Boolean isTeacher;
    /**
     * 代码信息
     */
    private List<CodingFileInfo> breakPointInfo;
    /**
     * 题目内容
     */
    private String content;
}
