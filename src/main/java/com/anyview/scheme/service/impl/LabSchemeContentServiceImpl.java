package com.anyview.scheme.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.LabSchemeContentDao;
import com.anyview.dao.SchemeDao;
import com.anyview.entity.LabSchemeContent;
import com.anyview.entity.Scheme;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.LabSchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.service.UserFeignService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;

/**
 * 实验题作业表内容的service
 * @author fzw
 * @date 2022-05-16 16:41
 */
@Service
@Transactional
public class LabSchemeContentServiceImpl extends BaseServiceImpl<Long, LabSchemeContent> implements LabSchemeContentService {

    @Autowired
    private LabSchemeContentDao labSchemeContentDao;
    @Autowired
    private SchemeService schemeService;
    @Autowired
    private SchemeDao schemeDao;
    @Autowired
    private UserFeignService userFeignService;
    @Autowired
    private ClassService classService;
    @Autowired
    private CourseArrangeAndSchemeServiceImpl courseArrangeAndSchemeService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = labSchemeContentDao;
    }
    @Override
    public Integer addLabQuestionToScheme(Long schemeId, List<Long> questionIds, List<Float> scores) {
        //检验作业表类型
        checkSchemeType(schemeId);
        Integer num = 0;
        for (int i = 0; i < questionIds.size(); i++) {
            LabSchemeContent labSchemeContent = new LabSchemeContent();
            labSchemeContent.setSchemeId(schemeId);
            labSchemeContent.setQuestionId(questionIds.get(i));
            labSchemeContent.setScore(scores.get(i));
            super.insert(labSchemeContent);
            num++;
        }
        //todo：更新labExercise
//        List<Long> classIdList = classService.findBySchemeId(schemeId);
//        if(classIdList!=null && classIdList.size()>0) {
//            classIdList.forEach(userFeignService::reloadClassExercise);
//        }
        //更新作业表
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
        return num;
    }

    private void checkSchemeType(Long schemeId) {
        //获取scheme类型
        Integer type = schemeDao.findQuestionTypeById(schemeId);
        if (!type.equals(QuestionEnum.questionKind.LAB_QUESTION.getValue())) {
            throw new RuntimeException("添加的题目不是实验题");
        }
    }

    @Override
    public void deleteAll(Long schemeId, List<Long> questionIdList) {
        if(courseArrangeAndSchemeService.findBySchemeId(schemeId).size()>0){
            throw new RuntimeException("请先取消与" + schemeService.find(schemeId).getName() + "关联的课程编排！");
        }
        questionIdList.forEach(questionId -> delete(schemeId,questionId));
    }

    public void delete(Long schemeId,Long questionId){
        labSchemeContentDao.deleteBySchemeIdAndQuestionId(schemeId,questionId);
    }

    @Override
    public Long insert(LabSchemeContent labSchemeContent) {
        HashMap<String, Object> params = new HashMap<>(2);
        params.put("questionId",labSchemeContent.getQuestionId());
        params.put("schemeId",labSchemeContent.getSchemeId());
        if (labSchemeContentDao.findByParams(params)==null || labSchemeContentDao.findByParams(params).size()==0){
            return super.insert(labSchemeContent);
        }else {
            //如果已经添加过该题目了，那么更新即可
            return labSchemeContentDao.updateScoreByLabQuestionIdAndSchemeId(
                    labSchemeContent.getQuestionId(),labSchemeContent.getSchemeId(),labSchemeContent.getScore());
        }

    }
}
