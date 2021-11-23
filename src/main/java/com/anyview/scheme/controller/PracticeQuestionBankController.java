package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.PracticeQuestionBank;
import com.anyview.scheme.model.ListPracticeQuestionBankDto;
import com.anyview.scheme.model.PracticeQuestionBankDto;
import com.anyview.scheme.model.PracticeQuestionDto;
import com.anyview.scheme.service.PracticeQuestionBankService;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;


/**
 * 系统练习题库的controller
 * @author fzw
 * @date 2021-11-14 20:49
 */

@RestController
@RequestMapping("/practiceQuestionBank")
public class PracticeQuestionBankController {


    @Autowired
    private PracticeQuestionBankService practiceQuestionBankService;

    /**
     * 获取练习题库
     * 获取到的是简单的练习题题库
     * @param listPracticeQuestionBankDto 查询所需要传递的种种参数
     */
    @GetMapping(CommonOperation.LIST)
    public ResultDto<PageInfo<PracticeQuestionBank>> listQuestionBank(
            Integer pageSize,
            Integer pageNumber,
            ListPracticeQuestionBankDto listPracticeQuestionBankDto
    ) {
        return ResultDto.buildSuccessData(practiceQuestionBankService.findByPage(pageNumber,pageSize,  listPracticeQuestionBankDto.toMap()));
    }

    /**
     * 根据练习题库id来获取详细练习题
     * 包含题库下的题目列表
     */
    @GetMapping("/get/{id}")
    public ResultDto<PracticeQuestionBankDto> get(@PathVariable("id") Long id) {
        return ResultDto.buildSuccessData(practiceQuestionBankService.get(id));
    }

    /**
     * 删除练习题题库
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto deleteQuestionBanks(@RequestParam("ids") List<Long> ids) {
        String message = practiceQuestionBankService.deletes(ids);
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 添加或更新练习题库
     * @param schoolIds 如果公开等级为学校的话，对这些id所对应的学校公开
     */
    @RequestMapping(value = CommonOperation.OPERATE, method = {RequestMethod.PUT, RequestMethod.POST})
    public ResultDto insertQuestionBank(
            PracticeQuestionBank practiceQuestionBank,
            @RequestParam("schoolIds") List<Long> schoolIds) {
        String message = practiceQuestionBankService.updateOrInsert(practiceQuestionBank, schoolIds);
        return ResultDto.buildSuccessMessage(message);
    }


}
