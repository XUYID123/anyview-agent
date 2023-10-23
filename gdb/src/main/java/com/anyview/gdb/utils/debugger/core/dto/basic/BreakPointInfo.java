package com.anyview.gdb.utils.debugger.core.dto.basic;

import com.anyview.gdb.utils.debugger.core.dto.codeData.PointChangeInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author ojj
 * @Modified wzq
 * @Modified time 20231023
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BreakPointInfo {
    /** exercise ID */
    private Long exerciseId;
    /**
     * 断点改变信息
     */
    private List<PointChangeInfo> pointInfo;
    //TODO: remove isTeacher
    private Boolean isTeacher;
}
