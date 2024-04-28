package com.anyview.scheme.service.impl;

import com.anyview.constants.QuestionEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.service.ClassService;
import com.anyview.scheme.service.LabSchemeContentService;
import com.anyview.scheme.service.SchemeService;
import com.anyview.scheme.service.UserFeignService;
import com.anyview.scheme.util.PublicUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.dozer.DozerBeanMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 实验题作业表内容的service
 *
 * @author fzw
 * @date 2022-05-16 16:41
 */
@Service
public class LabSchemeContentServiceImpl extends BaseServiceImpl<Long, LabSchemeContent> implements LabSchemeContentService {

    @Resource
    private LabSchemeContentDao labSchemeContentDao;
    @Resource
    private SchemeService schemeService;
    @Resource
    private SchemeDao schemeDao;
    @Resource
    private CourseArrangeAndSchemeServiceImpl courseArrangeAndSchemeService;
    @Resource
    private LabQuestionDao labQuestionDao;
    @Resource
    private PublicUtil publicUtil;
    @Resource
    private PracticeQuestionDao practiceQuestionDao;
    @Resource
    private LabSchemePracticeQuestionFinishTimeDao labSchemePracticeQuestionFinishTimeDao;

    @Resource
    private ClassService classService;

    @Resource
    private UserFeignService userFeignService;

