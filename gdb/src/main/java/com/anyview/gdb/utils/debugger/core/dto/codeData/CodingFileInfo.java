package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotNull;

/**
 * 编程单文件信息
 * @author ojj
 * @date 2022/4/27
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodingFileInfo {

    private Integer id;

    /**
     * 文件名
     */
    @NotNull(message = "文件名不能为空")
    private String path;
    /**
     * 代码内容
     */
    private String codeContent;
    /**
     * 断点信息
     */
    private String breakPoints;
}
