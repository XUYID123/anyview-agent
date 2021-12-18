package com.anyview.dto;

import com.anyview.entity.PracticeContent;
import com.anyview.entity.PracticeQuestion;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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

}
