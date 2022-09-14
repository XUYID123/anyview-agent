package com.anyview.exam.service.Impl;

import com.anyview.dao.*;
import com.anyview.dto.CatalogInfo;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.entity.Scheme;
import com.anyview.exam.service.*;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.XmlUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @Author CZM
 * @create 2020/11/9
 */
@Service
public class SchemeServiceImpl extends BaseServiceImpl<Long, Scheme> implements SchemeService {

    @Autowired
    private SchemeDao schemeDao;

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private QuestionService questionService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schemeDao;
    }


    @Override
    public Scheme findAndCatalog(Long schemeId, Long sId, Long classId) {
        List<CatalogInfo> catalogInfos = catalogService.getCatalogs(schemeId, sId, classId);
        Scheme scheme = super.find(schemeId);

        //没有学生做题数据，先初始化
        if (catalogInfos.size() == 0) {
            List<Question> questionList = questionService.findBySchemeId(schemeId);
            List<Exercise> exerciseList=questionList.stream().map(question ->
                    new Exercise(
                            schemeId,
                            question.getId(),
                            XmlUtil.createEcontent(question.getStuAnswer()),
                            sId,
                            classId)).collect(Collectors.toList());
            exerciseService.insertAll(exerciseList);
            catalogInfos.addAll(catalogService.getCatalogs(schemeId, sId, classId));
        }
        scheme.setCatalogs(catalogInfos);
        return scheme;
    }

    @Override
    public List<Scheme> findByClassId(Long classId) {
        return schemeDao.findByClassId(classId);
    }
}
