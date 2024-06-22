package com.anyview.gdb.utils.debugger.core.dto.courseDesign;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * @author ojj
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseDesignCompileInfo {

    /**
     * 题目名
     */
    private String questionFullName;
    /**
     * 题目id
     */
    private Long pid;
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


}
