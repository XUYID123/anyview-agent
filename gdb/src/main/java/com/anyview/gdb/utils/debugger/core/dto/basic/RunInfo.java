package com.anyview.gdb.utils.debugger.core.dto.basic;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @program: 0717
 * @description: 运行消息格式
 * @author: Mr.Chen
 * @create: 2019-07-20 14:49
 * @Modified wzq
 * @Modified time 20231023
 **/
@NoArgsConstructor
@Data
@AllArgsConstructor
public class RunInfo extends CompileInfo {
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
    private List<CodingFileInfo> codeInfos;
    /**
     * 题目内容
     */
    private String content;

    public RunInfo(String questionFullName, Long labExerciseId) {
        this.questionFullName=questionFullName;
        this.exerciseId=exerciseId;
    }
}
