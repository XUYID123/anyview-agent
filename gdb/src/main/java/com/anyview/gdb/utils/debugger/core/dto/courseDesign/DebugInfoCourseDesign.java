package com.anyview.gdb.utils.debugger.core.dto.courseDesign;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author navie
 * @create 2024-05-17-17:10
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DebugInfoCourseDesign {
    /**
     * 题目名称
     */
    private String questionFullName;
    /**
     * 做题数据id
     */
    private Long courseDesignExerciseId;
    /**
     * 教师身份标志位
     */
    private Boolean isTeacher;
    /**
     * 代码信息
     */
    private List<CodingFileInfoNew> breakPointInfo;
    /**
     * 题目内容
     */
    private String content;
}
