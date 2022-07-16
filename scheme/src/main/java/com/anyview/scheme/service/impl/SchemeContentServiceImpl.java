package com.anyview.scheme.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.SchemeContentTableDao;
import com.anyview.dao.SchemeDao;
import com.anyview.entity.Scheme;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.service.*;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-18 23:20
 */
@Service
@Transactional
public class SchemeContentServiceImpl extends BaseServiceImpl<Long, SchemeContentTable> implements SchemeContentService {

    @Resource
    private SchemeContentTableDao schemeContentTableDao;
    @Resource
    private SchemeDao schemeDao;
    @Resource
    private UserFeignService userFeignService;
    @Resource
    private ClassService classService;
    @Resource
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;
    @Resource
    private SchemeService schemeService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = schemeContentTableDao;
    }

    @Override
    public List<SchemeContentTable> getContentBySchemeId(Long schemeId) {
        return schemeContentTableDao.getContentBySchemeId(schemeId);
    }

    @Override
    public Integer addQuestionToScheme(Long schemeId,List<Long> questionIds,List<Float> scores) {
        //检验作业表类型
        checkSchemeType(schemeId);
        Integer num = 0;
        for (int i = 0; i < questionIds.size(); i++) {
            SchemeContentTable schemeContentTable = new SchemeContentTable();
            schemeContentTable.setVid(schemeId);
            schemeContentTable.setPid(questionIds.get(i));
            schemeContentTable.setScore(scores.get(i));
            super.insert(schemeContentTable);
            num++;
        }
        List<Long> classIdList = classService.findBySchemeId(schemeId);
        if(classIdList!=null && classIdList.size()>0) {
            classIdList.forEach(e -> {
                userFeignService.reloadClassExercise(e);
            });
        }
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
        return num;
    }

    private void checkSchemeType(Long schemeId) {
        //获取scheme类型
        Integer type = schemeDao.findQuestionTypeById(schemeId);
        if (!type.equals(QuestionEnum.questionKind.CODE_QUESTION.getValue())) {
            throw new RuntimeException("添加的题目不是编程题");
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
        schemeContentTableDao.deleteSchemeContentTableByVidAndPid(schemeId,questionId);
    }

    @Override
    public Long insert(SchemeContentTable entity) {
        HashMap<String, Object> params = new HashMap<>();
        params.put("PID",entity.getPid());
        params.put("VID",entity.getVid());
        if (schemeContentTableDao.findByParams(params)==null || schemeContentTableDao.findByParams(params).size()==0){
            return super.insert(entity);
        }else {
            return schemeContentTableDao.updateByVidAndPid(entity.getPid(),entity.getVid(),entity.getScore());
        }

    }
    /*
     * @Description: 按章节题目名排序(升序)
     * @param schemeId 作业表id
     * @return: 作业表内容
     */
/*    @Override
    public List<SchemeContentTable> getSortedContentBySchemeId(Long schemeId) {

        Specification<SchemeContentTable> specification = new Specification<SchemeContentTable>() {
            @Override
            public Predicate toPredicate(Root<SchemeContentTable> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
                List<Predicate> conditionList = new ArrayList<>();
                conditionList.add(criteriaBuilder.equal((root.get("status")), 1));
                conditionList.add(criteriaBuilder.and(criteriaBuilder.equal((root.get("schemeId")), schemeId)));

                Predicate[] pre = new Predicate[conditionList.size()];
                //conditionList.toArray(pre);
                query.where(conditionList.toArray(pre));
                query.orderBy(criteriaBuilder.asc(root.get("VChapName")), criteriaBuilder.asc(root.get("VPName")));
                return null;
            }
        };

        return schemeContentRepository.findAll(specification);
    }*/

//    @Override
//    public List<Map<Integer, String>> getSchemeContentList(Integer schemeId) {
//        return schemeContentTableDao.getSchemeContentList(schemeId);
//    }
}
