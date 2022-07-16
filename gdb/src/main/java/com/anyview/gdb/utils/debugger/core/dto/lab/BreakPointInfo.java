package com.anyview.gdb.utils.debugger.core.dto.lab;

import com.anyview.gdb.utils.debugger.core.dto.codeData.PointChangeInfo;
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
public class BreakPointInfo {
    /** exercise ID */
    private Long labExerciseId;
    /**
     * 断点改变信息
     */
    private List<PointChangeInfo> pointInfo;
    //TODO: remove isTeacher
    private Boolean isTeacher;
}
