package com.anyview.scheme.service.impl;

import com.anyview.dao.SchemeContentTableDao;
import com.anyview.entity.CourseArrange;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.service.CourseArrangeAndSchemeService;
import com.anyview.scheme.service.CourseArrangeService;
import com.anyview.scheme.service.SchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-18 23:20
 */
@Service
@Transactional
public class SchemeContentServiceImpl extends BaseServiceImpl<Long,SchemeContentTable> implements SchemeContentService {

    @Autowired
    private  SchemeContentTableDao schemeContentTableDao;
    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;
    @Autowired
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
    public List<SchemeContent> getSortedContentBySchemeId(Long schemeId) {

        Specification<SchemeContent> specification = new Specification<SchemeContent>() {
            @Override
            public Predicate toPredicate(Root<SchemeContent> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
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
//        return schemeContentDao.getSchemeContentList(schemeId);
//    }
}
