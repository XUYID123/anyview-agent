package com.anyview.exam.controller;

import com.anyview.constants.OperateMessage;
import com.anyview.dto.ResultDto;
import com.anyview.entity.ScoreTable;
import com.anyview.exam.service.ScoreTableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/21
 */
@RestController
@RequestMapping("/score")
public class ScoreController {

    @Autowired
    ScoreTableService scoreTableService;

    /**
     * 更新学生成绩
     * @param studentId
     * @param vId
     * @param classId
     * @param score
     * @return
     */
    @PutMapping("/operate")
    public ResultDto updateScore(@RequestParam Long studentId, @RequestParam Long vId, @RequestParam Long classId, @RequestParam Float score) {
        ScoreTable scoreTable = new ScoreTable();
        scoreTable.setSid(studentId);
        scoreTable.setVid(vId);
        scoreTable.setCid(classId);
        scoreTable.setScore(score);
        List<ScoreTable> entity = scoreTableService.findListByEntity(scoreTable);
        if (0 == entity.size()) {
//            return ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
            scoreTableService.insert(scoreTable);
        } else {
            scoreTable.setId(entity.get(0).getId());
            scoreTableService.update(scoreTable);
        }
        return  ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS);
    }

}
