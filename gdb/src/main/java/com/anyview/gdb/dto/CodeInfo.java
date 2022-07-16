package com.anyview.gdb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ojj
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CodeInfo {

    /**
     * 文件名
     */
    String fileName;

    /**
     * 代码内容
     */
    String codeContent;

    /**
     * 断点信息
     */
    String breakPoint;

}

