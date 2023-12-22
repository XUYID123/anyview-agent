package com.anyview.scheme.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.CatalogDao;
import com.anyview.dao.ExerciseDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.CatalogInfo;
import com.anyview.entity.Exercise;
import com.anyview.scheme.service.CatalogService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.XmlUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-10 22:56
 */
@Service
@Transactional
public class CatalogServiceImpl extends BaseServiceImpl<Long,CatalogInfo> implements CatalogService {

    @Resource
    private CatalogDao catalogDao;
    @Resource
    private SchemeDao schemeDao;
    @Resource
    private ExerciseDao exerciseDao;
    @Resource
    private QuestionService questionService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = catalogDao;
    }

    @Override
    public List<CatalogInfo> getLabCatalogs(Long schemeId, Long studentId, Long classId) {
        return catalogDao.getLabCatalogs(schemeId,studentId,classId);

    }


    @Override
    public List<CatalogInfo> getCodeCatalogs(Long schemeId, Long studentId, Long classId){
        //获取虚拟目录
        return catalogDao.getCodeCatalogs(schemeId, studentId, classId);
    }

    @Override
    public List<Map<String, Object>> getCatalogs(Long schemeId, Long studentId, Long classId){
        //检验scheme类型
        Integer type = schemeDao.findQuestionTypeById(schemeId);
        //根据不同类型获取不同目录
        List<CatalogInfo> catalogInfoList ;
        if (QuestionEnum.questionKind.CODE_QUESTION.getValue().equals(type)) {
            catalogInfoList = getCodeCatalogs(schemeId,studentId, classId);
        } else if (QuestionEnum.questionKind.LAB_QUESTION.getValue().equals(type)) {
            catalogInfoList = getLabCatalogs(schemeId, studentId, classId);
        } else if (QuestionEnum.questionKind.Course_Design_QUESTION.getValue().equals(type)) {
            catalogInfoList = getCourseDesignCatalogs(schemeId, studentId, classId);
        }  else {
            throw new RuntimeException("系统错误");
        }
        //减少信息量
        List<Map<String, Object>> smallerCatalogInfoList = new LinkedList<>();

        for (CatalogInfo catalogInfo : catalogInfoList) {
            //这里初始化七是有什么特殊含义吗？https://blog.csdn.net/csdn_ty/article/details/109742352
            Map<String, Object> smallerCatalogInfo = new HashMap<>(7);
            smallerCatalogInfo.put("eid", catalogInfo.getEid());
            smallerCatalogInfo.put("chapName", catalogInfo.getChapName());
            smallerCatalogInfo.put("difficulty", catalogInfo.getDifficulty());
            smallerCatalogInfo.put("pmemo", catalogInfo.getPMemo());
            smallerCatalogInfo.put("pname", catalogInfo.getPName());
            smallerCatalogInfo.put("accumTime", catalogInfo.getAccumTime());
            smallerCatalogInfo.put("commentStatus", catalogInfo.getCommentStatus());
            smallerCatalogInfo.put("maximumSimilarity",catalogInfo.getMaximumSimilarity());
            smallerCatalogInfo.put("comment", XmlUtil.getContent(catalogInfo.getComment(), "ecomment"));
            smallerCatalogInfo.put("questionType",type);
            //编程题需要通过时间，以及题目类型
            if (QuestionEnum.questionKind.CODE_QUESTION.getValue().equals(type)) {
                Exercise exercise = exerciseDao.getExerciseByEid(Integer.valueOf(catalogInfo.getEid().toString()));
                int kind = questionService.getProblemKind(exercise.getPid());
                smallerCatalogInfo.put("pass", catalogInfo.getFirstPastTime() != null);
                //kind为3则此题为例题
                smallerCatalogInfo.put("kind",kind);
            }
            smallerCatalogInfoList.add(smallerCatalogInfo);
        }
        return smallerCatalogInfoList;

    }

    @Override
    public List<CatalogInfo> getCourseDesignCatalogs(Long schemeId, Long studentId, Long classId) {
        return catalogDao.getCourseDesignCatalogs(schemeId,studentId,classId);
    }

}
