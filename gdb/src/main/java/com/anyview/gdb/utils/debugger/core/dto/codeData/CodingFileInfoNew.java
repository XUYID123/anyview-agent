package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotNull;

/**
 * 编程单文件信息（新，新增是否可以删除字段）
 * @author navie
 * @create 2024-05-17-13:57
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodingFileInfoNew {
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
    /**
     * 是否可删（1可删，0不可删）
     */
    private Integer canDel;
}
