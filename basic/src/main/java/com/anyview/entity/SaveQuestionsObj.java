package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SaveQuestionsObj {

    /** 更新题目的数量 */
    Integer updateNum;

    /** 更新的题目 */
    List<Question> updateQuestionList;
}
