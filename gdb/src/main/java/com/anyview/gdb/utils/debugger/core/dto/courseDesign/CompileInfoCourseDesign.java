package com.anyview.gdb.utils.debugger.core.dto.courseDesign;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * @author navie
 * @create 2024-05-17-16:19
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompileInfoCourseDesign {
    /**
     * 题目名
     */
    private String questionFullName;
    /**
     * 题目id
     */
    private Long courseDesignExerciseId;
    /**
     * 学生代码
     */
    private List<CodingFileInfoNew> codeInfos;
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
