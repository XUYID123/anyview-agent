package com.anyview.entity;

import com.anyview.entity.base.Recoverable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 选项
 * @author Makonike
 * @date 2022-05-01 20:24
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OptionSelect extends Recoverable {

    private Long id;

    private Long questionId;

    /** 选项顺序 **/
    private Integer order;

    /** 选项内容 实现文字+图片更灵活 **/
    private List<ContentPart> content;

    /** 选项内容json **/
    private String contentJson;

    /** 选项索引内容 **/
    private List<ContentPart> index;

    /** 选项索引内容json **/
    private String indexJson;
}
