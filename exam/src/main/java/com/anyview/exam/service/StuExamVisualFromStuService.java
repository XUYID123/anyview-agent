package com.anyview.exam.service;

import com.anyview.exam.dto.StuExamVisual;
import com.anyview.exam.dto.StuExamVisualFromStuDto;
import com.anyview.exam.dto.VisualResult;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author: lintao
 * @date: 2023/12/4 16:10
 * @description:
 */

public interface StuExamVisualFromStuService {


    public VisualResult getVisualData(@Param("stuExamVisual")StuExamVisual stuExamVisual);

}
