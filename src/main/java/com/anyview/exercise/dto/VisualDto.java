package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
}

