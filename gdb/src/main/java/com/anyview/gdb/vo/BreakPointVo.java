package com.anyview.gdb.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ojj
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BreakPointVo {
    /**
     * 断点信息
     * 格式示例 json {1,2,3}
     */
    private String breakPoints;

    /** 相对路径 **/
    private String path;
}
