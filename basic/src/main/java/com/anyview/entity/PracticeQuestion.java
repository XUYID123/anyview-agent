package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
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
    private String remark;

    /** 题目编号 */
    private String name;

    /** 题号 */
    private Integer num;

    /** 章节 */
    private Integer chapter;

    /** 题干内容 */
    private String questionStem;

    /** 题目类型 1单选 2表示多选 3表示填空 4编程填坑-不用计算相似度 5编程填坑 */
    private Integer type;

    /** 练习题库id */
    private Long bankId;

    /** 公开等级 */
    private Integer publicLevel;

    /** 选项 **/
    private List<OptionSelect> optionSelects;

    /**
     * 接收知识点的名字和编号 用于写入excel
     */
    private String numberAndNameOfKnowledgePoints;

    /** 是否可以上传附件 0-否 1-是 **/
    private Integer canSubmitArchive;

    /** 在实验题中的顺序 */
    private Integer order;

}
