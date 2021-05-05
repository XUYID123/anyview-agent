package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.SchemeContentService;
import com.anyview.scheme.service.UserFeignService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
            SchemeContentTable schemeContentTable = new SchemeContentTable();
            schemeContentTable.setEnabled(true);
            schemeContentTable.setPid(questionIds.get(i));
            schemeContentTable.setVid(schemeId);
            schemeContentTable.setScore(scores.get(i));
            schemeContentService.insert(schemeContentTable);
        }
        List<Long> classIdList = classService.findBySchemeId(schemeId);
        if(classIdList!=null && classIdList.size()>0) {
            classIdList.forEach(userFeignService::reloadClassExercise);
        }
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
        return ResultDto.buildSuccessMessage("删除成功");
    }
}
