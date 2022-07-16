package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 存储一个文件中的一行
 * @Author hwy
 * @Date 2021/4/8
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LineText {

    /** 在文件中的行号 */
    private int line;

    /** 该行的文本内容，注意需要存入换行符 */
    private String text;

}
