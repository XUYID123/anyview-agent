package com.anyview.scheme.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.CatalogInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.scheme.service.CatalogService;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.utils.SchemeApplicationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author dada
 * @date 2021/1/30-0:34
 */
@RestController
@RequestMapping("/catalog")
public class CatalogController {

    @Autowired
    private CatalogService catalogService;

    @GetMapping("/list")
    public ResultDto getCatalogInfo(@RequestParam("schemeId") Long schemeId,
                                    @RequestParam("classId") Long classId){
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();

        // 判断用户权限
        if (!userInfo.isStudent()) {
            throw new RuntimeException(userInfo + "不是学生");
        }
        List<CatalogInfo> catalogInfoList = catalogService.getCatalogBySchemeIdAndStudentIdAndClassId(schemeId,userInfo.getId(),classId);

        //减少信息量
        List<Map<String,Object>> smallerCatalogInfoList = new LinkedList<>();
        for (CatalogInfo catalogInfo : catalogInfoList) {
            Map<String,Object> smallerCatalogInfo = new HashMap<>(7);

            smallerCatalogInfo.put("eid",catalogInfo.getEid());
            smallerCatalogInfo.put("chapName",catalogInfo.getChapName());
            smallerCatalogInfo.put("pass",catalogInfo.getFirstPastTime() != null);
            smallerCatalogInfo.put("difficulty",catalogInfo.getDifficulty());
            smallerCatalogInfo.put("pmemo",catalogInfo.getPMemo());
            smallerCatalogInfo.put("pname",catalogInfo.getPName());
            smallerCatalogInfo.put("accumTime",catalogInfo.getAccumTime());

            smallerCatalogInfoList.add(smallerCatalogInfo);
        }
        return ResultDto.buildSuccessData(smallerCatalogInfoList);
    }

}
