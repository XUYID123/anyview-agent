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
public class PracticeQuestionBankDto extends PracticeQuestionBank {

    private Long id;

    private String name;

    /** 所属课程Id */
    private Long courseId;

    private String courseName;

    /** 是否可写 */
    private Boolean isWritable;

    /** 所属学校id */
    private Long schoolId;

    /** 公开级别 */
    private Integer publicLevel;

    /** 题库包含的题目数量 */
    private Integer questionCount;

    private List<PracticeQuestion> practiceQuestions;

    /** 公开的学校 */
    private List<String> publicSchools;
}
