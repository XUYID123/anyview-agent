package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.LabSchemeContent;
import com.anyview.entity.Scheme;
import com.anyview.scheme.service.CourseDesignSchemeContentService;
import com.anyview.scheme.service.LabSchemeContentService;
import com.anyview.scheme.service.SchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.apache.ibatis.annotations.Param;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 作业表内容管理
 * @author dada fzw
 */
@RestController
@RequestMapping("/schemeContent")
public class SchemeContentController {

    @Resource
    private SchemeContentService schemeContentService;
    @Resource
    private SchemeService schemeService;
    @Resource
    private LabSchemeContentService labSchemeContentService;
    @Resource
    private CourseDesignSchemeContentService courseDesignSchemeContentService;

    /**
     * 添加编程题目到作业表
     */
    @PostMapping(CommonOperation.OPERATE)
    public ResultDto<?> codeContentInsert(
            Long schemeId,
            @RequestParam(value = "questionIds") List<Long> questionIds,
            @RequestParam(value = "scores") List<Float> scores
    ) {
        Integer num = schemeContentService.addQuestionToScheme(schemeId,questionIds,scores);
        if (num > 0) {
            return ResultDto.buildSuccessMessage("添加成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("添加失败");
        }

    }

    /**
     * 从作业表中删除编程题目
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto<?> codeContentDelete(
            Long schemeId,
            @RequestParam(value = "questionIds") List<Long> questionIds
    ) {
        schemeContentService.deleteAll(schemeId, questionIds);
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
        return ResultDto.buildSuccessMessage("删除成功");
    }

    /**
     * 查询某张编程题作业表内所有的题目
     */
    @GetMapping(CommonOperation.LIST)
    public ResultDto<?> listCodeSchemeContent(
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

        return ResultDto.buildSuccessData(schemeContentService.findCodeSchemeContent(pageNumber, pageSize, params));
    }


    /**
     * 添加实验题目到作业表
     */
    @PostMapping("/lab" + CommonOperation.OPERATE)
    public ResultDto<String> labContentInsert(
            Long schemeId,
            @RequestParam(value = "scores") List<Float> scores,
            @RequestParam(value = "questionIds") List<Long> questionIds
    ) {
        Integer num = labSchemeContentService.addLabQuestionToScheme(schemeId, questionIds, scores);
        if (num > 0) {
            return ResultDto.buildSuccessMessage("添加成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("添加失败");
        }
    }

    @PutMapping("/lab" + CommonOperation.OPERATE)
    public ResultDto<?> updateContentFinishDate(@RequestBody List<LabSchemeContent> lscs) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        Integer num = labSchemeContentService.updateSchemeContent(lscs, userInfo);
        if (num > 0) {
            return ResultDto.buildSuccessMessage("设置成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("设置失败");
        }
    }

    /**
     * 从作业表中删除实验题目
     */
    @DeleteMapping("/lab" +CommonOperation.OPERATE)
    public ResultDto<?> labContentDelete(
            Long schemeId,
            @RequestParam(value = "questionIds") List<Long> questionIds
    ) {
        labSchemeContentService.deleteAll(schemeId, questionIds);
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
        return ResultDto.buildSuccessMessage("删除成功");
    }


    /**
     * 添加课程设计题目到作业表
     */
    @PostMapping("/courseDesign" + CommonOperation.OPERATE)
    public ResultDto<String> courseDesignContentInsert(
            Long schemeId,
            @RequestParam(value = "scores") List<Float> scores,
            @RequestParam(value = "questionIds") List<Long> questionIds
    ) {
        Integer num = courseDesignSchemeContentService.addCourseDesignQuestionToScheme(schemeId, questionIds, scores);
        if (num > 0) {
            return ResultDto.buildSuccessMessage("添加成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("添加失败");
        }
    }

    /**
     * 从作业表中删除课程设计题目
     */
    @DeleteMapping("/courseDesign" +CommonOperation.OPERATE)
    public ResultDto<?> courseDesignContentDelete(
            Long schemeId,
            @RequestParam(value = "questionIds") List<Long> questionIds
    ) {
        courseDesignSchemeContentService.deleteAll(schemeId, questionIds);
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
        return ResultDto.buildSuccessMessage("删除成功");
    }

    /**
     * 查询某张课程设计题作业表内所有的题目
     */
    @GetMapping("/courseDesign"+ CommonOperation.LIST)
    public ResultDto<?>listCourseDesignSchemeContent(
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

        return ResultDto.buildSuccessData(courseDesignSchemeContentService.findCourseDesignSchemeContent(pageNumber, pageSize, params));
    }

    /**
     * 查询某张实验题题作业表内所有的题目
     */
    @GetMapping("/lab"+ CommonOperation.LIST)
    public ResultDto<?>listLabSchemeContent(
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

        return ResultDto.buildSuccessData(labSchemeContentService.findLabSchemeContent(pageNumber, pageSize, params));
    }

    /**
     * 根据SchemeContentId获取所有练习题，包含截至时间
     * 用于修改scheme里实验题的练习题的截至时间
     * @return 练习题列表
     */
    @GetMapping("/lab/practiceQuestion"+ CommonOperation.LIST)
    public ResultDto<?> findPracticeQuestionsByLabSchemeContentId(
            @RequestParam("schemeId") Long schemeId,
            @RequestParam("labQuestionId")Long labQuestionId
    ){
        return ResultDto.buildSuccessData(labSchemeContentService
                .findPracticeQuestionsBySchemeIdIdAndLabQuestionId(schemeId,labQuestionId));
    }


    /**
     * 给练习题添加截至时间
     */
    @PutMapping("/lab/practiceQuestion/finishTime" + CommonOperation.OPERATE)
    public ResultDto<?> updatePracticeQuestionFinishTime(
            @RequestParam Long schemeId,
            @RequestParam Long practiceQuestionId,
            @RequestParam @DateTimeFormat(pattern="yyyy-MM-dd HH:mm:ss") Date finishTime
    ) {
        Integer num = labSchemeContentService.updatePracticeQuestionFinishTime(schemeId,
                practiceQuestionId,finishTime);

        if (num > 0) {
            return ResultDto.buildSuccessMessage("设置成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("设置失败");
        }
    }

    /**
     * 取消练习题截至时间
     */
    @DeleteMapping("/lab/practiceQuestion/finishTime" + CommonOperation.OPERATE)
    public ResultDto<?> deletePracticeQuestionFinishTime(
            @RequestParam Long schemeId,
            @RequestParam Long practiceQuestionId
    ){
        Integer num = labSchemeContentService.deletePracticeQuestionFinishTime(schemeId,
                practiceQuestionId);

        if (num > 0) {
            return ResultDto.buildSuccessMessage("删除成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("删除失败");
        }

    }

}
