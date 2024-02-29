package com.anyview.scheme.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.QuestionDao;
import com.anyview.dao.SchemeContentTableDao;
import com.anyview.dao.SchemeDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.Question;
import com.anyview.entity.Scheme;
import com.anyview.entity.SchemeContentTable;
import com.anyview.scheme.controller.SchemeContentController;
import com.anyview.scheme.service.*;
import com.anyview.scheme.util.PublicUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author jingshanccc
 * @date 2019-03-18 23:20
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
    @Resource
    private QuestionDao questionDao;
    @Resource
    private PublicUtil publicUtil;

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
        checkSchemeType(schemeId, QuestionEnum.questionKind.CODE_QUESTION.getValue());
        Integer num = 0;
        //转换为schemeContentTable
        List<SchemeContentTable> schemeContentTables = new ArrayList<>();
        for (int i = 0; i < questionIds.size(); i++) {
            SchemeContentTable schemeContentTable = new SchemeContentTable();
            schemeContentTable.setVid(schemeId);
            schemeContentTable.setPid(questionIds.get(i));
            schemeContentTable.setScore(scores.get(i));
            schemeContentTables.add(schemeContentTable);
            num++;
        }
        //添加到数据库
        addQuestionToScheme(schemeContentTables, schemeId);
        List<Long> classIdList = classService.findBySchemeId(schemeId);
        //异步更新在事务提交后执行，否则可能会导致事务未提交异步线程获取不到班级关系
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
            @Override
            public void afterCommit() {
                if(classIdList!=null && classIdList.size()>0) {
                    classIdList.forEach(e -> {
                        userFeignService.reloadClassExercise(e);
                    });
                }
            }
        });
        return num;
    }

    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    void addQuestionToScheme(List<SchemeContentTable> schemeContentTables, Long schemeId) {
        for (SchemeContentTable schemeContentTable : schemeContentTables) {
            super.insert(schemeContentTable);
        }
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
    }

    private void checkSchemeType(Long schemeId, Integer type1) {
        //获取scheme类型
        Integer type = schemeDao.findQuestionTypeById(schemeId);
        if (!type1.equals(type)) {
            if (type1.equals(QuestionEnum.questionKind.CODE_QUESTION.getValue())) {
                throw new RuntimeException("添加的题目不是编程题");
            } else if (!type1.equals(QuestionEnum.questionKind.PRACTICE_QUESTION.getValue())) {
                throw new RuntimeException("添加的题目不是练习题");
            } else if (!type1.equals(QuestionEnum.questionKind.LAB_QUESTION.getValue())) {
                throw new RuntimeException("添加的题目不是实验题");
            } else if (!type1.equals(QuestionEnum.questionKind.Course_Design_QUESTION.getValue())) {
                throw new RuntimeException("添加的题目不是课程设计题");
            }
        }

    }

    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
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
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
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

    @Override
    public PageInfo<Question> findCodeSchemeContent(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        //创建对象时已经检查了是否分页安全
        AnyviewPageable anyviewPageable=new AnyviewPageable(pageNumber,pageSize,params);

        PageHelper.startPage(pageNumber,pageSize);
        return new AnyviewPageInfo<>(questionDao.findBySchemeIdAndQuestionName(params));
    }

    @Override
    public List<Long> findQuestionBySchemeId(Long schemeId) {
        return schemeDao.findAllQuestionBySchemeId(schemeId);
    }

}
