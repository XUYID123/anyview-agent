package com.anyview.gdb.dto;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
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
    List<CodingFileInfo> codeInfo;
}
