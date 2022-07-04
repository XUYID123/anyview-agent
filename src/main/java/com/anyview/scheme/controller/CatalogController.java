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


    @GetMapping("/list")
    public ResultDto<?> getCatalogInfo(@RequestParam("schemeId") Long schemeId,
                                       @RequestParam("classId") Long classId) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

        // 判断用户权限
        if (!userInfo.isStudent()) {
            throw new RuntimeException(userInfo + "不是学生");
        }
        //减少信息量
        List<Map<String, Object>> smallerCatalogInfoList = catalogService.getCatalogs(schemeId,userInfo.getId(),classId);
        return ResultDto.buildSuccessData(smallerCatalogInfoList);
    }

}
