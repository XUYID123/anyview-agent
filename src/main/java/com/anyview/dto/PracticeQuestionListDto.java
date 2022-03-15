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

    /** 解析内容 */
    private String solutionContent;

    /** 对应班级名，冗余 **/
    private String courseName;
}
