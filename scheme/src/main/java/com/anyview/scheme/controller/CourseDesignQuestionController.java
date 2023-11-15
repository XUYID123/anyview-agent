package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.FileDto;
import com.anyview.dto.ResultDto;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.service.CourseDesignQuestionService;
import com.anyview.scheme.util.QuestionUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author cjm
 * @date 2023-10-17
 */
@Slf4j
@RestController
@RequestMapping("/courseDesignQuestion")
public class CourseDesignQuestionController {

    @Resource
    private CourseDesignQuestionService courseDesignQuestionService;

    @Resource
    private QuestionUtil questionUtil;

    /**
     * 从excel文件中获取题目对象
     * @param excel excel文件
     * @param language excel文件中的语言
     */
    @PostMapping("/getFromExcel")
    public ResultDto<CourseDesignQuestionDto> getCourseDesignQuestionFromExcel(@RequestParam("excel") MultipartFile excel,
                                                                           Integer language) {
        return ResultDto.buildSuccessData(courseDesignQuestionService.getCourseDesignQuestionFromExcel(excel, language));
    }

    /**
     * 根据题目id获取题目信息
     * @param id 课程设计题id
     */
    @GetMapping("/get")
    public ResultDto<CourseDesignQuestionDto> getCourseDesignQuestionById(@RequestParam("id") Long id) {
        return ResultDto.buildSuccessData(courseDesignQuestionService.findCourseDesignQuestionDto(id));
    }

    /**
     * 添加或更新课程设计题
     * @param courseDesignQuestionDto 要添加或更新的课程设计题
     */
    @RequestMapping(value = CommonOperation.OPERATE, method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultDto insertCourseDesignQuestion(@RequestBody CourseDesignQuestionDto courseDesignQuestionDto) {
        // 保存课程设计题
        courseDesignQuestionService.saveQuestion(courseDesignQuestionDto);
        return ResultDto.buildSuccessData("操作完毕");
    }

    /**
     * 删除课程设计题
     * @param ids 要删除的题目id集合
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto<String> deleteCourseDesignQuestion(@RequestParam("ids") List<Long> ids) {
        Long deletedNum = courseDesignQuestionService.deleteAll(ids);
        return ResultDto.buildSuccessData("删除成功," + "共删除了" + deletedNum + "条数据");
    }

    /**
     * 打开作业表添加题目时对题目列表查询
     */
    @GetMapping("/homework" + CommonOperation.LIST)
    public ResultDto<PageInfo<CourseDesignQuestion>> list(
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
        return ResultDto.buildSuccessData(courseDesignQuestionService.findPageAnother(pageNumber, pageSize, params));
    }

    /**
     * 根据题库id查询课程设计题
     */
    @GetMapping(CommonOperation.LIST)
    public ResultDto<PageInfo<CourseDesignQuestionDto>> listCourseDesignQuestionsByBankId(
            @RequestParam("pageNumber") Integer pageNumber,
            @RequestParam("pageSize") Integer pageSize,
            @RequestParam Map<String, String> pageParams,
            Long bankId
    ) {
        HashMap<String, Object> params = new HashMap<>(10);
        // 整合查询参数
        params.put("user", SchemeApplicationHelper.getCurrentUserInfo());
        params.put("bankId", bankId);
        params.putAll(pageParams);
        return ResultDto.buildSuccessData(courseDesignQuestionService.findSimpleCourseDesignQuestionByPage(pageNumber, pageSize, params));
    }

    /**
     * 根据题库id获取excel文件
     */
    @GetMapping("/download/{bankId}")
    public void download(@PathVariable("bankId") Long bankId,
                         HttpServletResponse response) throws IOException {
        // 下载前处理
        questionUtil.downloadPrepared(bankId, response);
        courseDesignQuestionService.getCourseDesignQuestionExcelFromBankId(response.getOutputStream(), bankId);
    }

    /**
     * 获取file的相关信息 名称 大小 以及对应的内容
     * @param language 编程语言
     */
    @PostMapping("/getFilesValue")
    public ResultDto<List<FileDto>> getFileValue(@RequestParam("language") Integer language,
                                                 @RequestParam("file") List<MultipartFile> files,
                                                 @RequestParam("lastUpdateDate") List<Date> lastUpdateDate) {
        List<FileDto> fileDtos = courseDesignQuestionService.getFileDtoFromFileAccordingToLanguage(files,lastUpdateDate,language);
        return ResultDto.buildSuccessData(fileDtos);
    }

    /**
     * 学生上传课设题文档
     *
     * @param file 上传的文档
     * @return 可以访问的url路径
     */
    @RequestMapping(value = "saveFile", method = {RequestMethod.POST, RequestMethod.PUT})
    public ResultDto<?> saveFile(@RequestParam("file") MultipartFile file, @RequestParam("exerciseId") Long exerciseId) {
        return ResultDto.buildSuccessData(courseDesignQuestionService.saveFile(file,exerciseId));
    }

    @DeleteMapping(value = "deleteFile")
    public ResultDto<String> deleteFile(@RequestParam("exerciseId") Long exerciseId) {
        return ResultDto.buildSuccessData(courseDesignQuestionService.deleteFile(exerciseId));
    }

}
