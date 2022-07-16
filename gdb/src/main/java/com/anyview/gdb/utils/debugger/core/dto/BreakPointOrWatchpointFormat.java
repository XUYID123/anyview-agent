package com.anyview.gdb.utils.debugger.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BreakPointOrWatchpointFormat {
    //多个断点、观察点以英文逗号分隔
    /** 增加的断点或观察点 */
    private String addPoints;
    /** 删除的断点或观察点 */
    private String delPoints;
    /** exercise ID */
    private Integer eID;
    //TODO: remove isTeacher
    private Boolean isTeacher;
}
