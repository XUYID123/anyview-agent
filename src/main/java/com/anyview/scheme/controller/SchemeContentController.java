package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Scheme;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.SchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.service.UserFeignService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Date;
import java.util.List;

/**
 * @author dada
 */
@RestController
@RequestMapping("/schemeContent")
public class SchemeContentController {
    @Autowired
    private SchemeContentService schemeContentService;
    @Autowired
    private ClassService classService;
    @Autowired
    private UserFeignService userFeignService;
    @Autowired
    private SchemeService schemeService;

    /**
     * 添加题目到作业表
     */
    @PostMapping(CommonOperation.OPERATE)
    public ResultDto<?> postInsert(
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
    public ResultDto<?> delete(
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
}
