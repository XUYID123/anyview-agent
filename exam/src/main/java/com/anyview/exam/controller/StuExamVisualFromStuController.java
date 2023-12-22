package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.exam.dto.StuExamVisual;
import com.anyview.exam.dto.StuExamVisualFromStuDto;
import com.anyview.exam.dto.VisualResult;
import com.anyview.exam.exception.ExamControllerLog;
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
public class StuExamVisualFromStuController {

    @Resource
    private StuExamVisualFromStuService stuExamVisualFromStuService;

    @PostMapping("/student")
    //@ExamControllerLog(description = "根据测验id和班级获取所有信息")
    public ResultDto fromStudent(@RequestBody List<StuExamVisual> stuExamVisualList){
        System.out.println(stuExamVisualList);

        List<VisualResult> visualResultList = new ArrayList<>();
        for (int i = 0; i < stuExamVisualList.size(); i++) {
            StuExamVisual stuExamVisual = stuExamVisualList.get(i);
            if (stuExamVisual.getClassIds()==null||stuExamVisual.getClassIds().size()==0)
                return ResultDto.buildImportantErrorMessage("没有班级的数据输入");
            VisualResult visualData = stuExamVisualFromStuService.getVisualData(stuExamVisual);
            visualData.setClassIds(stuExamVisual.getClassIds());
            visualData.setExamId(stuExamVisual.getExamId());
            visualResultList.add(visualData);
        }

        return ResultDto.buildSuccessData(visualResultList);

    }


    @PostMapping("/test")
    public ResultDto test(@RequestBody StuExamVisual stuExamVisualList1){
        System.out.println(stuExamVisualList1);

        return ResultDto.buildSuccessData(stuExamVisualList1);

    }
}
