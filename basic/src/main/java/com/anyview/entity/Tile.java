package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 记录一篇文档相对另一篇文档相识字符出现的位置
 * @Author hwy
 * @Date 2021/4/8
 */

@Data
@AllArgsConstructor
public class Tile {

    /** 开始位置 */
    private int startTokenIndex;

    /** 结束位置 */
    private int endTokenIndex;

    public int getLength() {
        return endTokenIndex - startTokenIndex + 1;
    }

}
