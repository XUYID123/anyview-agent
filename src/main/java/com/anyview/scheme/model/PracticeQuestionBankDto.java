package com.anyview.scheme.model;

import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionBank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 返回给前端的练习题库的dto
 * @author fzw
 * @date 2021-11-19 21:56
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionBankDto {

    private PracticeQuestionBank practiceQuestionBank;

    private List<PracticeQuestion> practiceQuestions;

    /** 公开的学校 */
    private List<String> publicSchools;
}