    @Resource
    private LabSchemeContentFinishTimeDao labSchemeContentFinishTimeDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = labSchemeContentDao;
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, Error.class})
    public Integer updateSchemeContent(List<LabSchemeContent> schemeContents, UserInfo userInfo) {
        checkSchemeType(schemeContents.get(0).getSchemeId());
        Integer num = 0;
        for (LabSchemeContent schemeContent : schemeContents) {
            Long updates = labSchemeContentDao.update(schemeContent);
            if (updates != 0) {
                num++;
            }
        }
        Scheme scheme = new Scheme();
        scheme.setId(schemeContents.get(0).getSchemeId());
        scheme.setUpdatedUserData(userInfo);
        schemeService.update(scheme);
        return num;
    }

    @Override
    public synchronized Integer addLabQuestionToScheme(Long schemeId,List<Long> questionIds,List<Float> scores)  {
        //检验作业表类型
        checkSchemeType(schemeId);
        Integer num = 0;
        //转换为schemeContent
        List<LabSchemeContent> schemeContents = new ArrayList<>();
        for (int i = 0; i < questionIds.size(); i++) {
            LabSchemeContent labSchemeContent = new LabSchemeContent();
            labSchemeContent.setSchemeId(schemeId);
            labSchemeContent.setQuestionId(questionIds.get(i));
            labSchemeContent.setScore(scores.get(i));
            schemeContents.add(labSchemeContent);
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

    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public void addQuestionToScheme(List<LabSchemeContent> labSchemeContents, Long schemeId) {
        for (LabSchemeContent labSchemeContent : labSchemeContents) {
            insert(labSchemeContent);
        }
        Scheme scheme = new Scheme();
        scheme.setId(schemeId);
        scheme.setUpdatedUserData(SchemeApplicationHelper.getCurrentUserInfo());
        schemeService.update(scheme);
    }


    private void checkSchemeType(Long schemeId) {
        //获取scheme类型
        Integer type = schemeDao.findQuestionTypeById(schemeId);
        if (!type.equals(QuestionEnum.questionKind.LAB_QUESTION.getValue())) {
            throw new RuntimeException("添加的题目不是实验题");
        }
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
        labSchemeContentDao.deleteBySchemeIdAndQuestionId(schemeId, questionId);
    }

    @Override
    public Long insert(LabSchemeContent labSchemeContent) {
        HashMap<String, Object> params = new HashMap<>(2);
        params.put("questionId", labSchemeContent.getQuestionId());
        params.put("schemeId", labSchemeContent.getSchemeId());
        if (labSchemeContentDao.findByParams(params) == null || labSchemeContentDao.findByParams(params).size() == 0) {
            return super.insert(labSchemeContent);
        } else {
            //如果已经添加过该题目了，那么更新即可
            return labSchemeContentDao.updateScoreByLabQuestionIdAndSchemeId(
                    labSchemeContent.getQuestionId(), labSchemeContent.getSchemeId(), labSchemeContent.getScore());
        }

    }

    @Override
    public PageInfo<LabQuestionDto> findLabSchemeContent(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        //创建对象时已经检查了是否分页安全
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, params);
        if (anyviewPageable.isPageable()) {
            PageHelper.startPage(pageNumber, pageSize);
        }
        List<LabQuestion> labQuestions = labQuestionDao.findBySchemeIdAndQuestionName(params);
        // 获取截止时间
        Long schemeId = (Long) params.get("schemeId");
        List<LabQuestionDto> labQuestionDtos =  labQuestions.stream().map(p->{
            LabSchemeContentFinishTime time = labSchemeContentFinishTimeDao.findBySchemeIdAndLabQuestionId(schemeId, p.getId());
            DozerBeanMapper dozerBeanMapper = new DozerBeanMapper();
            LabQuestionDto labQuestionDto = dozerBeanMapper.map(p,LabQuestionDto.class);
            labQuestionDto.setSchemeId(schemeId);
            labQuestionDto.setFinishTime(time.getFinishTime());
            return labQuestionDto;
        }).collect(Collectors.toList());
        PageInfo<LabQuestion> pageInfo = new PageInfo<>(labQuestions);
        AnyviewPageInfo<LabQuestionDto> labQuestionPageInfo = new AnyviewPageInfo<>(labQuestionDtos);
        labQuestionPageInfo.setTotal(pageInfo.getTotal());
        return labQuestionPageInfo;
    }

    @Override
    public List<PracticeQuestionDto> findPracticeQuestionsBySchemeIdIdAndLabQuestionId(Long schemeId,Long labQuestionId) {
        //获取练习题列表
        List<PracticeQuestion> practiceQuestions = practiceQuestionDao.findSimplePracticeQuestionByLabQuestionId(labQuestionId);
        practiceQuestions.sort(Comparator.comparingInt(PracticeQuestion::getOrder));
        DozerBeanMapper mapper = new DozerBeanMapper();
        //获取截至时间
        List<LabSchemePracticeQuestionFinishTime> times = labSchemePracticeQuestionFinishTimeDao
                .findBySchemeIdAndLabQuestionId(schemeId,labQuestionId);
        Map<Long,Date> map = new HashMap<>();
        for (LabSchemePracticeQuestionFinishTime time : times) {
            map.put(time.getPracticeQuestionId(),time.getFinishTime());
        }
        return practiceQuestions.stream().map(p->{
            PracticeQuestionDto practiceQuestionDto = mapper.map(p,PracticeQuestionDto.class);
            if (map.containsKey(p.getId())) {
                practiceQuestionDto.setFinishTime(map.get(p.getId()));
            }
            return practiceQuestionDto;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = {Exception.class, Error.class})
    public Integer updatePracticeQuestionFinishTime(Long schemeId, Long practiceQuestionId, Date finishTime) {
        //删除并添加
        labSchemePracticeQuestionFinishTimeDao
                .deleteBySchemeIdAndPracticeQuestionId(schemeId,practiceQuestionId);
        //检验该作业表是否截止时间在今天前
        Date nowDate = new Date(System.currentTimeMillis());
        if (nowDate.getTime() > finishTime.getTime()) {
            throw new RuntimeException("设置截止时间不可在当前时间之前");
        }
        LabSchemePracticeQuestionFinishTime time = new LabSchemePracticeQuestionFinishTime();
        time.setSchemeId(schemeId);
        time.setPracticeQuestionId(practiceQuestionId);
        time.setFinishTime(finishTime);
        return labSchemePracticeQuestionFinishTimeDao.insert(time);
    }


    @Override
    @Transactional(rollbackFor = {Exception.class, Error.class})
    public Integer deletePracticeQuestionFinishTime(Long schemeId, Long practiceQuestionId) {
        //删除并添加
        return labSchemePracticeQuestionFinishTimeDao
                .deleteBySchemeIdAndPracticeQuestionId(schemeId,practiceQuestionId);
    }

}
