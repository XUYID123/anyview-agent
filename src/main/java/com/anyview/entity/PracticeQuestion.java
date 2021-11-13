package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import com.anyview.entity.cotent.ContentPart;
import com.anyview.entity.cotent.Option;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private String subject;

    /** 题目编号 */
    private String number;

    private Long chapterId;

    /** 题干内容 */
    private List<ContentPart> questionStem;

    private String questionStemJson;

    /** 选项json内容 */
    private List<Option> options;

    private String optionsJson;

    /** 题目类型 1单选 2表示多选 3表示填空 */
    private Integer type;

    /** 练习题库id */
    private Long practiceQuestionBankId;

    /** 公开等级 */
    private Integer publicLevel;

    /** 练习题答案 */
    private PracticeQuestionSolution solution;

}
