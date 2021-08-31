package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Question;
import com.anyview.entity.SchemeContentTable;
import com.anyview.exercise.service.QuestionService;
import com.anyview.exercise.service.SchemeContentTableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * @Author hwy
 * @Date 2021/4/10
 */

@RestController
@RequestMapping("/question")
public class QuestionController {

    @Autowired
    private SchemeContentTableService schemeContentTableService;
    @Autowired
    private QuestionService questionService;

    /**
     * 根据作业表获取所有题目实体
     * @param vId 作业表id
     * @return
     */
    @GetMapping("/list")
    public ResultDto<List<Question>> getQuestion(@RequestParam("vId") Long vId){
        List<Question> questionList = new ArrayList<>();
        List<SchemeContentTable> sctList = schemeContentTableService.getContentByvId(vId);
        for (SchemeContentTable sct : sctList) {
            questionList.add(questionService.getById(sct.getPid()));
        }
        //默认按题目名称升序排列
        questionList.sort(Comparator.comparing(Question::getName));
        return ResultDto.buildSuccessData(questionList);
    }

}
