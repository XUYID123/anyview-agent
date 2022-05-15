package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.scheme.service.LabQuestionService;
import com.anyview.scheme.service.PracticeQuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 实验题controller
 * @author fzw
 * @date 2022-05-10 14:58
 */

@Slf4j
@RestController
@RequestMapping("/labQuestion")
public class LabQuestionController {

    @Autowired
    private LabQuestionService labQuestionService;

    /**
     * 传入zip获取实验题对象
     * @param zip zip文件
     */
    @PostMapping("/getFromZip")
    public ResultDto<LabQuestion> getQuestionFromExcel(@RequestParam("zip") MultipartFile zip,
                                                       Integer language) {
        return null;
    }


    /**
     * 删除实验题
     * @param ids 题目id数组
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto deleteQuestions(@RequestParam("ids") List<Long> ids) {
        Long deleteNum = labQuestionService.deleteAll(ids);
        return ResultDto.buildSuccessData("删除成功," + "共删除了" + deleteNum + "条数据");
    }



}
