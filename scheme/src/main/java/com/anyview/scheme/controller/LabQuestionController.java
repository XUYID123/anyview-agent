package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.constants.QuestionRedisConstants;
import com.anyview.dto.FileDto;
import com.anyview.dto.ResultDto;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.service.LabQuestionService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 实验题controller
 * @author fzw
 * @date 2022-05-10 14:58
 */

@Slf4j
@RestController
@RequestMapping("/labQuestion")
public class LabQuestionController {

    @Resource
    private LabQuestionService labQuestionService;

    @Resource
    private QuestionBankService questionBankService;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 根据题目id获取题目信息
     */
    @GetMapping("/get")
    public ResultDto<LabQuestionDto> getQuestionById(@RequestParam("id") Long id) {
        return ResultDto.buildSuccessData(labQuestionService.findLabQuestionDto(id));
    }

    /**
     * 根据题库id获取excel文件
     */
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
        labQuestionService.getLabQuestionExcelFromBankId(response.getOutputStream(), bankId);
    }

    /**
     * 从excel文件中获取题目对象
     * @param excel excel文件
     */
    @PostMapping("/getFromExcel")
    public ResultDto<LabQuestionDto> getLabQuestionFromExcel(@RequestParam("excel") MultipartFile excel,
                                                             Integer language) {
        return ResultDto.buildSuccessData(labQuestionService.getLabQuestionFromExcel(excel, language));
    }


    /**
     * 根据题库id获取实验题列表
     */
    @GetMapping(CommonOperation.LIST)
    public ResultDto<PageInfo<LabQuestionDto>> listLabQuestionsByBankId(
            @RequestParam("pageSize") Integer pageSize,
            @RequestParam("pageNumber") Integer pageNumber,
            Long bankId,
            @RequestParam Map<String, String> pageParams
    ) {
        Map<String, Object> params = new HashMap<>(10);
        params.put("user", SchemeApplicationHelper.getCurrentUserInfo());
        params.put("bankId", bankId);
        params.putAll(pageParams);
        return ResultDto.buildSuccessData(labQuestionService.findSimpleLabQuestionByPage(pageNumber, pageSize, params));
    }

    /**
     * 删除实验题
     * @param ids 题目id数组
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto<String> deleteQuestions(@RequestParam("ids") List<Long> ids) {
        Long deleteNum = labQuestionService.deleteAll(ids);
        return ResultDto.buildSuccessData("删除成功," + "共删除了" + deleteNum + "条数据");
    }


    /**
     * 添加或更新实验题
     * @param labQuestionDto 接收的实验题
     */
    @RequestMapping(value = CommonOperation.OPERATE, method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultDto insertQuestion(@RequestBody LabQuestionDto labQuestionDto) throws JsonProcessingException {
        try {
            Long labQuestionId = labQuestionDto.getId();
            labQuestionService.saveQuestion(labQuestionDto);
            if (Objects.nonNull(labQuestionId)) {
                //更新需要删除练习题缓存
                Set<String> keys = redisTemplate.<String,List>opsForHash().keys(QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE);
                keys.forEach(s -> {
                    if (s.startsWith(labQuestionId + "_")) {
                        redisTemplate.opsForHash().delete(QuestionRedisConstants.REDIS_LAB_PRACTICE_QUESTION_CACHE, s);
                    }
                });
                log.info("已删除实验题[" + labQuestionId + "]缓存");
            }
        } catch (RuntimeException e) {
            log.info("WARN", e);
            return ResultDto.buildImportantErrorMessage(e.getMessage());
        }

        return ResultDto.buildSuccessData("操作完毕");
    }

    /**
     * 在实验题中添加练习题
     * @return 添加练习题
     */
    @RequestMapping(value = "/operatePracticeQuestion", method = {RequestMethod.PUT})
    public ResultDto<Long> insertOrUpdatePracticeQuestionInLabQuestion(@RequestBody PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        Long practiceQuestionId = labQuestionService.insertOrUpdatePracticeQuestionInLabQuestion(practiceQuestionDto.getLabQuestionId(),practiceQuestionDto);
        return  ResultDto.buildSuccessData(practiceQuestionId);
    }

    /**
     * 添加题目进去作业表时，题目列表查询
     */
    @GetMapping("/homework" + CommonOperation.LIST)
    public ResultDto<PageInfo<LabQuestion>> list(
            Integer pageNumber,
            Integer pageSize,
            String sortPropertyName,
            String sortRule,
            String questionBankName,
            String schemeName,
            Long schemeId
    ) {
        Map<String, Object> params = new HashMap<>();
        params.put("user", SchemeApplicationHelper.getCurrentUserInfo());
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        params.put("questionBankName", questionBankName);
        params.put("schemeName", schemeName);
        params.put("schemeId", schemeId);
        return ResultDto.buildSuccessData(labQuestionService.findPageAnother(pageNumber, pageSize, params));
    }


    /**
     * 获取file对应的信息 名称 大小 以及对应的内容
     * @param language 编程语言
     */
    @PostMapping("/getFilesValue")
    public ResultDto<List<FileDto>> getFileValue(@RequestParam("language") Integer language,
                                                 @RequestParam("file") List<MultipartFile> files,
                                                 @RequestParam("lastUpdateDate") List<Date> lastUpdateDate) {
        List<FileDto> fileDtos = labQuestionService.getFileDtoFromFileAccordingToLanguage(files,lastUpdateDate,language);
        return ResultDto.buildSuccessData(fileDtos);
    }



}
