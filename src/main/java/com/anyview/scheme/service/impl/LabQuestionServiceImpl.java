package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.VisualTypeEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.FileDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.LabQuestionService;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.excel.labquestion.LabQuestionExcelAnalyseUtil;
import com.anyview.scheme.service.excel.labquestion.processor.LabCFileAndXmlProcessor;
import com.anyview.scheme.service.excel.codequestion.CodeQuestionExcelAnalyseUtil;
import com.anyview.scheme.util.PublicUtil;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.scheme.util.SchemeFileUtil;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.scheme.util.filter.FileAndXmlProcessor;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.dozer.DozerBeanMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.*;

/**
 * 实验题的service
 * @author fzw
 * @date 2022-05-10 14:48
 */
@Slf4j
@Transactional
@Service
public class LabQuestionServiceImpl  extends BaseServiceImpl<Long, LabQuestion> implements LabQuestionService {

    @Autowired
    private LabQuestionDao labQuestionDao;

    @Autowired
    private SchoolDao schoolDao;

    @Autowired
    private LabQuestionAndSchoolDao labQuestionAndSchoolDao;

    @Autowired
    private LabQuestionAndKnowledgePointDao labQuestionAndKnowledgePointDao;

    @Autowired
    private LabQuestionAndPracticeQuestionDao labQuestionAndPracticeQuestionDao;

    @Autowired
    private KnowledgePointDao knowledgePointDao;

    @Autowired
    private KnowledgePointService knowledgePointService;

    @Autowired
    private SchemeContentTableDao schemeContentTableDao;

    @Autowired
    private ExerciseDao exerciseDao;

    @Autowired
    private QuestionBankService questionBankService;

    @Autowired
    private LabQuestionWorkDao labQuestionWorkDao;

    @Autowired
    private PracticeQuestionDao practiceQuestionDao;

    @Autowired
    private PracticeQuestionService practiceQuestionService;

    @Autowired
    private PublicUtil publicUtil;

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
        //todo：判断测试表和作业表中是否有使用中的题目
        //关联
        for (Long id : ids ) {
            labQuestionAndSchoolDao.deleteByLabQuestionId(id);
            labQuestionAndKnowledgePointDao.deleteByLabQuestionId(id);
        }
        return super.deleteAll(ids);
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
    public void saveQuestion(LabQuestionDto labQuestionDto) {
        Long questionId = labQuestionDto.getId();
        //转换
        DozerBeanMapper mapper = new DozerBeanMapper();
        LabQuestion labQuestion = mapper.map(labQuestionDto,LabQuestion.class);
        //无论更新还是添加都需要赋值的信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        labQuestion.setPublicLevel(publicUtil.getRealPublicLevel(labQuestionDto.getPublicLevel(),labQuestionDto.getSchoolIds()));
        //获取文件dto 生成xml字符串,并存储到question的files里
        FileAndXmlProcessor<LabQuestion> xmlMaker = getProcessor(labQuestionDto.getLanguage());
        xmlMaker.checkAndGetValidFileDtos(labQuestionDto.getFiles(),labQuestion.getName());
        xmlMaker.makeXml(labQuestion,labQuestionDto.getFiles());
        //判断题目在题库中是否有重名现象
        Map<String,Object> prams = new HashMap<>(2);
        prams.put("bankId",labQuestionDto.getBankId());
        prams.put("name",labQuestionDto.getName());
        LabQuestion findQuestion = super.find(prams);
        //判断是否重复
        if (findQuestion != null && !findQuestion.getId().equals(questionId)) {
            throw new RuntimeException("该题库已存在名为["+labQuestion.getName()+"]的题目");
        }
        //todo:这里需要判断实验题的practice是否合法
        //更新或添加实验题
        if (labQuestion.getId() != null) {
            labQuestion.setUpdatedUserData(userInfo);
            labQuestionDao.update(labQuestion);
            labQuestionWorkDao.deleteByLabQuestionId(labQuestionDto.getId());
            insertQuestionWorks(labQuestionDto);
        } else {
            labQuestion.setUpdatedUserData(userInfo);
            labQuestion.setCreatedUserData(userInfo);
            labQuestionDao.insert(labQuestion);
            labQuestionDto.setId(labQuestion.getId());
            insertQuestionWorks(labQuestionDto);

        }
        //更新题目学校关系
        updateSchoolAndQuestionRelation(labQuestion,labQuestionDto.getSchoolIds());
        //先删除该题目所对应的所有知识点关系后添加知识点
        updateQuestionAndKnowledgePoint(labQuestion, labQuestionDto.getKnowledgePointList());
    }

    @Override
    public Long insertPracticeQuestionInLabQuestion(Long labQuestionId, PracticeQuestionDto practiceQuestion) {
        //添加公开级别
        Long practiceQuestionId = practiceQuestionService.instantlyAdd(practiceQuestion);
        //获取练习题添加关联
        labQuestionAndPracticeQuestionDao.insert(labQuestionId,practiceQuestionId);
        return practiceQuestionId;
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
            FileAndXmlProcessor<LabQuestion> processor = getProcessor(labQuestion.getLanguage());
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

    private FileAndXmlProcessor<LabQuestion> getProcessor(Integer language) {
        if (language.equals(VisualTypeEnum.languageEnum.C.getVaule())) {
            return new LabCFileAndXmlProcessor();
        } else {
            throw new RuntimeException("无法处理该语言");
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
    private void updateQuestionAndKnowledgePoint(LabQuestion labQuestion,List<KnowledgePoint> knowledgePoints) {
        //删除久的知识点和题目关系
        labQuestionAndKnowledgePointDao.deleteByLabQuestionId(labQuestion.getId());
        //判断知识点是否合理
        knowledgePointService.knowledgePointsIsExist(knowledgePoints);
        //添加知识点关系
        labQuestionAndKnowledgePointDao.insertList(labQuestion.getId(),knowledgePoints);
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
        if(Objects.isNull(params.get("questionBankName")) && !Objects.equals(params.get("questionBankName"),"")
                && Objects.isNull(params.get("schemeId"))){
            List<Long> questionIdsInScheme=labQuestionDao.findIdBySchemeId((Long)params.get("schemeId"));
            questionList.forEach(labQuestion -> {questionIdsInScheme.forEach(questionIdInScheme ->{
                if (Objects.equals(labQuestion.getId(),questionIdInScheme)){
                    labQuestion.setSelected(true);
                }
            });});
        }
        return new PageInfo<>(questionList);
    }

    @Override
    public AnyviewPageInfo<LabQuestionDto> findSimpleLabQuestionByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        //添加user来进行过滤
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, params);
        if (anyviewPageable.isPageable()) {
            PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
        }
        List<LabQuestion> labQuestions = labQuestionDao.findSimpleLabQuestionByPage(params);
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
            labQuestionDto.setKnowledgePointNames(knowledgePointNames);
            labQuestionDtos.add(labQuestionDto);
        }
        AnyviewPageInfo<LabQuestionDto> labQuestionPageInfo = new AnyviewPageInfo<>(labQuestionDtos);
        labQuestionPageInfo.setTotal(pageInfo.getTotal());
        return labQuestionPageInfo;
    }

}
