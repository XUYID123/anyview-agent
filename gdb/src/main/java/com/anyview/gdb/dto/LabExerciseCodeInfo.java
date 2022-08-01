package com.anyview.gdb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ojj
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabExerciseCodeInfo {

    /**
     * lab做题数据id
     */
    Long labExerciseId;

    /**
     * 代码信息
     */
    List<CodeInfo> codeInfo;
}
