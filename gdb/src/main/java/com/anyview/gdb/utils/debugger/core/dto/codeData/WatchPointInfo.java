package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 观察点信息
 * @author ojj
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class WatchPointInfo {
    /**
     * 增加的观察点
     */
    private String addPoints;
    /**
     * 删除的观察点
     */
    private String delPoints;
    /**
     * labExerciseId
     */
    private Long labExerciseId;
    /**
     * 是否为教师身份
     */
    private boolean isTeacher;
}
