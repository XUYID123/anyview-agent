package com.anyview.gdb.utils.debugger.core.dto.courseDesign;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author: lintao
 * @date: 2024/5/12 15:09
 * @description:
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class CourseDesignRunInfo {


    /**
     * 题目名称
     */
    private String questionFullName;
    /**
     * 做题题目id
     */
    private Long pid;
    /**
     * 教师身份标志位
     */
    private Boolean isTeacher;
    /**
     * 代码信息
     */
    private List<CodingFileInfo> codeInfos;
    /**
     * 题目内容
     */
    private String content;

    public CourseDesignRunInfo(String questionFullName, Long pid) {
        this.questionFullName=questionFullName;
        this.pid=pid;
    }

}
