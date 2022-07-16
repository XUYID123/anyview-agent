package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 断点改变信息
 * @author ojj
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PointChangeInfo {
    /**
     * 文件名
     */
    private String path;
    //多个断点、观察点以英文逗号分隔
    /**
     * 增加的断点信息
     */
    private String addPoints;
    /**
     * 删除的断点信息
     */
    private String delPoints;
}
