package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Question;
import com.anyview.entity.SchemeContentTable;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.service.QuestionService;
import com.anyview.exercise.service.SchemeContentTableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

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
    @Autowired
    private ExerciseService exerciseService;

    /**
     * 根据作业表获取题目实体
     * @param vId 作业表id
     * @param sIds 学生id数组
     * @return
     */
    @GetMapping("/list")
    public ResultDto<List<Question>> getQuestion(@RequestParam("vId") Long vId,
                                                 @RequestParam("sId") Long[] sIds){
        List<Question> questionList = new ArrayList<>();
        List<SchemeContentTable> sctList = schemeContentTableService.getContentByvId(vId);
        for (int i=0; i<sIds.length; i++){
            List<Question> list = new ArrayList<>();
            for (SchemeContentTable sct : sctList) {
                Long pId = sct.getPid();
                //只获取存在首次通过答案的题目
                String fpc = exerciseService.getExercise(pId, vId, sIds[i]).getFirstPastCode();
                if (fpc!=null && !fpc.isEmpty()){
                    list.add(questionService.getById(pId));
                }
            }
            if (i == 0){
                //初始化questionList
                questionList = list;
            }else {
                //取交集
                questionList.retainAll(list);
            }
        }
        //默认按题目名称升序排列
        questionList.sort(Comparator.comparing(Question::getName));
        return ResultDto.buildSuccessData(questionList);
    }

}
