package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.exam.dto.StuExamVisual;
import com.anyview.exam.dto.StuExamVisualFromStuDto;
import com.anyview.exam.dto.VisualResult;
import com.anyview.exam.service.StuExamVisualFromStuService;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * @author: lintao
 * @date: 2023/12/4 16:17
 * @description:
 */
@RestController
@RequestMapping("/stuExamVisual")
public class stuExamVisualFromStuController {

    @Resource
    private StuExamVisualFromStuService stuExamVisualFromStuService;

    @PostMapping("/student")
    public ResultDto fromStudent(@Param("VisualList")List<StuExamVisual> stuExamVisualList){
        List<VisualResult> visualResultList = new ArrayList<>();
        for (int i = 0; i < stuExamVisualList.size(); i++) {
            StuExamVisual stuExamVisual = stuExamVisualList.get(i);
            VisualResult visualData = stuExamVisualFromStuService.getVisualData(stuExamVisual);
            visualData.setClassIds(stuExamVisual.getClasses());
            visualData.setExamId(stuExamVisual.getExamId());
            visualResultList.add(visualData);
        }
        return ResultDto.buildSuccessData(visualResultList);

    }


}
