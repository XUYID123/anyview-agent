package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.EnumConstants;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.FileDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.service.*;
import com.anyview.scheme.service.excel.coursedesign.CourseDesignExcelAnalyseUtil;
import com.anyview.scheme.service.excel.coursedesign.GenerateCourseDesignQuestionsExcel;
import com.anyview.scheme.service.excel.coursedesign.processor.CourseDesignFileAndXmlProcessorUtil;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessor;
import com.anyview.scheme.util.*;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.google.common.collect.ImmutableMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.dom4j.DocumentException;
import org.dozer.DozerBeanMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.io.OutputStream;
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
    private PublicUtil publicUtil;

    @Resource
    private CourseDesignQuestionCompleteDao courseDesignQuestionCompleteDao;

    @Resource
    private CourseDesignQuestionAndSchoolDao courseDesignQuestionAndSchoolDao;

    @Resource
    private CompleteUtil completeUtil;

    @Resource
    private QuestionBankService questionBankService;

    @Resource
    private KnowledgePointDao knowledgePointDao;

    @Resource
    private CourseDesignQuestionAndKnowledgePointDao courseDesignQuestionAndKnowledgePointDao;

    @Resource
    private CourseDesignFileService courseDesignFileService;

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
            if ("basicRequirement".equals(courseDesignQuestionWork.getName())) {
                courseDesignQuestionDto.setBasicRequirement(courseDesignQuestionWork.getContent());
            }
            if ("testData".equals(courseDesignQuestionWork.getName())) {
                courseDesignQuestionDto.setTestData(courseDesignQuestionWork.getContent());
            }
            if ("selectContent".equals(courseDesignQuestionWork.getName())) {
                courseDesignQuestionDto.setSelectContent(courseDesignQuestionWork.getContent());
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
                CourseDesignQuestion courseDesignQuestion = mapper.map(questionDto, CourseDesignQuestion.class);
                courseDesignQuestionDao.update(courseDesignQuestion);
                //添加work
                courseDesignQuestionWorkDao.deleteByCourseDesignQuestionId(questionDto.getId());
                insertQuestionWorks(questionDto);
                //添加题目和大学的中间表关系
                updateSchoolAndQuestionRelation(courseDesignQuestion, schoolIds);
                updateNumber++;
            } else {
                //添加
                questionDto.setUpdatedUserData(userInfo);
                questionDto.setCreatedUserData(userInfo);
                //找不到同名的题目则过滤 并添加入数据库的列表中去
                DozerBeanMapper mapper = new DozerBeanMapper();
                CourseDesignQuestion courseDesignQuestion = mapper.map(questionDto, CourseDesignQuestion.class);
                courseDesignQuestionDao.insert(courseDesignQuestion);
                questionDto.setId(courseDesignQuestion.getId());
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

    @Override
    public void saveQuestion(CourseDesignQuestionDto courseDesignQuestionDto) {
        if (courseDesignQuestionDto.getType() != 1) {
            throw new RuntimeException("题型有误，应为课程设计题");
        }
        // 检查知识点权重和是否为1
        Double weight = 0.0;
        for (KnowledgePoint knowledgePoint : courseDesignQuestionDto.getKnowledgePointList()) {
            weight += knowledgePoint.getWeight();
        }
        if (weight != 1.0) {
            throw new RuntimeException("知识点权重和不为1");
        }
        // 将课程设计Dto对象映射为课程设计题对象
        DozerBeanMapper mapper = new DozerBeanMapper();
        CourseDesignQuestion courseDesignQuestion = mapper.map(courseDesignQuestionDto, CourseDesignQuestion.class);
        // 无论是添加还是更新都要赋值的属性
        // 1.当前用户信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        // 2.公开级别
        courseDesignQuestion.setPublicLevel(publicUtil.getRealPublicLevel(courseDesignQuestionDto.getPublicLevel(), courseDesignQuestionDto.getSchoolIds()));
        // 获取文件dto 生成xml字符串,并存储到courseDesign的files里
        FileAndXmlProcessor<CourseDesignQuestionDto> xmlMaker = CourseDesignFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(courseDesignQuestionDto.getLanguage());
        xmlMaker.checkAndGetValidFileDtos(courseDesignQuestionDto.getFiles(), courseDesignQuestion.getName());
        xmlMaker.makeXml(courseDesignQuestionDto, courseDesignQuestionDto.getFiles());
        courseDesignQuestion.setQuestionContent(courseDesignQuestionDto.getQuestionContent());
        // 判断该课程设计题在题库中是否有重名现象
        // 获取题库中的题目信息
        Map<String, Object> params = new HashMap<>(2);
        params.put("bankId", courseDesignQuestionDto.getBankId());
        params.put("name", courseDesignQuestionDto.getName());
        CourseDesignQuestion findCourseDesign = super.find(params);
        // 获取要操作的课程设计题id
        Long courseDesignId = courseDesignQuestionDto.getId();
        // 判断是否重名,在同一个题库里找到了相同的名称的题目且它们的id不同，即为重名
        if (findCourseDesign != null && !findCourseDesign.getId().equals(courseDesignId)) {
            throw new RuntimeException("该题库已存在名为[" + courseDesignQuestion.getName() + "]的题目");
        }

        if (courseDesignQuestion.getId() != null) {
            // 说明是已经存在数据库的题目，执行更新操作
            // 设置当前更新者信息
            courseDesignQuestion.setUpdatedUserData(userInfo);
            // 更新数据库信息
            courseDesignQuestionDao.update(courseDesignQuestion);
            // 删除原有的courseDesignWork
            courseDesignQuestionWorkDao.deleteByCourseDesignQuestionId(courseDesignQuestion.getId());
            // 插入新的courseDesignWork
            insertQuestionWorks(courseDesignQuestionDto);
            // 删除原有的代码补全
            courseDesignQuestionCompleteDao.deleteByCourseDesignQuestionId(courseDesignQuestionDto.getId());
        } else {
            // 执行新增操作
            // 设置当前更新者信息
            courseDesignQuestion.setUpdatedUserData(userInfo);
            // 设置当前创建者信息,创建者和更新者是同一个人
            courseDesignQuestion.setCreatedUserData(userInfo);
            // 写入数据库
            courseDesignQuestionDao.insert(courseDesignQuestion);
            // Dto设置新的id
            courseDesignQuestionDto.setId(courseDesignQuestion.getId());
            // 插入新的courseDesignWork
            insertQuestionWorks(courseDesignQuestionDto);
        }
        // TODO：将课程设计题中的英文(不包含C语言关键字，XXX.cpp,课后复习中的Anyview)提取出来存到map，此处代码暂时复用实验题
        Map<String, Integer> map = completeUtil.labFindWord(
                courseDesignQuestionDto.getBasicRequirement(),
                courseDesignQuestionDto.getTestData(),
                courseDesignQuestionDto.getSelectContent(),
                courseDesignQuestionDto.getSubject());
        if (map != null) {
            // 存到表里
            CourseDesignQuestionComplete courseDesignComplete = new CourseDesignQuestionComplete();
            Set<String> set = map.keySet();
            for (String value : set) {
                courseDesignComplete.setValue(value);
                courseDesignComplete.setScore(map.get(value));
                courseDesignComplete.setCourseDesignQuestionId(courseDesignQuestion.getId());
                courseDesignQuestionCompleteDao.insert(courseDesignComplete);
            }
        }
        // 更新学校题目关系
        updateSchoolAndQuestionRelation(courseDesignQuestion, courseDesignQuestionDto.getSchoolIds());
        // 先删除该题目对应的所有知识点关系后添加知识点
        updateCourseDesignQuestionAndKnowledgePoint(courseDesignQuestion.getId(), courseDesignQuestionDto.getKnowledgePointList());
    }

    @Override
    public PageInfo<CourseDesignQuestion> findPageAnother(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        AnyviewPageable pageable = new AnyviewPageable(pageNumber, pageSize, params);
        // 判断是否可分页
        if (pageable.isPageable()) {
            PageHelper.startPage(pageable.getPageNumber(), pageable.getPageSize());
        }

        List<CourseDesignQuestion> questionList = courseDesignQuestionDao.findByPageAnother(pageable.getParams());
        // 判断题目是否被选中
        if (params.get("questionBankName") != null && !Objects.equals(params.get("questionBankName"), "") && params.get("schemeId") != null) {
            // 前提是参数中的questionBankName和schemeId不为空
            Set<Long> questionIdsInScheme = courseDesignQuestionDao.findIdBySchemeId((Long) params.get("schemeId"));
            questionList.forEach(courseDesignQuestion -> {
                if (questionIdsInScheme.contains(courseDesignQuestion.getId())) {
                    courseDesignQuestion.setSelected(true);
                }
            });
        }
        return new AnyviewPageInfo<>(questionList);
    }

    @Override
    public PageInfo<CourseDesignQuestionDto> findSimpleCourseDesignQuestionByPage(Integer pageNumber, Integer pageSize, HashMap<String, Object> params) {
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, params);
        // 判断是否可分页
        if (anyviewPageable.isPageable()) {
            // 开始分页
            PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
        }
        // 查询题目
        List<CourseDesignQuestion> courseDesignQuestions = courseDesignQuestionDao.findSimpleCourseDesignQuestionByPage(params);
        PageInfo<CourseDesignQuestion> pageInfo = new PageInfo<>(courseDesignQuestions);
        List<CourseDesignQuestionDto> courseDesignQuestionDtos = new LinkedList<>();
        // 遍历题库内的课程设计题
        for (CourseDesignQuestion courseDesignQuestion : courseDesignQuestions) {
            // 获取题目关联学校名称
            List<String> publicSchools = courseDesignQuestionAndSchoolDao.getNameByCourseDesignId(courseDesignQuestion.getId());
            // 将CourseDesignQuestion映射为CourseDesignQuestionDto
            DozerBeanMapper mapper = new DozerBeanMapper();
            CourseDesignQuestionDto courseDesignQuestionDto = mapper.map(courseDesignQuestion, CourseDesignQuestionDto.class);
            // 为Dto添加学校信息
            courseDesignQuestionDto.setSpecificSchools(publicSchools);
            // 获取相关知识点集合名称
            List<String> knowledgePointNames = courseDesignQuestionAndKnowledgePointDao.getKnowledgePointNameByCourseDesignQuestionId(courseDesignQuestion.getId());
            // 拼接知识点集合并添加到Dto中
            courseDesignQuestionDto.setKnowledgePointNames(StringUtils.join(knowledgePointNames, ","));
            // 属性设置完毕，保存到集合中
            courseDesignQuestionDtos.add(courseDesignQuestionDto);
        }
        // 转为分页对象
        AnyviewPageInfo<CourseDesignQuestionDto> courseDesignQuestionPageInfo = new AnyviewPageInfo<>(courseDesignQuestionDtos);
        courseDesignQuestionPageInfo.setTotal(pageInfo.getTotal());
        return courseDesignQuestionPageInfo;
    }

    @Override
    public void getCourseDesignQuestionExcelFromBankId(OutputStream outputStream, Long bankId) {
        GenerateCourseDesignQuestionsExcel.generate(outputStream, courseDesignQuestionDao.findSimpleCourseDesignQuestionByBankId(bankId));
    }

    @Override
    public List<FileDto> getFileDtoFromFileAccordingToLanguage(List<MultipartFile> multipartFiles, List<Date> lastUpdateDates, Integer language) {
        try {
            // 判断文件是否有内容
            if (multipartFiles.size() == 0) {
                throw new RuntimeException("文件内容长度为空");
            }
            List<FileDto> fileDtos = new LinkedList<>();
            // 确保语言类型为C语言并获取processor
            FileAndXmlProcessor<CourseDesignQuestionDto> fileAndXmlProcessor = CourseDesignFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(language);
            // 遍历文件内容并将数据保存到fileDtos
            for (int i = 0; i < multipartFiles.size(); i++) {
                fileDtos.add(fileAndXmlProcessor.getFileValue(multipartFiles.get(i).getOriginalFilename(),
                                lastUpdateDates.get(i),
                                multipartFiles.get(i).getInputStream()));
            }
            return fileDtos;
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统异常");
        }
    }

    @Override
    public JSONObject saveFile(MultipartFile multipartFile, Long exerciseId) {
        return courseDesignFileService.saveFile(multipartFile,exerciseId);
    }

    @Override
    public String deleteFile(Long exerciseId) {
       courseDesignFileService.deleteFile(exerciseId);
        return "删除成功";
    }

    /**
     * 添加或更新题目时先删除知识点再添加知识点
     */
    private void updateCourseDesignQuestionAndKnowledgePoint(Long courseDesignQuestionId, List<KnowledgePoint> knowledgePoints) {
        // 删除原有知识点-题目关系
        courseDesignQuestionAndKnowledgePointDao.deleteByCourseDesignQuestionId(courseDesignQuestionId);
        // 判断知识点是否合理
        knowledgePointService.knowledgePointsIsExist(knowledgePoints);
        // 添加知识点-题目关系
        if (knowledgePoints.size() > 0) {
            courseDesignQuestionAndKnowledgePointDao.insertList(courseDesignQuestionId, knowledgePoints);
        }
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
    private void updateQuestionAndKnowledgePoint(Long courseDesignQuestionId, List<KnowledgePoint> knowledgePoints) {
        //删除久的知识点和题目关系
        courseDesignQuestionAndKnowledgePointDao.deleteByCourseDesignQuestionId(courseDesignQuestionId);
        //判断知识点是否合理
        knowledgePointService.knowledgePointsIsExist(knowledgePoints);
        //添加知识点关系
        if (knowledgePoints.size() > 0) {
            courseDesignQuestionAndKnowledgePointDao.insertList(courseDesignQuestionId, knowledgePoints);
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
        if (Objects.nonNull(CourseDesignQuestionDto.getBasicRequirement()) && !"".equals(CourseDesignQuestionDto.getBasicRequirement())) {
            CourseDesignQuestionWork basicRequirement = new CourseDesignQuestionWork();
            basicRequirement.setName("basicRequirement");
            basicRequirement.setCourseDesignQuestionId(CourseDesignQuestionDto.getId());
            basicRequirement.setContent(CourseDesignQuestionDto.getBasicRequirement());
            courseDesignQuestionWorkDao.insert(basicRequirement);
        }
        if (Objects.nonNull(CourseDesignQuestionDto.getTestData()) && !"".equals(CourseDesignQuestionDto.getTestData())) {
            CourseDesignQuestionWork testData = new CourseDesignQuestionWork();
            testData.setName("testData");
            testData.setCourseDesignQuestionId(CourseDesignQuestionDto.getId());
            testData.setContent(CourseDesignQuestionDto.getTestData());
            courseDesignQuestionWorkDao.insert(testData);
        }
        if (Objects.nonNull(CourseDesignQuestionDto.getSelectContent()) && !"".equals(CourseDesignQuestionDto.getSelectContent())) {
            CourseDesignQuestionWork selectContent = new CourseDesignQuestionWork();
            selectContent.setName("selectContent");
            selectContent.setCourseDesignQuestionId(CourseDesignQuestionDto.getId());
            selectContent.setContent(CourseDesignQuestionDto.getSelectContent());
            courseDesignQuestionWorkDao.insert(selectContent);
        }
    }
}
