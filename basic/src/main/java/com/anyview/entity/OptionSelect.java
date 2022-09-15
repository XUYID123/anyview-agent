package com.anyview.entity;

import com.anyview.entity.base.Recoverable;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
public class OptionSelect extends Recoverable {

    private Long id;

    private Long practiceQuestionId;

    /** 选项顺序 **/
    private Integer order;

    /** 选项内容html **/
    private String content;

    @JsonIgnore
    private Integer enabled;

}
