package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Scheme;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.SchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.service.UserFeignService;
import com.anyview.scheme.utils.SchemeApplicationHelper;
import com.google.j2objc.annotations.AutoreleasePool;
import org.checkerframework.checker.units.qual.A;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.jws.Oneway;
import java.util.Date;
import java.util.List;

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
     * @param schemeId
     * @param questionIds
     * @param scores
     * @return
     */
    @PostMapping(CommonOperation.OPERATE)
    public ResultDto<?> postInsert(
            Long schemeId,
            @RequestParam(value = "questionIds") List<Long> questionIds,
            @RequestParam(value = "scores") List<Float> scores
    ) {
        for (int i = 0; i < questionIds.size(); i++) {
            SchemeContentTable schemeContentTable = new SchemeContentTable(null,schemeId,questionIds.get(i),null,scores.get(i),
                    null,null,true,null,null);
            schemeContentService.insert(schemeContentTable);
        }
        List<Long> classIdList = classService.findBySchemeId(schemeId);
        if(classIdList!=null && classIdList.size()>0) {
            classIdList.forEach(userFeignService::reloadClassExercise);
        }
        Scheme scheme = new Scheme(schemeId,null,null,null,null,null,null,
                null,null,new Date(),null,null,null,null,
                null,null,null,null, SchemeApplicationHelper.getCurrentUserInfo().getRoleId(),
                SchemeApplicationHelper.getCurrentUserInfo().getId(),null,null,null,null,null,null);
        schemeService.update(scheme);
        return ResultDto.buildSuccessMessage("添加成功");
    }

    /**
     * 从作业表中删除题目
     * @param schemeId
     * @param questionIds
     * @return
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto<?> delete(
            Long schemeId,
            @RequestParam(value = "questionIds")List<Long> questionIds
    ) {
        schemeContentService.deleteAll(schemeId, questionIds);
        Scheme scheme = new Scheme(schemeId,null,null,null,null,null,null,
                null,null,new Date(),null,null,null,null,
                null,null,null,null, SchemeApplicationHelper.getCurrentUserInfo().getRoleId(),
                SchemeApplicationHelper.getCurrentUserInfo().getId(),null,null,null,null,null,null);
        schemeService.update(scheme);
        return ResultDto.buildSuccessMessage("删除成功");
    }
}
