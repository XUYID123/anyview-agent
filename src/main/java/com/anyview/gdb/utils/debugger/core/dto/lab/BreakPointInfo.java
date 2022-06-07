package com.anyview.gdb.utils.debugger.core.dto.lab;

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
    /**
     * 多个断点、观察点以英文逗号分隔
     */
    List<FileBreakPointInfo> fileBreakPointInfoList;
    /**
     * labExerciseId
     */
    private Integer labExerciseId;
    //TODO: remove isTeacher
    private Boolean isTeacher;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    static class FileBreakPointInfo{
        /**
         * 文件路径
         */
        private String path;
        /** 增加的断点或观察点 */
        private String addPoints;
        /** 删除的断点或观察点 */
        private String delPoints;
    }
}
