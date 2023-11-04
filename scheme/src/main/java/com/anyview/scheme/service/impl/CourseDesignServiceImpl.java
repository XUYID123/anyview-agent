package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.*;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.CourseDesignDto;
import com.anyview.scheme.service.CourseDesignService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.excel.coursedesign.CourseDesignExcelAnalyseUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.google.common.collect.ImmutableMap;
import lombok.extern.slf4j.Slf4j;
import org.dozer.DozerBeanMapper;
import org.intellij.lang.annotations.RegExp;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 课程设计service
 *
 * @author cjm
 * @date 2023-10-17
 */

@Slf4j
@Transactional
@Service
public class CourseDesignServiceImpl extends BaseServiceImpl<Long, CourseDesign> implements CourseDesignService {

    @Resource
    private KnowledgePointService knowledgePointService;

    @Resource
    private CourseDesignDao courseDesignDao;

    @Resource
    private CourseQuestionWorkDao courseQuestionWorkDao;

    @Resource
    private CourseDesignQuestionAndSchoolDao courseDesignQuestionAndSchoolDao;

    @Resource
    private QuestionBankService questionBankService;

    @Resource
    private KnowledgePointDao knowledgePointDao;

    @Resource
    private CourseDesignQuestionAndKnowledgePointDao courseDesignQuestionAndKnowledgePointDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDesignDao;
    }

    @Override
    public CourseDesignDto getCourseDesignFromExcel(MultipartFile excel, Integer language) {
        //判断文件是否为excel文件
        String xlsExcel = "xls";
        String xlsxExcel = "xlsx";
        if (!ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()), xlsExcel) &&
                !ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()), xlsxExcel)) {
            throw new RuntimeException("传入的文件不是excel文件,获取题目信息失败");
        }
        try {
            //解析获取文件
            CourseDesignDto courseDesignDto = CourseDesignExcelAnalyseUtil.invoke(excel.getInputStream());
            //判断excel文件里的语言与前端传递的语言是否相同
            if (language != null && !language.equals(courseDesignDto.getLanguage())) {
                throw new RuntimeException("不允许导入不同的编程语言的Excel");
            }
            //查找该题目对应知识点的具体内容
            List<KnowledgePoint> knowledgePointList = courseDesignDto.getKnowledgePointList();
            courseDesignDto.setKnowledgePointList(knowledgePointService.setKnowledgePointByNumbers(knowledgePointList));
            return courseDesignDto;
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("获取excel中题目信息出现系统异常");
        }
    }

    @Override
    public CourseDesignDto findCourseDesignDto(Long id) {
        return null;
    }

    @Override
    public Integer saveQuestions(QuestionBank questionBank, List<Long> schoolIds, List<CourseDesignDto> questions) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //根据题库id获取数据库中题目列表
        Map<String, Object> params = new HashMap<>(1);
        params.put("bankId", questionBank.getId());
        List<CourseDesign> questionsInDb = courseDesignDao.findByParams(params);
        //把名称添加到set
        Set<String> questionNamesInDb = questionsInDb.stream().map(CourseDesign::getName).collect(Collectors.toSet());

        Integer updateNumber = 0;
        //遍历每一个要更新或添加的题目，如果题目名称在题库出现，则更新，否则添加
        for (CourseDesignDto questionDto : questions) {
            if (questionNamesInDb.contains(questionDto.getName())) {
                //更新
                questionDto.setUpdatedUserData(userInfo);
                //获取需要更新的题目的id 并进行赋值
                Map<String, Object> findUpdateQuestionParams = ImmutableMap.of("bankId", questionBank.getId(),
                        "name", questionDto.getName());
                Long findUpdateQuestionId = courseDesignDao.findByParams(findUpdateQuestionParams).get(0).getId();
                questionDto.setId(findUpdateQuestionId);
                DozerBeanMapper mapper = new DozerBeanMapper();
                CourseDesign courseDesign = mapper.map(questionDto, CourseDesign.class);
                courseDesignDao.update(courseDesign);
                //添加work
                courseQuestionWorkDao.deleteByCourseQuestionId(questionDto.getId());
                insertQuestionWorks(questionDto);
                //添加题目和大学的中间表关系
                updateSchoolAndQuestionRelation(courseDesign, schoolIds);
                updateNumber++;
            } else {
                //添加
                questionDto.setUpdatedUserData(userInfo);
                questionDto.setCreatedUserData(userInfo);
                //找不到同名的题目则过滤 并添加入数据库的列表中去
                DozerBeanMapper mapper = new DozerBeanMapper();
                CourseDesign courseDesign = mapper.map(questionDto, CourseDesign.class);
                courseDesignDao.insert(courseDesign);
                questionDto.setId(courseDesign.getId());
                //添加work
                insertQuestionWorks(questionDto);
                //若部分公开 则添加题目和大学的中间表关系
                if (Objects.requireNonNull(questionDto.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
                    courseDesignQuestionAndSchoolDao.inserts(questionDto.getId(), schoolIds);
                }
                //若本校公开 则添加题目和大学的中间表关系
                if (Objects.requireNonNull(questionDto.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
                    courseDesignQuestionAndSchoolDao.inserts(questionDto.getId(), Collections.singletonList(questionBank.getSchoolId()));
                }
            }
        }

        //添加知识点关系
        for (CourseDesignDto question : questions) {
            List<KnowledgePoint> knowledgePoints = question.getKnowledgePointList();
            setKnowledgePointIdByNumber(knowledgePoints);
            updateQuestionAndKnowledgePoint(question.getId(), knowledgePoints);
        }
        return updateNumber;
    }

    /**
     * 根据知识点number设置知识点id
     */
    private void setKnowledgePointIdByNumber(List<KnowledgePoint> knowledgePoints) {
        for (KnowledgePoint knowledgePoint : knowledgePoints) {
            //根据知识点number获取知识点的id
            Long knowledgePointId = knowledgePointDao.findIdByNumber(knowledgePoint.getNumber());
            knowledgePoint.setId(knowledgePointId);
        }
    }

    /**
     * 增改题目的时候先删除知识点后再添加知识点
     */
    private void updateQuestionAndKnowledgePoint(Long courseDesignQuestionId,List<KnowledgePoint> knowledgePoints) {
        //删除久的知识点和题目关系
        courseDesignQuestionAndKnowledgePointDao.deleteByCourseDesignQuestionId(courseDesignQuestionId);
        //判断知识点是否合理
        knowledgePointService.knowledgePointsIsExist(knowledgePoints);
        //添加知识点关系
        if (knowledgePoints.size() > 0 ){
            courseDesignQuestionAndKnowledgePointDao.insertList(courseDesignQuestionId,knowledgePoints);
        }
    }

    /**
     * 更新学校和题目关系 （先删除再增加）
     */
    private void updateSchoolAndQuestionRelation(CourseDesign courseDesign, List<Long> schoolIds) {
        Long id = courseDesign.getId();
        courseDesignQuestionAndSchoolDao.deleteByCourseDesignQuestionId(id);
        //若为部分公开则需添加关系内容
        if (Objects.requireNonNull(courseDesign.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            courseDesignQuestionAndSchoolDao.inserts(id, schoolIds);
        }
        //若本校公开 则添加题目和大学的中间表关系
        QuestionBank questionBank = questionBankService.find(courseDesign.getBankId());
        if (Objects.requireNonNull(courseDesign.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            courseDesignQuestionAndSchoolDao.inserts(courseDesign.getId(), Collections.singletonList(questionBank.getSchoolId()));
        }
    }

    /**
     * 添加questionWork
     */
    private void insertQuestionWorks(CourseDesignDto courseDesignDto) {
        //添加List
        if (Objects.nonNull(courseDesignDto.getBeforeClass()) && !"".equals(courseDesignDto.getBeforeClass())) {
            CourseDesignQuestionWork beforeClass = new CourseDesignQuestionWork();
            beforeClass.setName("beforeClass");
            beforeClass.setCourseDesignQuestionId(courseDesignDto.getId());
            beforeClass.setContent(courseDesignDto.getBeforeClass());
            courseQuestionWorkDao.insert(beforeClass);
        }
        if (Objects.nonNull(courseDesignDto.getOnClass()) && !"".equals(courseDesignDto.getOnClass())) {
            CourseDesignQuestionWork onClass = new CourseDesignQuestionWork();
            onClass.setName("onClass");
            onClass.setCourseDesignQuestionId(courseDesignDto.getId());
            onClass.setContent(courseDesignDto.getOnClass());
            courseQuestionWorkDao.insert(onClass);
        }
        if (Objects.nonNull(courseDesignDto.getAfterClass()) && !"".equals(courseDesignDto.getAfterClass())) {
            CourseDesignQuestionWork afterClass = new CourseDesignQuestionWork();
            afterClass.setName("afterClass");
            afterClass.setCourseDesignQuestionId(courseDesignDto.getId());
            afterClass.setContent(courseDesignDto.getAfterClass());
            courseQuestionWorkDao.insert(afterClass);
        }
    }
}
