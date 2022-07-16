package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 存储一个文件中一行的语法结果
 * @Author hwy
 * @Date 2021/4/8
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LineGrammar implements Cloneable {

    /** 在文件中的行号 */
    private int line;

    /** 该行的文法结果 */
    private String content;

    @Override
    public Object clone() {
        LineGrammar o = null;
        try {
            //Object中的clone()识别出要复制的是哪一个对象
            o = (LineGrammar) super.clone();
        } catch (CloneNotSupportedException e) {
            e.printStackTrace();
        }
        return o;
    }

}
