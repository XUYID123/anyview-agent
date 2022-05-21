package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 选项
 * @author Makonike
 * @date 2022-05-01 20:24
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OptionSelect {

    private Long id;

    private Long questionId;

    /** 选项顺序 **/
    private Integer order;

    /** 选项内容 **/
    private ContentPart content;

    /** 选项内容json **/
    private String contentJson;

    /** 选项索引内容 **/
    private ContentPart index;

    /** 选项索引内容json **/
    private String indexJson;

    private Integer enabled;
}
