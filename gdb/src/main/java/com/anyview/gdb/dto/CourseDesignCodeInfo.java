package com.anyview.gdb.dto;

import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author 王子晴
 * @create 2023-10-23-17:18
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CourseDesignCodeInfo {

    /**
     * courseDesign做题数据id
     */
    Long courseDesignExerciseId;

    /**
     * 代码信息
     */
    List<CodingFileInfoNew> codeInfo;

}
