package com.anyview.exercise.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.entity.Exercise;
import com.anyview.entity.SchemeContentTable;
import com.anyview.exercise.service.CommonService;
import com.anyview.exercise.util.XmlUtil;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class CommonServiceImpl implements CommonService {

    @Override
    public void parseXml(Exercise exercise) {
        XmlUtil xmlUtil = new XmlUtil();

        try {
            // 解析答案
            if (exercise.getContent() == null) {
                exercise.setContent(xmlUtil.convertToXmlText("econtent",""));
            }
            exercise.setContent("\n" + DocumentHelper.parseText(exercise.getContent()).selectSingleNode("//econtent").getText());
            // 解析教师评语
            if (exercise.getComment() == null) {
                exercise.setComment(xmlUtil.convertToXmlText("ecomment",""));
            }
            exercise.setComment(DocumentHelper.parseText(exercise.getComment()).selectSingleNode("//ecomment").getText());
        } catch (DocumentException e) {
            log.error(e.getMessage());
        }
        // 解析错误测试数据集合
        String errorOrder = exercise.getErrorOrder();
        if (errorOrder != null) {
            errorOrder = errorOrder.replaceAll("<br>", "\n");
            errorOrder = errorOrder.substring(1, errorOrder.length() - 1);
            exercise.setErrorOrder("\n" + errorOrder);
        }
    }

    @Override
    public String getTerm(String term) {
        if ("全部学期".equals(term)) {
            return null;
        }
        if (Objects.isNull(term) || term.length() <= 0) {
            return AnyviewSystemUtil.getThisTerm();
        }
        return term;
    }

    @Override
    public Map<Integer, List<SchemeContentTable>> sctListGroupByChapter(List<SchemeContentTable> sctList) {
        Map<Integer, List<SchemeContentTable>> map = new HashMap<>();
        for (SchemeContentTable sct : sctList) {
            Integer chapter = sct.getQuestion().getChapter();
            if (!map.containsKey(chapter)) {
                map.put(chapter, new LinkedList<>());
            }
            map.get(chapter).add(sct);
        }
        return map;
    }

    @Override
    public String nextTerm(String term) {
        if (term == null) {
            return null;
        }
        int index = term.indexOf("春");
        if (index != -1) {
            return term.replaceFirst("春", "秋");
        }
        index = term.indexOf("秋");
        if (index != -1) {
            return Integer.parseInt(term.substring(0,index)) + 1 + "春";
        }
        return null;
    }

    @Override
    public String nextTerm(String nowTerm, String startTerm, String endTerm) {
        if (nowTerm == null) {
            return startTerm;
        }
        if (nowTerm.equals(endTerm)) {
            return null;
        }
        return nextTerm(nowTerm);
    }

    @Override
    public boolean isPermissionNotLessThanTeacher(String token) {
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        return !EnumConstants.authorityEnum.student.getValue().equals(roleId);
    }

    @Override
    public boolean isPermissionNotLessThanSchoolManager(String token) {
        Long roleId = JwtUtil.getCurrentUser(token).getRoleId();
        boolean isSchool = EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId);
        boolean isSuper = EnumConstants.authorityEnum.superManager.getValue().equals(roleId);
        return isSchool || isSuper;
    }
}
