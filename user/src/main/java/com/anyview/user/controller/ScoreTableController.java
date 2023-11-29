package com.anyview.user.controller;

import com.anyview.dto.ResultDto;
import com.anyview.user.dto.SaveScoreTableTask;
import com.anyview.user.init.SaveCodeScore;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * 初始化scoreTable
 * @author hjq
 * @date 2023/4/3 18:15
 */
@RestController
@RequestMapping("/scoreTable")
public class ScoreTableController {

    /**
     * 根据学生id初始化scoreTable
     * @param studentId 学生id
     * @return 报告
     */
    @RequestMapping("/student/{studentId}")
    public ResultDto<?> reloadStudentScoreTable(@PathVariable Long studentId) {
//        SaveScoreTableTask task = new SaveScoreTableTask();
//        task.reloadOneStudentScoreTableByAsync(studentId);
        SaveCodeScore saveCodeScore = new SaveCodeScore();
        saveCodeScore.reloadOneStudentScore(studentId);
        return ResultDto.buildSuccessResult();
    }

    /**
     * 根据班级id初始化scoreTable
     * @param classId 班级id
     * @return 报告
     */
    @RequestMapping("/class/{classId}")
    public ResultDto<?> reloadClassScoreTable(@PathVariable Long classId) {
//        SaveScoreTableTask task = new SaveScoreTableTask();
//        task.reloadOneClassScoreTableByAsync(classId);
        SaveCodeScore saveCodeScore = new SaveCodeScore();
        saveCodeScore.reloadOneClassScore(classId);
        return ResultDto.buildSuccessResult();
    }
}
