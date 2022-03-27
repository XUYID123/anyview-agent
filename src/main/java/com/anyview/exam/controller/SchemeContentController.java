package com.anyview.exam.controller;

import com.anyview.dto.ResultDto;
import com.anyview.dto.WorktableQuestion;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.QuestionService;
import com.anyview.exam.service.SchemeContentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author CZM
 * @date 2020/12/5
 */
@RestController
@RequestMapping("/schemeContent")
public class SchemeContentController {

    @Autowired
    SchemeContentService schemeContentService;

    @Autowired
    QuestionService questionService;

    /**
     * @param vId 题目表id
     * @return    题目表列表
     */
    @GetMapping("/list/{vId}")
    @ExamControllerLog(description = "根据作业表id获取题目列表")
    public ResultDto<List<WorktableQuestion>> list(@PathVariable("vId") Long vId) {
        return ResultDto.buildSuccessData(questionService.findByWorkingTableVid(vId));
    }
}
