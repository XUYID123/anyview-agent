package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Scheme;
import com.anyview.scheme.service.LabSchemeContentService;
import com.anyview.scheme.service.SchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author dada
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
    /**
     * 添加题目到作业表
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
     * 从作业表中删除题目
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto<?> codeContentDelete(
            Long schemeId,
            @RequestParam(value = "questionIds")List<Long> questionIds
    ) {
        schemeContentService.deleteAll(schemeId, questionIds);
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
        return ResultDto.buildSuccessMessage("删除成功");
    }

    /**
     * 添加题目到作业表
     */
    @PostMapping("/lab" + CommonOperation.OPERATE)
    public ResultDto<?> labContentInsert(
            Long schemeId,
            @RequestParam(value = "questionIds") List<Long> questionIds,
            @RequestParam(value = "scores") List<Float> scores
    ) {
        Integer num = labSchemeContentService.addLabQuestionToScheme(schemeId,questionIds,scores);
        if (num > 0) {
            return ResultDto.buildSuccessMessage("添加成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("添加失败");
        }
    }

    /**
     * 从作业表中删除题目
     */
    @DeleteMapping("/lab" +CommonOperation.OPERATE)
    public ResultDto<?> labContentDelete(
            Long schemeId,
            @RequestParam(value = "questionIds")List<Long> questionIds
    ) {
        labSchemeContentService.deleteAll(schemeId, questionIds);
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
        return ResultDto.buildSuccessMessage("删除成功");
    }
}
