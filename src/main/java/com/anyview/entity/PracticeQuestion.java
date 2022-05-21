package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.swing.text.AbstractDocument;
import java.util.List;

/**
 * 练习题
 * @author fzw
 * @date 2021-10-31 19:13
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PracticeQuestion extends MultiRoleControllable {

    private Long id;

    /** 难度 */
    private Integer difficulty;

    /** 题库简介 */
    private String remark;

    /** 题目编号 */
    private String name;

    /** 章节 */
    private String chapter;

    /** 题干内容 */
    private String questionStem;

    /** 选项json内容 */
    @Deprecated
    private List<List<ContentPart>> options;

    @JsonIgnore
    @Deprecated
    private String optionsJson;

    /** 题目类型 1单选 2表示多选 3表示填空 */
    private Integer type;

    /** 练习题库id */
    private Long bankId;

    /** 公开等级 */
    private Integer publicLevel;

    /** 选项 **/
    private List<OptionSelect> optionSelects;
}
