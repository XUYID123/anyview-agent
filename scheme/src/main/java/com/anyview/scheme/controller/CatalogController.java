package com.anyview.scheme.controller;

import com.anyview.dao.ExerciseDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.CatalogInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Exercise;
import com.anyview.scheme.service.CatalogService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.utils.XmlUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * @author dada
 * @date 2021/1/30-0:34
 */
@RestController
@RequestMapping("/catalog")
public class CatalogController {

    @Resource
    private CatalogService catalogService;

    @Resource
    private ExerciseDao exerciseDao;

    @Resource
    private QuestionService questionService;

    @GetMapping("/list")
    public ResultDto<?> getCatalogInfo(@RequestParam("schemeId") Long schemeId,
                                       @RequestParam("classId") Long classId) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

        // 判断用户权限
        if (!userInfo.isStudent()) {
            throw new RuntimeException(userInfo + "不是学生");
        }
        List<CatalogInfo> catalogInfoList = catalogService.getCatalogBySchemeIdAndStudentIdAndClassId(schemeId, userInfo.getId(), classId);

        //减少信息量
        List<Map<String, Object>> smallerCatalogInfoList = new LinkedList<>();
        for (CatalogInfo catalogInfo : catalogInfoList) {
            Map<String, Object> smallerCatalogInfo = new HashMap<>(7);
            Exercise exercise = exerciseDao.getExerciseByEid(Integer.valueOf(catalogInfo.getEid().toString()));
            int kind = questionService.getProblemKind(exercise.getPid());
            smallerCatalogInfo.put("eid", catalogInfo.getEid());
            smallerCatalogInfo.put("chapName", catalogInfo.getChapName());
            smallerCatalogInfo.put("pass", catalogInfo.getFirstPastTime() != null);
            smallerCatalogInfo.put("difficulty", catalogInfo.getDifficulty());
            smallerCatalogInfo.put("pmemo", catalogInfo.getPMemo());
            smallerCatalogInfo.put("pname", catalogInfo.getPName());
            smallerCatalogInfo.put("accumTime", catalogInfo.getAccumTime());
            smallerCatalogInfo.put("commentStatus", exercise.getCommentStatus());
            smallerCatalogInfo.put("maximumSimilarity",exercise.getMaximumSimilarity());
            smallerCatalogInfo.put("comment", XmlUtil.getContent(exercise.getComment(), "ecomment"));
            //kind为3则此题为例题
            smallerCatalogInfo.put("kind",kind);
            smallerCatalogInfoList.add(smallerCatalogInfo);
        }
        return ResultDto.buildSuccessData(smallerCatalogInfoList);
    }

}
