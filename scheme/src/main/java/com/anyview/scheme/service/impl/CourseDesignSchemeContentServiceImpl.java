package com.anyview.scheme.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.CourseDesignSchemeContentDao;
import com.anyview.dao.SchemeDao;
import com.anyview.entity.CourseDesignSchemeContent;
import com.anyview.entity.Scheme;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.CourseDesignSchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.service.UserFeignService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

@Service
public class CourseDesignSchemeContentServiceImpl extends BaseServiceImpl<Long, CourseDesignSchemeContent> implements CourseDesignSchemeContentService {

    @Resource
    private CourseDesignSchemeContentDao courseDesignSchemeContentDao;

    @Resource
    private SchemeDao schemeDao;

    @Resource
    private ClassService classService;

    @Resource
    private UserFeignService userFeignService;

    @Resource
    private SchemeService schemeService;

    @Resource
    private CourseArrangeAndSchemeServiceImpl courseArrangeAndSchemeService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDesignSchemeContentDao;
    }

    @Override
    public Integer addCourseDesignQuestionToScheme(Long schemeId, List<Long> questionIds, List<Float> scores) {
        //检验作业表类型
        checkSchemeType(schemeId);
        Integer num = 0;
        //转换为schemeContent
        List<CourseDesignSchemeContent> schemeContents = new ArrayList<>();
        for (int i = 0; i < questionIds.size(); i++) {
            CourseDesignSchemeContent courseDesignSchemeContent = new CourseDesignSchemeContent();
            courseDesignSchemeContent.setSchemeId(schemeId);
            courseDesignSchemeContent.setQuestionId(questionIds.get(i));
            courseDesignSchemeContent.setScore(scores.get(i));
            schemeContents.add(courseDesignSchemeContent);
            num++;
        }
        //添加到数据库
        addQuestionToScheme(schemeContents, schemeId);
        List<Long> classIdList = classService.findBySchemeId(schemeId);
        if(classIdList!=null && classIdList.size()>0) {
            classIdList.forEach(userFeignService::reloadClassExercise);
        }
        return num;
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, Error.class})
    public void deleteAll(Long schemeId, List<Long> questionIdList) {
        if (courseArrangeAndSchemeService.findBySchemeId(schemeId).size() > 0) {
            throw new RuntimeException("请先取消与" + schemeService.find(schemeId).getName() + "关联的课程编排！");
        }
        questionIdList.forEach(questionId -> delete(schemeId, questionId));
    }

    public void delete(Long schemeId, Long questionId) {
        courseDesignSchemeContentDao.deleteBySchemeIdAndQuestionId(schemeId, questionId);
    }


    private void checkSchemeType(Long schemeId) {
        //获取scheme类型
        Integer type = schemeDao.findQuestionTypeById(schemeId);
        if (!type.equals(QuestionEnum.questionKind.Course_Design_QUESTION.getValue())) {
            throw new RuntimeException("添加的题目不是课程设计题");
        }
    }

    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    void addQuestionToScheme(List<CourseDesignSchemeContent> courseDesignSchemeContents, Long schemeId) {
        for (CourseDesignSchemeContent courseDesignSchemeContent : courseDesignSchemeContents) {
            insert(courseDesignSchemeContent);
        }
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
    }

    @Override
    public Long insert(CourseDesignSchemeContent courseDesignSchemeContent) {
        HashMap<String, Object> params = new HashMap<>(2);
        params.put("questionId", courseDesignSchemeContent.getQuestionId());
        params.put("schemeId", courseDesignSchemeContent.getSchemeId());
        if (courseDesignSchemeContentDao.findByParams(params) == null || courseDesignSchemeContentDao.findByParams(params).size() == 0) {
            return super.insert(courseDesignSchemeContent);
        } else {
            //如果已经添加过该题目了，那么更新即可
            return courseDesignSchemeContentDao.updateScoreByCourseDesignQuestionIdAndSchemeId(
                    courseDesignSchemeContent.getQuestionId(), courseDesignSchemeContent.getSchemeId(), courseDesignSchemeContent.getScore());
        }

    }
}
