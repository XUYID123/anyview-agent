package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.exam.dto.StuExamVisualFromStuDto;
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
    public ResultDto fromStudent( @RequestParam Integer[] cids ,
                                 @RequestParam Integer courseId){
        if (cids==null || cids.length==0){
            return  ResultDto.buildSimpleErrorMessage("没有班级的输入");
        }
        List<StuExamVisualFromStuDto> listStuExamVisualFromStu =
                stuExamVisualFromStuService.getListStuExamVisualFromStu(cids, courseId);
        return  ResultDto.buildSuccessData(listStuExamVisualFromStu);
    }


}
