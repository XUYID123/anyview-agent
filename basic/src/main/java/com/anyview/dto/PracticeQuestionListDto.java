package com.anyview.dto;

import com.anyview.entity.PracticeContent;
import com.anyview.entity.PracticeQuestion;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Makonike
 * @date 2021-12-18 12:56
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionListDto {

    /** 练习题目 */
    private PracticeQuestion practiceQuestion;

    /** 练习内容 */
    private PracticeContent practiceContent;

    /** 选择题答案 */
    private List<Boolean> optionSolution;

    /** 选择题答案的json格式 */
    private String optionSolutionJson;

    /** 解析内容 */
    private String solutionContent;

    /** 冗余的题目类型 1单选 2表示多选 3表示填空 **/
    private Integer type;
}
