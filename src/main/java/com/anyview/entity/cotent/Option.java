package com.anyview.entity.cotent;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 选项类
 * @author fzw
 * @date 2021-11-08 22:12
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Option {

    private Integer isCorrect;

    private List<ContentPart> content;
}
