package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.exercise.service.ExerciseVersionService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author: lintao
 * @date: 2024/1/18 14:15
 * @description:
 */
@RestController
@RequestMapping("/exerciseVersion")
public class ExerciseVersionController {

  @Resource
  private ExerciseVersionService exerciseVersionService;


    @RequestMapping(method = RequestMethod.GET,value = "/getExerciseVersionList")
    public ResultDto getExerciseVersionList(@RequestParam(value = "cid" ,required = false) Integer cid,
                                            @RequestParam(value = "pid" ,required = false) Integer pid,
                                            @RequestParam(value = "vid" ,required = false) Integer vid,
                                            @RequestParam(value = "sid" ,required = false) Integer sid){
       return exerciseVersionService.getExerciseVersionList(vid,pid,cid,sid);
    }


}
