package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * 图形界面的dto
 * @author xql
 * @param <T>
 * @param <K>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VisualDto <T,K> {

    /** id */
    private T id;
    /** 名称 */
    private String name;
    /** [smallData, bigData]*/
    private List<K> data = new LinkedList<>();

    public VisualDto(T id, String name, K data1) {
        this(id, name, data1, null);
    }

    public VisualDto(T id, String name, K data1, K data2) {
        this.id = id;
        this.name = name;
        this.data = new ArrayList<>(2);
        this.data.add(data1);
        this.data.add(data2);
    }
}

