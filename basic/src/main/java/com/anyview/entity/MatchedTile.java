package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 代表一对匹配的字符
 * @Author hwy
 * @Date 2021/4/8
 */

@Data
@AllArgsConstructor
public class MatchedTile {

    private Tile tileA;

    private Tile tileB;

    /** 编号 */
    private int id;

    public int getLength() {
        return this.size();
    }

    public int size() {
        return tileA.getLength();
    }

}
