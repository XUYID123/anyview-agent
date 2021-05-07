package com.anyview.exercise.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dto.ResultDto;
import com.anyview.exercise.service.ExerciseService;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


/**
 * @Author hwy
 * @Date 2021/4/10
 */

@RestController
@RequestMapping("/exercise")
public class ExerciseController {

    @Autowired
    private ExerciseService exerciseService;

    /**
     * 获取单道题答案
     * @param pId 题目id
     * @param vId 作业表id
     * @param sId 学生id
     * @return
     */
    @GetMapping("/getAnswer")
    public ResultDto<JSONObject> getAnswer(@RequestParam("pId")Long pId,
                                           @RequestParam("vId")Long vId,
                                           @RequestParam("sId")Long sId) throws DocumentException {
        JSONObject jsonObject = new JSONObject();
        //获取答案后解析XML字符串
        Document document = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, sId).getContent());
        Element root = document.getRootElement();
        jsonObject.put("answer", root.getText());
        return ResultDto.buildSuccessData(jsonObject);
    }

}
