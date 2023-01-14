package com.anyview.gdb.utils.debugger.core.dto.lab;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @program: 0717
 * @description: 运行消息格式
 * @author: Mr.Chen
 * @create: 2019-07-20 14:49
 **/
@NoArgsConstructor
@Data
@AllArgsConstructor
public class RunInfo {
    /**
     * 题目名称
     */
    private String questionFullName;
    /**
     * 做题数据id
     */
    private Long labExerciseId;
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
    /**
     * 题目类型
     */
    private Integer problemType;

    public RunInfo(String questionFullName, Long labExerciseId) {
        this.questionFullName=questionFullName;
        this.labExerciseId=labExerciseId;
    }
}
