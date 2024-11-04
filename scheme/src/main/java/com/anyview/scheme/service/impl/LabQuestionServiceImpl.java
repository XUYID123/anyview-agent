package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionEnum;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.LabQuestionService;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.excel.codequestion.GenerateQuestionsExcel;
import com.anyview.scheme.service.excel.codequestion.processor.FileAndXmlProcessorUtil;
import com.anyview.scheme.service.excel.labquestion.GenerateLabQuestionsExcel;
import com.anyview.scheme.service.excel.labquestion.LabQuestionExcelAnalyseUtil;
import com.anyview.scheme.service.excel.labquestion.LabHtmlFileUtil;
import com.anyview.scheme.service.excel.labquestion.processor.LabCFileAndXmlProcessor;
import com.anyview.scheme.service.excel.labquestion.processor.LabFileAndXmlProcessorUtil;
import com.anyview.scheme.util.*;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessor;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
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
 * 实验题的service
 * @author fzw
 * @date 2022-05-10 14:48
 */
@Slf4j
@Transactional
@Service
public class LabQuestionServiceImpl  extends BaseServiceImpl<Long, LabQuestion> implements LabQuestionService {

    @Resource
    private QuestionBankService questionBankService;
    @Resource
    private QuestionBankDao questionBankDao;
    @Resource
    private LabQuestionDao labQuestionDao;
    @Resource
    private LabQuestionAndSchoolDao labQuestionAndSchoolDao;
    @Resource
    private LabQuestionAndKnowledgePointDao labQuestionAndKnowledgePointDao;
    @Resource
    private LabPracticeContentDao labPracticeContentDao;
    @Resource
    private LabQuestionWorkDao labQuestionWorkDao;
    @Resource
    private LabSchemeContentDao labSchemeContentDao;
    @Resource
    private KnowledgePointDao knowledgePointDao;
    @Resource
    private KnowledgePointService knowledgePointService;
    @Resource
    private PracticeQuestionDao practiceQuestionDao;
    @Resource
    private PracticeQuestionService practiceQuestionService;
    @Resource
    private PracticeContentDao practiceContentDao;
    @Resource
    private PracticeExerciseDao practiceExerciseDao;
    @Resource
    private OptionSelectDao optionSelectDao;
    @Resource
    private PublicUtil publicUtil;
    @Resource
    private LabCompleteDao labCompleteDao;
    @Resource
    private CompleteUtil completeUtil;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = labQuestionDao;
    }




    /**
     * 实验题不使用物理外键，手动删除关联信息，
     */
    @Override
    public Long deleteAll(List<Long> ids) {
        //检验该用户是否有写的权限

        for (Long id : ids) {
            List<LabSchemeContent> labSchemeContents = labSchemeContentDao.findByParams(ImmutableMap.of("questionId",id));
            if (labSchemeContents.size()!=0) {
                throw new RuntimeException("该实验题关联了练习题，无法删除");
            }
        }
        //关联
        for (Long id : ids ) {
            //删除练习题
            List<LabPracticeContent> labPracticeContents = labPracticeContentDao.findByLabQuestionId(id);
            for (LabPracticeContent labPracticeContent : labPracticeContents) {
                practiceQuestionDao.delete(labPracticeContent.getPracticeQuestionId());
            }
            //删除题目的代码补全
            labCompleteDao.deleteByLabQuestionId(id);
        }
        return super.deleteAll(ids);
    }


    @Override
    public void getLabQuestionExcelFromBankId(OutputStream outputStream, Long bankId) {
        GenerateLabQuestionsExcel.generate(outputStream, labQuestionDao.findSimpleLabQuestionByBankId(bankId));
    }

    @Override
    public LabQuestionDto getLabQuestionFromExcel(MultipartFile excel, Integer language) {

        //判断文件是否为excel文件
        String xlsExcel = "xls";
        String xlsxExcel = "xlsx";
        if (!ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()),xlsExcel) &&
                !ZipFileUtil.isType(Objects.requireNonNull(excel.getOriginalFilename()),xlsxExcel)) {
            throw new RuntimeException("传入的文件不是excel文件,获取题目信息失败");
        }
        try {
            //解析获取文件
            LabQuestionDto labQuestionDto = LabQuestionExcelAnalyseUtil.invoke(excel.getInputStream());
            //判断与前端传递的语言是否相同
            if (language != null && !language.equals(labQuestionDto.getLanguage())) {
                throw new RuntimeException("不允许导入不同的编程语言的Excel");
            }
            //查找该题目对应知识点的具体内容
            List<KnowledgePoint> knowledgePointList = labQuestionDto.getKnowledgePointList();
            labQuestionDto.setKnowledgePointList(knowledgePointService.setKnowledgePointByNumbers(knowledgePointList));
            return labQuestionDto;
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("获取excel中题目信息出现系统异常");
        }
    }

    @Override
    public void saveQuestion(LabQuestionDto labQuestionDto) throws JsonProcessingException {
        Long questionId = labQuestionDto.getId();
        //转换
        DozerBeanMapper mapper = new DozerBeanMapper();
        LabQuestion labQuestion = mapper.map(labQuestionDto,LabQuestion.class);
        //无论更新还是添加都需要赋值的信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        labQuestion.setPublicLevel(publicUtil.getRealPublicLevel(labQuestionDto.getPublicLevel(),labQuestionDto.getSchoolIds()));
        //获取文件dto 生成xml字符串,并存储到question的files里
        FileAndXmlProcessor<LabQuestionDto> xmlMaker = LabFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(labQuestionDto.getLanguage());
        xmlMaker.checkAndGetValidFileDtos(labQuestionDto.getFiles(),labQuestion.getName());
        xmlMaker.makeXml(labQuestionDto,labQuestionDto.getFiles());
        labQuestion.setQuestionContent(labQuestionDto.getQuestionContent());
        //判断题目在题库中是否有重名现象
        Map<String,Object> prams = new HashMap<>(2);
        prams.put("bankId",labQuestionDto.getBankId());
        prams.put("name",labQuestionDto.getName());
        LabQuestion findQuestion = super.find(prams);
        //判断是否重复
        if (findQuestion != null && !findQuestion.getId().equals(questionId)) {
            throw new RuntimeException("该题库已存在名为["+labQuestion.getName()+"]的题目");
        }

        if (labQuestion.getId() != null) {
            //更新
            labQuestion.setUpdatedUserData(userInfo);
            labQuestionDao.update(labQuestion);
            labQuestionWorkDao.deleteByLabQuestionId(labQuestionDto.getId());
            insertQuestionWorks(labQuestionDto);
            //删除原来的代码补全
            labCompleteDao.deleteByLabQuestionId(labQuestionDto.getId());
        } else {
            //添加
            labQuestion.setUpdatedUserData(userInfo);
            labQuestion.setCreatedUserData(userInfo);
            labQuestionDao.insert(labQuestion);
            labQuestionDto.setId(labQuestion.getId());
            insertQuestionWorks(labQuestionDto);
        }
        //todo: 分词
        Map<String, Integer> map = completeUtil.labFindWord(labQuestionDto.getBeforeClass(),
                labQuestionDto.getOnClass(),labQuestionDto.getAfterClass(),labQuestionDto.getSubject());
        if (map!=null) {
            //存到表里
            LabComplete labComplete = new LabComplete();
            Set<String> set = map.keySet();
            for (String value : set) {
                labComplete.setValue(value);
                labComplete.setScore(map.get(value));
                labComplete.setQuestionId(labQuestion.getId());
                labCompleteDao.insert(labComplete);
            }
        }
        //解析并添加练习题
        LabHtmlFileUtil.parseLabPracticeQuestions(labQuestionDto);
        QuestionBank questionBank = questionBankService.findDetailQuestionBank(labQuestionDto.getBankId());
        updatePracticeQuestions(labQuestionDto,questionBank,questionBank.getSchoolIds());
        //更新题目学校关系
        updateSchoolAndQuestionRelation(labQuestion,labQuestionDto.getSchoolIds());
        //先删除该题目所对应的所有知识点关系后添加知识点
        updateQuestionAndKnowledgePoint(labQuestion.getId(), labQuestionDto.getKnowledgePointList());
    }


    @Override
    public Integer saveQuestions(QuestionBank questionBank, List<Long> schoolIds, List<LabQuestionDto> questions) throws JsonProcessingException {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //根据题库id获取数据库中题目列表
        Map<String,Object> params = new HashMap<>(1);
        params.put("bankId",questionBank.getId());
        List<LabQuestion> questionsInDb = labQuestionDao.findByParams(params);
        //把名称添加到set
        Set<String> questionNamesInDb = questionsInDb.stream().map(LabQuestion::getName).collect(Collectors.toSet());

        Integer updateNumber = 0;
        //遍历每一个要更新或添加的题目，如果题目名称在题库出现，则更新，否者添加
        for (LabQuestionDto questionDto : questions) {
            if (questionNamesInDb.contains(questionDto.getName())) {
                //更新
                questionDto.setUpdatedUserData(userInfo);
                //获取需要更新的题目的id 并进行赋值
                Map<String,Object> findUpdateQuestionParams = ImmutableMap.of("bankId",questionBank.getId(),
                        "name",questionDto.getName());
                Long findUpdateQuestionId = labQuestionDao.findByParams(findUpdateQuestionParams).get(0).getId();
                questionDto.setId(findUpdateQuestionId);
                DozerBeanMapper mapper = new DozerBeanMapper();
                LabQuestion labQuestion = mapper.map(questionDto,LabQuestion.class);
                labQuestionDao.update(labQuestion);
                //添加word
                labQuestionWorkDao.deleteByLabQuestionId(questionDto.getId());
                insertQuestionWorks(questionDto);
                //添加题目和大学的中间表关系
                updateSchoolAndQuestionRelation(labQuestion,schoolIds);
                updateNumber++;
                //删除原来的代码补全
                labCompleteDao.deleteByLabQuestionId(questionDto.getId());
            } else {
                //添加
                questionDto.setUpdatedUserData(userInfo);
                questionDto.setCreatedUserData(userInfo);
                //找不到同名的题目则过滤 并添加入数据库的列表中去
                DozerBeanMapper mapper = new DozerBeanMapper();
                LabQuestion labQuestion = mapper.map(questionDto,LabQuestion.class);
                labQuestionDao.insert(labQuestion);
                questionDto.setId(labQuestion.getId());
                //添加work
                insertQuestionWorks(questionDto);
                //若部分公开 则添加题目和大学的中间表关系
                if (Objects.requireNonNull(questionDto.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
                    labQuestionAndSchoolDao.inserts(questionDto.getId(),schoolIds);
                }
                //若本校公开 则添加题目和大学的中间表关系
                if (Objects.requireNonNull(questionDto.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
                    labQuestionAndSchoolDao.inserts(questionDto.getId(),Collections.singletonList(questionBank.getSchoolId()));
                }
            }
        }

        //todo: 分词
        LabComplete labComplete = new LabComplete();
        for (LabQuestionDto question : questions) {
            Map<String, Integer> map = completeUtil.labFindWord(question.getBeforeClass(), question.getOnClass(),
                    question.getAfterClass(), question.getSubject());
            if (map != null) {
                //存到表里
                Set<String> set = map.keySet();
                for (String value : set) {
                    labComplete.setValue(value);
                    labComplete.setScore(map.get(value));
                    labComplete.setQuestionId(question.getId());
                    labCompleteDao.insert(labComplete);
                }
            }
        }

        //添加知识点关系
        for (LabQuestionDto question : questions) {
            List<KnowledgePoint> knowledgePoints = question.getKnowledgePointList();
            setKnowledgePointIdByNumber(knowledgePoints);
            updateQuestionAndKnowledgePoint(question.getId(), knowledgePoints);
        }
        //更新实验题中的练习题
        for (LabQuestionDto question : questions) {
            updatePracticeQuestions(question,questionBank,schoolIds);
        }
        return updateNumber;
    }

    /**
     * 更新实验题中的练习题
     * -没有则添加
     * -有则更新
     * -不在关联该实验题的练习题就删除
     */
    private void updatePracticeQuestions(LabQuestionDto labQuestion,QuestionBank questionBank,List<Long> schoolIds) throws JsonProcessingException {
        //获取该实验题id中所有练习题名称
        List<String> practiceQuestionNames = practiceQuestionDao.findNamesByLabQuestionId(labQuestion.getId());
        Set<String> nameSet = new HashSet<>(practiceQuestionNames);
        //需要更新的练习题列表
        List<PracticeQuestionDto> updatePracticeQuestions = new ArrayList<>();
        //需要插入的练习题列表
        List<PracticeQuestionDto> insertPracticeQuestions = new ArrayList<>();
        if(labQuestion.getPracticeQuestions()!=null){
            for (PracticeQuestionDto practiceQuestion : labQuestion.getPracticeQuestions()) {
                if (nameSet.contains(practiceQuestion.getName())) {
                    updatePracticeQuestions.add(practiceQuestion);
                    nameSet.remove(practiceQuestion.getName());
                } else {
                    insertPracticeQuestions.add(practiceQuestion);
                }
            }
        }
        //删除
        if (nameSet.size() != 0) {
            List<Long> deleteIds = practiceQuestionDao.findIdsByNamesAndLabQuestionId(new ArrayList<>(nameSet),labQuestion.getId());
            practiceExerciseDao.deleteByPracticeQuestionIds(deleteIds);
            practiceQuestionService.deletes(deleteIds);
        }
        //添加
        if (insertPracticeQuestions.size() != 0) {
            for (PracticeQuestionDto practiceQuestion : insertPracticeQuestions) {
                insertPracticeQuestionInLabQuestion(practiceQuestion,labQuestion,questionBank,schoolIds);
            }
            List<LabPracticeContent> insertLabPracticeContents = getLabPracticeContents(insertPracticeQuestions,labQuestion.getId());
            labPracticeContentDao.insertBatch(insertLabPracticeContents);
        }
        //更新
        for (PracticeQuestionDto practiceQuestion : updatePracticeQuestions) {
            Long id = practiceQuestionDao.findIdByNameAndLabQuestionId(practiceQuestion.getName(),labQuestion.getId());
            practiceQuestion.setId(id);
            //获取旧题目类型,和选择题数目
            Integer oldType = practiceQuestionDao.findType(id);
            Integer oldOptionsNumber = optionSelectDao.findOptionsNumberByQuestionId(id);
            practiceQuestionService.updateOrInsert(practiceQuestion);
            //更新exercise
            if (needInitialize(practiceQuestion,oldType,oldOptionsNumber)) {
                updatedExercises(practiceQuestion);
            }
        }
        List<LabPracticeContent> updatedLabPracticeContents = getLabPracticeContents(updatePracticeQuestions,labQuestion.getId());
        for (LabPracticeContent labPracticeContent : updatedLabPracticeContents) {
            labPracticeContentDao.update(labPracticeContent);
        }
    }

    private List<LabPracticeContent> getLabPracticeContents(List<PracticeQuestionDto> practiceQuestionDtos,Long labQuestionId) {
        return  practiceQuestionDtos.stream().map(p -> {
            LabPracticeContent labPracticeContent = new LabPracticeContent();
            labPracticeContent.setLabQuestionId(labQuestionId);
            labPracticeContent.setPracticeQuestionId(p.getId());
            labPracticeContent.setOrder(p.getOrder());
            labPracticeContent.setPoint(p.getPoint());
            return labPracticeContent;
        }).collect(Collectors.toList());
    }

    /**
     * 更新学生答案
     * 题型改变直接变为原始值
     * 填空题-》填空题 exercise不变
     * 选择题-》选择题 题目数目不变，则答案保留，题目类型改变，则变为初始值x
     */
    private void updatedExercises(PracticeQuestionDto practiceQuestion) {
        // TODO: 待定--注意这里分数也要初始化，还有练习状态等
        //是否由选项
        if (practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue()) ||
                practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())) {
            String exerciseJson = Arrays.toString(new boolean[practiceQuestion.getOptionSelects().size()]);
            practiceExerciseDao.updateExerciseByPracticeQuestionId(practiceQuestion.getId(), exerciseJson);
        } else {
            practiceExerciseDao.updateExerciseByPracticeQuestionId(practiceQuestion.getId(), "");
        }
    }
    /** 判断一个练习题做题数据是否需要初始化 */
    private boolean needInitialize(PracticeQuestionDto practiceQuestion, Integer oldType, Integer oldSelectNumber) {
        //判断一道练习题答案是否需要更新
        //类型不同需要初始化
        if (!practiceQuestion.getType().equals(oldType)) {
            return true;
        }
        //选择题选项数目不同需要初始化
        if (practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())
                || practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue())) {
            //检验题目数量
            return practiceQuestion.getOptionSelects().size() != oldSelectNumber;
        }
        return false;
    }

    /** 添加一个练习题 */
    private void insertPracticeQuestionInLabQuestion(PracticeQuestionDto practiceQuestionDto, LabQuestionDto labQuestion, QuestionBank questionBank,List<Long> schoolIds) throws JsonProcessingException {
        //添加必要信息
        practiceQuestionDto.setBankId(questionBank.getId());
        practiceQuestionDto.setChapter(labQuestion.getChapter());
        practiceQuestionDto.setPublicLevel(questionBank.getPublicLevel());
        practiceQuestionDto.setSpecificSchoolIds(schoolIds);
        //添加练习题
        practiceQuestionService.updateOrInsert(practiceQuestionDto);
    }

    @Override
    public Long insertOrUpdatePracticeQuestionInLabQuestion(Long labQuestionId, PracticeQuestionDto practiceQuestion) throws JsonProcessingException {
        //判断更新还是插入
        LabQuestionDto labQuestion = findLabQuestionDto(labQuestionId);
        //添加必要信息
        if (Objects.isNull(practiceQuestion.getId())) {
            practiceQuestion.setName(getPracticeQuestionNextName(labQuestion.getName()));
        }
        practiceQuestion.setBankId(labQuestion.getBankId());
        practiceQuestion.setChapter(labQuestion.getChapter());
        practiceQuestion.setDifficulty(labQuestion.getDifficulty());
        practiceQuestion.setPublicLevel(labQuestion.getPublicLevel());
        practiceQuestion.setSpecificSchoolIds(labQuestion.getSchoolIds());
        practiceQuestionService.updateOrInsert(practiceQuestion);
        //获取练习题添加关联
        LabPracticeContent labPracticeContent = new LabPracticeContent();
        labPracticeContent.setLabQuestionId(labQuestionId);
        labPracticeContent.setPracticeQuestionId(practiceQuestion.getId());
        labPracticeContent.setPoint(practiceQuestion.getPoint());
        //添加或修改关系
        if (Objects.isNull(practiceQuestion.getId())) {
            labPracticeContentDao.insertBatch(Collections.singletonList(labPracticeContent));
        } else {
            labPracticeContentDao.deleteByLabQuestionIdAndPracticeQuestionId(labQuestionId,practiceQuestion.getId());
            labPracticeContentDao.insertBatch(Collections.singletonList(labPracticeContent));
        }
        return practiceQuestion.getId();

    }


    @Override
    public LabQuestionDto findLabQuestionDto(Long id) {
        LabQuestion labQuestion = super.find(id);
        DozerBeanMapper mapper = new DozerBeanMapper();
        LabQuestionDto labQuestionDto = mapper.map(labQuestion,LabQuestionDto.class);
        //获取关联知识点
        List<KnowledgePoint> knowledgePoints = labQuestionAndKnowledgePointDao.findKnowledgePointByLabQuestionId(labQuestion.getId());
        labQuestionDto.setKnowledgePointList(knowledgePoints);
        //设置公开学校id
        List<Long> schoolIds = labQuestionAndSchoolDao.getIdByLabQuestionId(id);
        labQuestionDto.setSchoolIds(schoolIds);
        //设置公开学校名称
        List<String> schoolNames = labQuestionAndSchoolDao.getNameByLabQuestionId(id);
        labQuestionDto.setSpecificSchools(schoolNames);
        //解析xml字符串获取文件内容
        try {
            FileAndXmlProcessor<LabQuestionDto> processor = LabFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(labQuestion.getLanguage());
            List<FileDto> fileDtos = processor.getFiles(labQuestion.getQuestionContent());
            Collections.sort(fileDtos);
            labQuestionDto.setFiles(fileDtos);
        } catch (DocumentException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统解析文件异常");
        }
        //添加labQuestionWork
        setLabQuestionWorks(labQuestionDto);
        return labQuestionDto;
    }

    /**
     * 获取并添加beforeClass,onClass,afterClass到题目中
     */
    private void setLabQuestionWorks(LabQuestionDto labQuestionDto) {
        //通过labQuestionId获取所有工作
        List<LabQuestionWork> labQuestionWorks = labQuestionWorkDao.findByLabQuestionId(labQuestionDto.getId());
        for(LabQuestionWork labQuestionWork : labQuestionWorks) {
            if ("beforeClass".equals(labQuestionWork.getName())) {
                labQuestionDto.setBeforeClass(labQuestionWork.getContent());
            }
            if ("onClass".equals(labQuestionWork.getName())) {
                labQuestionDto.setOnClass(labQuestionWork.getContent());
            }
            if ("afterClass".equals(labQuestionWork.getName())) {
                labQuestionDto.setAfterClass(labQuestionWork.getContent());
            }
        }
    }


    /**
     * 判断文件类型是否是zip
     */
    private void isZipType(MultipartFile file) {
        boolean flag = SchemeFileUtil.isFileType(Objects.requireNonNull(file.getOriginalFilename()),"zip","7z");
        if (!flag) {
            throw new RuntimeException("文件类型不是压缩包类型");
        }
    }


    /** 更新学校和题目关系 （先删除再增加）*/
    private void updateSchoolAndQuestionRelation(LabQuestion labQuestion,List<Long> schoolIds) {
        Long id = labQuestion.getId();
        labQuestionAndSchoolDao.deleteByLabQuestionId(id);
        //若为部分公开则需添加关系内容
        if (Objects.requireNonNull(labQuestion.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            labQuestionAndSchoolDao.inserts(id, schoolIds);
        }
        //若本校公开 则添加题目和大学的中间表关系
        QuestionBank questionBank = questionBankService.find(labQuestion.getBankId());
        if (Objects.requireNonNull(labQuestion.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            labQuestionAndSchoolDao.inserts(labQuestion.getId(), Collections.singletonList(questionBank.getSchoolId()));
        }
    }


    /**
     * 增改题目的时候先删除知识点后再添加知识点
     */
    private void updateQuestionAndKnowledgePoint(Long labQuestionId,List<KnowledgePoint> knowledgePoints) {
        //删除久的知识点和题目关系
        labQuestionAndKnowledgePointDao.deleteByLabQuestionId(labQuestionId);
        //判断知识点是否合理
        knowledgePointService.knowledgePointsIsExist(knowledgePoints);
        //添加知识点关系
        if (knowledgePoints.size() > 0 ){
            labQuestionAndKnowledgePointDao.insertList(labQuestionId,knowledgePoints);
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
     * 添加questionWork
     */
    private void insertQuestionWorks(LabQuestionDto labQuestionDto) {
        //添加List
        if(Objects.nonNull(labQuestionDto.getBeforeClass()) && !"".equals(labQuestionDto.getBeforeClass())) {
            LabQuestionWork beforeClass = new LabQuestionWork();
            beforeClass.setName("beforeClass");
            beforeClass.setLabQuestionId(labQuestionDto.getId());
            beforeClass.setContent(labQuestionDto.getBeforeClass());
            labQuestionWorkDao.insert(beforeClass);
        }
        if(Objects.nonNull(labQuestionDto.getOnClass()) && !"".equals(labQuestionDto.getOnClass())) {
            LabQuestionWork onClass = new LabQuestionWork();
            onClass.setName("onClass");
            onClass.setLabQuestionId(labQuestionDto.getId());
            onClass.setContent(labQuestionDto.getOnClass());
            labQuestionWorkDao.insert(onClass);
        }
        if(Objects.nonNull(labQuestionDto.getAfterClass()) && !"".equals(labQuestionDto.getAfterClass())) {
            LabQuestionWork afterClass = new LabQuestionWork();
            afterClass.setName("afterClass");
            afterClass.setLabQuestionId(labQuestionDto.getId());
            afterClass.setContent(labQuestionDto.getAfterClass());
            labQuestionWorkDao.insert(afterClass);
        }
    }

    @Override
    public PageInfo<LabQuestion> findPageAnother(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        AnyviewPageable pageable=new AnyviewPageable(pageNumber,pageSize,params);
        if (pageable.isPageable()) {
            PageHelper.startPage(pageable.getPageNumber(), pageable.getPageSize());
        }

        List<LabQuestion> questionList = labQuestionDao.findByPageAnother(pageable.getParams());
        //判断是否已选择
        if (params.get("questionBankName") != null && !Objects.equals(params.get("questionBankName"), "") && params.get("schemeId") != null) {
            Set<Long> questionIdsInScheme = labQuestionDao.findIdBySchemeId((Long) params.get("schemeId"));
            questionList.forEach(labQuestion -> {
                if (questionIdsInScheme.contains(labQuestion.getId())) {
                    labQuestion.setSelected(true);
                }
            });
        }
        return new AnyviewPageInfo<>(questionList);
    }

    @Override
    public AnyviewPageInfo<LabQuestionDto> findSimpleLabQuestionByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        //添加user来进行过滤
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, params);
        if (anyviewPageable.isPageable()) {
            PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
        }
        List<LabQuestion> labQuestions = labQuestionDao.findSimpleLabQuestionByPage(params);
        if (labQuestions.isEmpty()) {
            throw new RuntimeException("该题库无题目或非本人创建的非公开题库，无法查看");
        }
        PageInfo<LabQuestion> pageInfo = new PageInfo<>(labQuestions);
        List<LabQuestionDto> labQuestionDtos = new LinkedList<>();
        for (LabQuestion labQuestion : labQuestions) {
            //添加学校
            List<String> publicSchools = labQuestionAndSchoolDao.getNameByLabQuestionId(labQuestion.getId());
            DozerBeanMapper mapper = new DozerBeanMapper();
            LabQuestionDto labQuestionDto = mapper.map(labQuestion, LabQuestionDto.class);
            labQuestionDto.setSpecificSchools(publicSchools);
            //添加知识点集合名称
            List<String> knowledgePointNames = labQuestionAndKnowledgePointDao.getKnowledgePointNameByLabQuestionId(labQuestion.getId());
            labQuestionDto.setKnowledgePointNames(StringUtils.join(knowledgePointNames,","));
            labQuestionDtos.add(labQuestionDto);
        }
        AnyviewPageInfo<LabQuestionDto> labQuestionPageInfo = new AnyviewPageInfo<>(labQuestionDtos);
        labQuestionPageInfo.setTotal(pageInfo.getTotal());
        return labQuestionPageInfo;
    }


    /**
     * 通过实验题名称获取练习题名称
     * 设置练习题的规则
     * 实验题名称 + P + 4位实验题内id，目前用处不是很大
     * @param labQuestionName 实验题名称
     * @return 名称
     */
    @Override
    public String getPracticeQuestionNextName(String labQuestionName) {
        List<String> names = practiceQuestionDao.findNames(labQuestionName+"P");
        int max = 0;
        for (String name : names) {
            int index = name.lastIndexOf(labQuestionName + "P") + labQuestionName.length() + 1;
            int num = Integer.parseInt(name.substring(index+1));
            if (num > max) {
                max = num;
            }
        }
        return labQuestionName + "P"+ String.format("%04d", max+1);
    }


    @Override
    public List<FileDto> getFileDtoFromFileAccordingToLanguage(List<MultipartFile> multipartFiles,List<Date> lastUpdateDates, Integer language) {
        try {
            //文件数组判断
            if (multipartFiles.size() == 0) {
                throw new RuntimeException("文件内容长度为空");
            }
            List<FileDto> fileDtos = new LinkedList<>();
            FileAndXmlProcessor<LabQuestionDto> fileAndXmlProcessor = LabFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(language);
            for (int i = 0; i < multipartFiles.size(); i++) {
                fileDtos.add(fileAndXmlProcessor.getFileValue(
                        multipartFiles.get(i).getOriginalFilename(),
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
    public Long findQuestionCountBySchemeId(Long schemeId) {
        return labQuestionDao.findQuestionCountBySchemeId(schemeId);
    }

    @Override
    public List<FileDto> getLabTemplateByExerciseId(Long exerciseId) throws DocumentException {
        String questionContentXml = labQuestionDao.findQuestionContentByExerciseId(exerciseId);
        //获取题目的语言
        Integer language = labQuestionDao.findLanguageByExerciseId(exerciseId);
        FileAndXmlProcessor<LabQuestionDto> fileAndXmlProcessor= LabFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(language);
        List<FileDto> fileDtos = fileAndXmlProcessor.getFiles(questionContentXml);
        return fileDtos;
    }


}
