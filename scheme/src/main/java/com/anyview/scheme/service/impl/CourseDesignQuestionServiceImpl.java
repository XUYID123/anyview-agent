package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.*;
import com.anyview.dto.FileDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.service.CourseDesignQuestionService;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.excel.coursedesign.CourseDesignExcelAnalyseUtil;
import com.anyview.scheme.service.excel.coursedesign.processor.CourseDesignFileAndXmlProcessorUtil;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessor;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.google.common.collect.ImmutableMap;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dozer.DozerBeanMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 课程设计题service
 *
 * @author cjm
 * @date 2023-10-17
 */

@Slf4j
@Transactional
@Service
public class CourseDesignQuestionServiceImpl extends BaseServiceImpl<Long, CourseDesignQuestion> implements CourseDesignQuestionService {

    @Resource
    private KnowledgePointService knowledgePointService;

    @Resource
    private CourseDesignQuestionDao courseDesignQuestionDao;

    @Resource
    private CourseDesignQuestionWorkDao courseDesignQuestionWorkDao;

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
        this.baseDao = courseDesignQuestionDao;
    }

    @Override
    public CourseDesignQuestionDto
    getCourseDesignQuestionFromExcel(MultipartFile excel, Integer language) {
        //判断文件是否为excel文件
        String xlsExcel = "xls";
        String xlsxExcel = "xlsx";
        if (!ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()), xlsExcel) &&
                !ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()), xlsxExcel)) {
            throw new RuntimeException("传入的文件不是excel文件,获取题目信息失败");
        }
        try {
            //解析获取文件
            CourseDesignQuestionDto CourseDesignQuestionDto = CourseDesignExcelAnalyseUtil.invoke(excel.getInputStream());
            //判断excel文件里的语言与前端传递的语言是否相同
            if (language != null && !language.equals(CourseDesignQuestionDto.getLanguage())) {
                throw new RuntimeException("不允许导入不同的编程语言的Excel");
            }
            //查找该题目对应知识点的具体内容
            List<KnowledgePoint> knowledgePointList = CourseDesignQuestionDto.getKnowledgePointList();
            CourseDesignQuestionDto.setKnowledgePointList(knowledgePointService.setKnowledgePointByNumbers(knowledgePointList));
            return CourseDesignQuestionDto;
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("获取excel中题目信息出现系统异常");
        }
    }

    @Override
    public CourseDesignQuestionDto findCourseDesignQuestionDto(Long id) {
        // 1.根据id查询出对应的课程设计题对象
        CourseDesignQuestion courseDesignQuestion = super.find(id);
        // 2.根据课程设计题对象通过mapper映射得到对应的Dto
        DozerBeanMapper mapper = new DozerBeanMapper();
        CourseDesignQuestionDto courseDesignQuestionDto = mapper.map(courseDesignQuestion, CourseDesignQuestionDto.class);
        // 3.根据id查询该课程设计题的知识点集合并set进Dto
        List<KnowledgePoint> knowledgePoints = courseDesignQuestionAndKnowledgePointDao.findKnowledgePointByCourseDesignQuestionId(courseDesignQuestion.getId());
        courseDesignQuestionDto.setKnowledgePointList(knowledgePoints);
        // 4.同上获取公开学校id
        List<Long> schoolIds = courseDesignQuestionAndSchoolDao.getIdByCourseDesignId(id);
        courseDesignQuestionDto.setSchoolIds(schoolIds);
        // 5.同上获取公开学校名称
        List<String> schoolNames = courseDesignQuestionAndSchoolDao.getNameByCourseDesignId(id);
        courseDesignQuestionDto.setSpecificSchools(schoolNames);
        // 6.解析xml字符串获取文件内容
        try {
            FileAndXmlProcessor<CourseDesignQuestionDto> processor = CourseDesignFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(courseDesignQuestion.getLanguage());
            List<FileDto> fileDtos = processor.getFiles(courseDesignQuestion.getQuestionContent());
            Collections.sort(fileDtos);
            courseDesignQuestionDto.setFiles(fileDtos);
        } catch (DocumentException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统解析文件异常");
        }
        //添加courseDesignQuestionWorks
        setCourseDesignQuestionWorks(courseDesignQuestionDto);
        // 7.返回Dto
        return courseDesignQuestionDto;
    }

    private void setCourseDesignQuestionWorks(CourseDesignQuestionDto courseDesignQuestionDto) {
        //通过courseDesignId获取所有工作
        List<CourseDesignQuestionWork> courseDesignQuestionWorks = courseDesignQuestionWorkDao.findByCourseDesignQuestionId(courseDesignQuestionDto.getId());
        for (CourseDesignQuestionWork courseDesignQuestionWork : courseDesignQuestionWorks) {
            if ("beforeClass".equals(courseDesignQuestionWork.getName())) {
                courseDesignQuestionDto.setBeforeClass(courseDesignQuestionWork.getContent());
            }
            if ("onClass".equals(courseDesignQuestionWork.getName())) {
                courseDesignQuestionDto.setOnClass(courseDesignQuestionWork.getContent());
            }
            if ("afterClass".equals(courseDesignQuestionWork.getName())) {
                courseDesignQuestionDto.setAfterClass(courseDesignQuestionWork.getContent());
            }
        }
    }

    @Override
    public Integer saveQuestions(QuestionBank questionBank, List<Long> schoolIds, List<CourseDesignQuestionDto> questions) {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //根据题库id获取数据库中题目列表
        Map<String, Object> params = new HashMap<>(1);
        params.put("bankId", questionBank.getId());
        List<CourseDesignQuestion> questionsInDb = courseDesignQuestionDao.findByParams(params);
        //把名称添加到set
        Set<String> questionNamesInDb = questionsInDb.stream().map(CourseDesignQuestion::getName).collect(Collectors.toSet());

        Integer updateNumber = 0;
        //遍历每一个要更新或添加的题目，如果题目名称在题库出现，则更新，否则添加
        for (CourseDesignQuestionDto questionDto : questions) {
            if (questionNamesInDb.contains(questionDto.getName())) {
                //更新
                questionDto.setUpdatedUserData(userInfo);
                //获取需要更新的题目的id 并进行赋值
                Map<String, Object> findUpdateQuestionParams = ImmutableMap.of("bankId", questionBank.getId(),
                        "name", questionDto.getName());
                Long findUpdateQuestionId = courseDesignQuestionDao.findByParams(findUpdateQuestionParams).get(0).getId();
                questionDto.setId(findUpdateQuestionId);
                DozerBeanMapper mapper = new DozerBeanMapper();
                CourseDesignQuestion courseDesign = mapper.map(questionDto, CourseDesignQuestion.class);
                courseDesignQuestionDao.update(courseDesign);
                //添加work
                courseDesignQuestionWorkDao.deleteByCourseQuestionId(questionDto.getId());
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
                CourseDesignQuestion courseDesign = mapper.map(questionDto, CourseDesignQuestion.class);
                courseDesignQuestionDao.insert(courseDesign);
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
        for (CourseDesignQuestionDto question : questions) {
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
    private void updateSchoolAndQuestionRelation(CourseDesignQuestion courseDesignQuestion, List<Long> schoolIds) {
        Long id = courseDesignQuestion.getId();
        courseDesignQuestionAndSchoolDao.deleteByCourseDesignQuestionId(id);
        //若为部分公开则需添加关系内容
        if (Objects.requireNonNull(courseDesignQuestion.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            courseDesignQuestionAndSchoolDao.inserts(id, schoolIds);
        }
        //若本校公开 则添加题目和大学的中间表关系
        QuestionBank questionBank = questionBankService.find(Long.valueOf(courseDesignQuestion.getBankId()));
        if (Objects.requireNonNull(courseDesignQuestion.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            courseDesignQuestionAndSchoolDao.inserts(courseDesignQuestion.getId(), Collections.singletonList(questionBank.getSchoolId()));
        }
    }

    /**
     * 添加questionWork
     */
    private void insertQuestionWorks(CourseDesignQuestionDto CourseDesignQuestionDto) {
        //添加List
        if (Objects.nonNull(CourseDesignQuestionDto.getBeforeClass()) && !"".equals(CourseDesignQuestionDto.getBeforeClass())) {
            CourseDesignQuestionWork beforeClass = new CourseDesignQuestionWork();
            beforeClass.setName("beforeClass");
            beforeClass.setCourseDesignQuestionId(CourseDesignQuestionDto.getId());
            beforeClass.setContent(CourseDesignQuestionDto.getBeforeClass());
            courseDesignQuestionWorkDao.insert(beforeClass);
        }
        if (Objects.nonNull(CourseDesignQuestionDto.getOnClass()) && !"".equals(CourseDesignQuestionDto.getOnClass())) {
            CourseDesignQuestionWork onClass = new CourseDesignQuestionWork();
            onClass.setName("onClass");
            onClass.setCourseDesignQuestionId(CourseDesignQuestionDto.getId());
            onClass.setContent(CourseDesignQuestionDto.getOnClass());
            courseDesignQuestionWorkDao.insert(onClass);
        }
        if (Objects.nonNull(CourseDesignQuestionDto.getAfterClass()) && !"".equals(CourseDesignQuestionDto.getAfterClass())) {
            CourseDesignQuestionWork afterClass = new CourseDesignQuestionWork();
            afterClass.setName("afterClass");
            afterClass.setCourseDesignQuestionId(CourseDesignQuestionDto.getId());
            afterClass.setContent(CourseDesignQuestionDto.getAfterClass());
            courseDesignQuestionWorkDao.insert(afterClass);
        }
    }
}
