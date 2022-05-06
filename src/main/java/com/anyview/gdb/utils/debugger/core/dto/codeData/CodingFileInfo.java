package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 编程单文件信息
 * @author ojj
 * @date 2022/4/27
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodingFileInfo {

    /**
     * 文件名
     */
    private String fileName;
    /**
     * 代码内容
     */
    private String codeContent;

    /**
     * 断点信息
     */
    private String breakPoints;
}
