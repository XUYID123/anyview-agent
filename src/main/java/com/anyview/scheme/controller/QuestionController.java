package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.FileDto;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.InsertAndUpdateQuestionInfo;
import com.anyview.scheme.model.dto.QuestionListDto;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 单个题目的管理
 * @author cjf lrd fzw
 */

@Slf4j
@RestController
@RequestMapping("/question")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    @Autowired
    private QuestionBankService questionBankService;

    /**
     * 根据题目id获取题目信息
     */
    @GetMapping("/get")
    public ResultDto<Question> getQuestionById(@RequestParam("id") Long id) {
        return ResultDto.buildSuccessData(questionService.find(id));
    }

    /**
     * 根据题库id获取excel文件
     */
    @GetMapping("/download/{bankId}")
    public void download(@PathVariable("bankId")Long bankId,
                         HttpServletResponse response) throws IOException {
        QuestionBank questionBank = questionBankService.find(bankId);
        String fileName = questionBank.getName() +
                new SimpleDateFormat("yyyyMMddHHmmss").format(questionBank.getUpdatedDate());

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String finalFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + finalFileName + ".xlsx");
        questionService.getQuestionExcelFromBankId(response.getOutputStream(),bankId);
    }

    /**
     * 添加或更新题目
     * @param info 接收题目
     */
    @RequestMapping(value = CommonOperation.OPERATE, method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultDto insertQuestion(@RequestBody InsertAndUpdateQuestionInfo info) {
        try {
            if (info.getSchoolIds() == null) {
                info.setSchoolIds(new LinkedList<>());
            }
            questionService.saveQuestion(info.getSchoolIds(), SchemeApplicationHelper.getCurrentUserInfo()
                , info.getFiles(), info.getQuestion());
        } catch (RuntimeException e) {
            log.info("WARN", e);
            return ResultDto.buildImportantErrorMessage(e.getMessage());
        }

        return ResultDto.buildSuccessData("操作完毕");
    }

    /**
     * 删除题目
     * @param ids 题目id数组
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto deleteQuestions(@RequestParam("ids") List<Long> ids) {
        Long deleteNum = questionService.deleteAll(ids);
        return ResultDto.buildSuccessData("删除成功," + "共删除了" + deleteNum + "条数据");
    }

    /**
     * 不必须的字段放在参数列表中用于体现其作用，但是通过pageParams来进行对信息的整合获取
     */
    @GetMapping(CommonOperation.LIST)
    public ResultDto<PageInfo<Question>> listQuestionsByBankId(
            @RequestParam("pageSize") Integer pageSize,
            @RequestParam("pageNumber") Integer pageNumber,
            Long bankId,
            String sortPropertyName,
            String sortRule,
            String name,
            @RequestParam Map<String, String> pageParams
    ) {
        Map<String, Object> params = new HashMap<>(10);
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

        params.put("user", userInfo);
        params.put("bankId", bankId);
        params.putAll(pageParams);
        return ResultDto.buildSuccessData(questionService.findByPage(pageNumber, pageSize, params));
    }

    /**
     * 从excel文件中获取题目对象
     * @param excel excel文件
     */
    @PostMapping("/getFromExcel")
    public ResultDto<Question> getQuestionFromExcel(@RequestParam("excel") MultipartFile excel,
                                                    Integer language) {
        return ResultDto.buildSuccessData(questionService.getQuestionFromExcel(excel, language));
    }

    /**
     * 获取file对应的信息 名称 大小 以及对应的内容
     * @param language 编程语言
     */
    @PostMapping("/getFilesValue")
    public ResultDto<List<FileDto>> getFileValue(@RequestParam("language") Integer language,
                                                 @RequestParam("file") List<MultipartFile> files,
                                                 @RequestParam("lastUpdateDate") List<Date> lastUpdateDate) {

        //文件数组判断
        if (files.size() == 0) {
            return ResultDto.buildSimpleErrorMessage("文件内容长度为空");
        }
        List<FileDto> fileDtos = new LinkedList<>();
        for (int i = 0; i < files.size(); i++) {
            fileDtos.add(questionService.getFileDtoFromFileAccordingToLanguage(
                            files.get(i),
                            lastUpdateDate.get(i),
                            language));
        }
        return ResultDto.buildSuccessData(fileDtos);
    }

    /**
     * 查询某张作业表的题目，接口分类在schemeContent上才对
     */
    @GetMapping("/homework" + CommonOperation.LIST + "FromScheme")
    public ResultDto<?> listBySchemeId(
            @RequestParam("schemeId") Long schemeId,
            String questionName,
            String sortPropertyName,
            String sortRule,
            @RequestParam("pageNumber") Integer pageNumber,
            @RequestParam("pageSize") Integer pageSize
    ) {
        Map<String, Object> params = new HashMap<>();
        //作业表id
        params.put("schemeId", schemeId);
        //搜索框参数
        params.put("questionName", questionName);
        //排序参数
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);

        return ResultDto.buildSuccessData(questionService.findByVIDAndPname(pageNumber, pageSize, params));
    }

    /**
     * 添加题目进去作业表时，题目列表查询
     */
    @GetMapping("/homework" + CommonOperation.LIST)
    public ResultDto<PageInfo<Question>> list(
            Integer pageNumber,
            Integer pageSize,
            String sortPropertyName,
            String sortRule,
            String questionBankName,
            String schemeName,
            Long schemeId
    ) {
        Map<String, Object> params = new HashMap<>();
        //获取当前用户信息
        UserInfo user = SchemeApplicationHelper.getCurrentUserInfo();
        params.put("user", user);
        // 搜索框参数
        params.put("questionBankName", questionBankName);
        params.put("schemeName", schemeName);
        // 排序参数
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        //作业表id
        if (questionBankName != null && !"".equals(questionBankName)) {
            params.put("schemeId", schemeId);
        }
        return ResultDto.buildSuccessData(questionService.findPageAnother(pageNumber, pageSize, params));
    }

    /**
     * 获取某个知识点所关联的题目的列表
     */
    @GetMapping("/listByKnowledgePoint")
    public ResultDto<List<QuestionListDto>> listByKnowledgePoint(Long knowledgePointId) {
        List<QuestionListDto> questions = questionService.listByKnowledgePoint(knowledgePointId);
        return ResultDto.buildSuccessData(questions);
    }
}
