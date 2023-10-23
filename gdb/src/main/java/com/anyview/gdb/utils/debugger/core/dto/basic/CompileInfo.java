package com.anyview.gdb.utils.debugger.core.dto.basic;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * @author ojj
 * @Modified wzq
 * @Modified time 20231023
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompileInfo {

    /**
     * 题目名
     */
    private String questionFullName;
    /**
     * 题目id
     */
    private Long exerciseId;
    /**
     * 学生代码
     */
    private List<CodingFileInfo> codeInfos;
    /**
     * 是否为教师
     */
    private Boolean isTeacher;
    /**
     * 题目最后更新时间
     */
    private Date questionLastUpdated;
    /**
     * 题目内容
     */
    private String content;
}
