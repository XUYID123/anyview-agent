package com.anyview.dto;

import com.anyview.entity.PracticeQuestionExercise;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 学生提交练习dto
 * @author Makonike
 * @date 2021-11-23 11:24
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PracticeQuestionExerciseDto {

    private List<PracticeQuestionExercise> practiceQuestionExercises;

    private Long practiceId;
}
