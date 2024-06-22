package com.anyview.gdb.utils.debugger.core.dto.courseDesign;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @program: 0717
 * @description: 运行消息格式
 * @author navie
 * @create 2024-05-17-16:25
 */
@NoArgsConstructor
@Data
@AllArgsConstructor
public class RunInfoCourseDesign {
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
    private List<CodingFileInfoNew> codeInfos;
    /**
     * 题目内容
     */
    private String content;

    public RunInfoCourseDesign(String questionFullName, Long courseDesignExerciseId) {
        this.questionFullName=questionFullName;
        this.courseDesignExerciseId=courseDesignExerciseId;
    }
}
