package com.anyview.exercise.service;

import com.anyview.dto.ResultDto;
import org.springframework.stereotype.Service;

/**
 * @author: lintao
 * @date: 2024/1/18 14:20
 * @description:
 */

public interface ExerciseVersionService {

    public ResultDto getExerciseVersionList(Integer vid,Integer pid,Integer cid,Integer sid);

}
