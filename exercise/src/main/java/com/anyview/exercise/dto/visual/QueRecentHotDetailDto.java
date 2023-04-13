package com.anyview.exercise.dto.visual;

import com.anyview.entity.Question;
import lombok.AllArgsConstructor;

import java.util.List;

public class QueRecentHotDetailDto {

    @AllArgsConstructor
    static class QuestionHotInfo{
        private Question question;

        private Long count;
    }

    private List<QuestionHotInfo> mostCompleteQuestion;

    private List<QuestionHotInfo> leastCompleteQuestion;

    private List<QuestionHotInfo> mostCompileQuestion;

    private List<QuestionHotInfo> mostRunQuestion;

    private List<QuestionHotInfo> mostDebugQuestion;

    private List<QuestionHotInfo> mostErrorDataQuestion;

}
