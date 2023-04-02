package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.ListPracticeQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.pagehelper.PageInfo;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Map;

/**
 * 练习题管理
 * @author fzw
 * @date 2021-11-05 20:20
 */

@RestController
@RequestMapping("/practiceQuestion")
public class PracticeQuestionController {

    @Resource
    private PracticeQuestionService practiceQuestionService;

    @Resource
    private QuestionBankService questionBankService;

    /**
     * 根据id获取单个练习题
     * 含有详细信息包括
     */
    @GetMapping("/get")
    public ResultDto<PracticeQuestionDto> getPracticeQuestionById(@RequestParam(value = "id", defaultValue = "1") Long id) throws JsonProcessingException {
        return ResultDto.buildSuccessData(practiceQuestionService.findPracticeQuestionDto(id));
    }

    @GetMapping("/download/{bankId}")
    public void download(@PathVariable("bankId") Long bankId,
                         HttpServletResponse response) throws IOException {
        QuestionBank questionBank = questionBankService.find(bankId);
        String fileName = questionBank.getName() +
                new SimpleDateFormat("yyyyMMddHHmmss").format(questionBank.getUpdatedDate());

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String finalFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + finalFileName + ".xlsx");
        practiceQuestionService.getPracticeQuestionExcelFromBankId(response.getOutputStream(), bankId);
    }

    /**
     * 添加或更新题目
     * 题库中的
     */
    @RequestMapping(value = CommonOperation.OPERATE, method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultDto<?> updateOrInsertPracticeQuestion(@RequestBody PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        return practiceQuestionService.updateOrInsert(practiceQuestionDto);
    }

    /**
     * 教师立即添加一个练习题
     */
    @PostMapping("/instantlyAdd")
    public ResultDto<?> instantlyAddPracticeQuestion(@RequestBody PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        return ResultDto.buildSuccessData(practiceQuestionService.instantlyAdd(practiceQuestionDto));
    }

    /**
     * 在练习中修改练习题，只修改副本
     * 注：会影响学生作业
     */
    @PostMapping("/updateInPractice")
    public ResultDto<Long> updatePracticeQuestionInPractice(@RequestBody PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        return ResultDto.buildSuccessData(practiceQuestionService.updateInPractice(practiceQuestionDto));
    }

    /**
     * 删除题目
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto<?> deletePracticeQuestions(Long[] ids) {
        String message = practiceQuestionService.deletes(Arrays.asList(ids));
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 获取多个练习题
     * 作为列表的练习题，不含有答案等信息
     */
    @GetMapping(CommonOperation.LIST)
    public ResultDto<PageInfo<PracticeQuestionDto>> listPracticeQuestion(
            Integer pageSize,
            Integer pageNumber,
            ListPracticeQuestionDto listPracticeQuestionDto
            ){
        Map<String, Object> params = listPracticeQuestionDto.toMap();
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        params.put("user", userInfo);
        return ResultDto.buildSuccessData(practiceQuestionService.findSimplePracticeQuestionByPage(pageNumber,pageSize,params));
    }

    @GetMapping("listByUser")
    public ResultDto<?> getByUserId() {
        return ResultDto.buildSuccessData(practiceQuestionService.findByUser());
    }
}


