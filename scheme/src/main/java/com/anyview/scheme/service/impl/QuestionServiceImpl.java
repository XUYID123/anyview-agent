package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.*;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.scheme.constant.QuestionConstant;
import com.anyview.scheme.model.dto.QuestionDto;
import com.anyview.scheme.model.dto.QuestionListDto;
import com.anyview.scheme.service.KnowledgePointService;
import com.anyview.scheme.service.QuestionAndKnowledgePointService;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.QuestionService;
import com.anyview.scheme.service.excel.codequestion.GenerateQuestionsExcel;
import com.anyview.scheme.service.excel.codequestion.CodeQuestionExcelAnalyseUtil;
import com.anyview.scheme.service.excel.codequestion.processor.FileAndXmlProcessorUtil;
import com.anyview.scheme.util.*;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessor;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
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
 * @author pyc fzw
 * @date 2020/11/7 14:51
 */
@Slf4j
@Service
@Transactional
public class QuestionServiceImpl extends BaseServiceImpl<Long, Question> implements QuestionService {

    @Resource
    private QuestionDao questionDao;

    @Resource
    private QuestionAndSchoolDao questionAndSchoolDao;

    @Resource
    private QuestionAndKnowledgePointDao questionAndKnowledgePointDao;

    @Resource
    private KnowledgePointDao knowledgePointDao;

    @Resource
    private KnowledgePointService knowledgePointService;

    @Resource
    private QuestionAndKnowledgePointService questionAndKnowledgePointService;

    @Resource
    private SchemeContentTableDao schemeContentTableDao;

    @Resource
    private ExerciseDao exerciseDao;

    @Resource
    private CodeBaseDao codeBaseDao;

    @Resource
    private QuestionBankService questionBankService;

    @Resource
    private PublicUtil publicUtil;

    @Resource
    private CompleteDao completeDao;

    @Resource
    private CompleteUtil completeUtil;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = questionDao;
    }

    @Override
    public Question find(Long id) {
        Question question = super.find(id);

        //根据id获取知识点中间表，根据中间表获取知识点列表
        List<QuestionAndKnowledgePoint> questionAndKnowledgePoints = questionAndKnowledgePointService.findList("pid", question.getId());
        List<KnowledgePoint> knowledgePoints = new LinkedList<>();
        for (QuestionAndKnowledgePoint questionAndKnowledgePoint : questionAndKnowledgePoints) {
            KnowledgePoint knowledgePoint = knowledgePointService.find(questionAndKnowledgePoint.getKid());
            knowledgePoint.setWeight(questionAndKnowledgePoint.getWeight());
            knowledgePoints.add(knowledgePoint);
        }
        question.setKnowledgePointList(knowledgePoints);
        List<String> stringList = new LinkedList<>();
        String schoolIdsString = question.getSchoolIdsString();
        if (schoolIdsString != null) {
            stringList = Arrays.asList(schoolIdsString.split(","));
        }
        question.setSchoolIds(stringList);

        //解析xml字符串获取文件内容
        try {
            List<FileDto> files = FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(question.getLanguage()).getFiles(questionDao.findContentById(id));
            Collections.sort(files);
            question.setFiles(files);
        } catch (DocumentException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统解析文件异常");
        }

        return question;
    }

    @Override
    public void getQuestionExcelFromBankId(OutputStream outputStream, Long bankId) {
        GenerateQuestionsExcel.generate(outputStream, questionDao.findSimpleQuestionByBankId(bankId));
    }

    @Override
    public FileDto getFileDtoFromFileAccordingToLanguage(MultipartFile multipartFile, Date lastUpdateDate, Integer language) {
        try {
            if (multipartFile.getSize() == 0) {
                throw new RuntimeException("该文件大小为0，添加失败");
            }

            return FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(language)
                    .getFileValue(multipartFile.getOriginalFilename(), lastUpdateDate, multipartFile.getInputStream());
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("系统异常");
        }
    }

    @Override
    public Question getQuestionFromExcel(MultipartFile multipartFile, Integer language) {

        //判断文件是否为excel文件
        String xlsExcel = "xls";
        String xlsxExcel = "xlsx";
        if (!ZipFileUtil.isType(Objects.requireNonNull(multipartFile.getOriginalFilename()), xlsExcel) &&
                !ZipFileUtil.isType(Objects.requireNonNull(multipartFile.getOriginalFilename()), xlsxExcel)) {
            throw new RuntimeException("传入的文件不是excel文件,获取题目信息失败");
        }
        try {
            //解析获取文件
            Question question = CodeQuestionExcelAnalyseUtil.invoke(multipartFile.getInputStream());
            //判断与前端传递的语言是否相同
            if (language != null && !language.equals(question.getLanguage())) {
                throw new RuntimeException("不允许导入不同的编程语言的Excel");
            }
            //查找该题目对应知识点的具体内容
            List<KnowledgePoint> knowledgePointList = question.getKnowledgePointList();
            question.setKnowledgePointList(knowledgePointService.setKnowledgePointByNumbers(knowledgePointList));
            return question;
        } catch (IOException e) {
            log.error("ERROR", e);
            throw new RuntimeException("获取excel中题目信息出现系统异常");
        }
    }

    @Override
    public Integer saveQuestion(QuestionDto questionDto) {
        int flag = 0;
        //获取公开学校
        List<Long> schoolIds = questionDto.getSchoolIds();
        List<FileDto> fileDtos = questionDto.getFiles();
        DozerBeanMapper mapper = new DozerBeanMapper();
        Question question = mapper.map(questionDto, Question.class);

        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        Long questionId = question.getId();
        //无论更新还是添加都需要赋值的信息
        question.setUpdatedUserData(userInfo);
        question.setPublicLevel(publicUtil.getRealPublicLevel(question.getPublicLevel(), schoolIds));
        //获取文件dto 生成xml字符串
        FileAndXmlProcessor xmlMaker = FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(question.getLanguage());
        xmlMaker.checkAndGetValidFileDtos(fileDtos, question.getName());
        xmlMaker.makeXml(question, fileDtos);

        //判断题目在题库中是否有重名现象
        Map<String, Object> prams = new HashMap<>(2);
        prams.put("bankId", question.getBankId());
        prams.put("name", question.getName());
        Question findQuestion = super.find(prams);
        //找到了对应题库其对应的id与传入id不相同，则说明有冲突（更新冲突和添加冲突）
        if (findQuestion != null && !findQuestion.getId().equals(questionId)) {
            throw new RuntimeException("该题库已存在名为[" + question.getName() + "]的题目");
        }

        //更新题目时 题目id不为null 要删除与原有的学校关系后判断若为部分公开则再添加关系
        if (question.getId() != null) {
            // 更新题目需要判断是否清空代码库
            if (questionDto.getIsClear()) {
                codeBaseDao.clearCodeBase(questionId);
            } else {
                //用户忘记勾选清空代码库，判断内容改变程度是否超过50%
                String oldSubject = questionDao.findSubjectById(questionId);
                String newSubject = questionDto.getSubject();
                Double similar = SimHashUtil.getSimilar(oldSubject, newSubject);
                System.out.println(similar);
                if (similar < 50) {
                    // 要提醒用户更新代码库
                    flag = 1;
                }
            }
            questionDao.update(question);
            delAndInsRelBetweenSchoolAndQuestion(question, schoolIds);
        } else {
            //添加题目时 题目id为null 若为部分公开则再添加关系
            //只有添加时才需赋值的信息
            question.setCreatedUserData(userInfo);
            questionDao.insert(question);

            //若部分公开 则添加题目和大学的中间表关系
            if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
                questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(), schoolIds);
            }
            //若本校公开 则添加题目和大学的中间表关系
            QuestionBank questionBank = questionBankService.find(question.getBankId());
            if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
                questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(), Collections.singletonList(questionBank.getSchoolId()));
            }
        }
        //todo:分词
        Map<String, Integer> map = completeUtil.findWord(question.getSubject());
        if (map != null) {
            //存到表里
            Complete complete = new Complete();
            Set<String> set = map.keySet();

            for (String value : set) {
                complete.setValue(value);
                complete.setScore(map.get(value));
                complete.setPid(question.getId());
                completeDao.insert(complete);
            }
        }
        //先删除该题目所对应的所有知识点关系后添加知识点
        modifyRelBetweenQuestionAndKnowledgePoint(question.getId(), questionDto.getKnowledgePointList());
        return flag;
    }

    @Override
    public SaveQuestionsObj saveQuestions(QuestionBank questionBank, List<Long> schoolIds, List<Question> questions) {
        SaveQuestionsObj saveQuestionsObj = new SaveQuestionsObj();
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //根据题库id获取数据库中题目列表
        Map<String, Object> params = new HashMap<>(1);
        params.put("bankId", questionBank.getId());
        List<Question> questionsInDb = questionDao.findByParams(params);

        //添加到set
        Set<String> questionNamesInDb = questionsInDb.stream().map(Question::getName).collect(Collectors.toSet());

        //更新数量
        Integer updateNum = 0;
        List<Question> questionList = new ArrayList<>();
        for (Question question : questions) {
            if (questionNamesInDb.contains(question.getName())) {
                //进行更新
                question.setUpdatedUserData(userInfo);
                //获取需要更新的题目的id 并进行赋值
                Map<String, Object> findUpdateQuestionParams = new HashMap<>(2);
                findUpdateQuestionParams.put("bankId", questionBank.getId());
                findUpdateQuestionParams.put("name", question.getName());
                Long findUpdateQuestionId = questionDao.findByParams(findUpdateQuestionParams).get(0).getId();
                question.setId(findUpdateQuestionId);
                String oldSubject = questionDao.findSubjectById(findUpdateQuestionId);
                String newSubject = question.getSubject();
                Double similar = SimHashUtil.getSimilar(oldSubject, newSubject);
                System.out.println(similar);
                if (similar < 50) {
                    questionList.add(question);
                }
                questionDao.update(question);
                //添加题目和大学的中间表关系
                delAndInsRelBetweenSchoolAndQuestion(question, schoolIds);
                updateNum++;
                //更新题目把原来的代码补全删除，再重新添加
                completeDao.delCompleteByPid(question.getId());
            } else {
                //只有添加时才需赋值的信息
                question.setCreatedUserData(userInfo);
                question.setUpdatedUserData(userInfo);
                //找不到同名的题目则过滤 并添加入数据库的列表中去
                questionDao.insert(question);
                //若部分公开 则添加题目和大学的中间表关系
                if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
                    questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(), schoolIds);
                }
                //若本校公开 则添加题目和大学的中间表关系
                if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
                    questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(), Collections.singletonList(questionBank.getSchoolId()));
                }
            }
        }
        //todo:分词
        Complete complete = new Complete();
        for (Question question : questions) {
            Map<String, Integer> map = completeUtil.findWord(question.getSubject());
            if (map != null) {
                //存到表里
                Set<String> set = map.keySet();
                for (String value : set) {
                    complete.setValue(value);
                    complete.setScore(map.get(value));
                    complete.setPid(question.getId());
                    completeDao.insert(complete);
                }
            }
        }
        //添加知识点关系
        for (Question question : questions) {
            modifyRelBetweenQuestionAndKnowledgePoint(question.getId(), question.getKnowledgePointList());
        }
        saveQuestionsObj.setUpdateNum(updateNum);
        saveQuestionsObj.setUpdateQuestionList(questionList);
        return saveQuestionsObj;
    }

    @Override
    public Long deleteAll(List<Long> ids) {
        //判断测试表和作业表中是否有使用中的题目
        for (Long id : ids) {
            if (exerciseDao.countExercisesByQuestionIdOrBankId(id, null) != 0 ||
                    schemeContentTableDao.countSchemeByQuestionIdOrBankId(id, null) != 0) {
                Question question = questionDao.find(id);
                throw new RuntimeException("题目[" + question.getName() + "]正在被使用正在被使用中，不能删除！");
            }
        }
        //删除题目相关的代码补全
        for (Long id : ids) {
            completeDao.delCompleteByPid(id);
        }
        return super.deleteAll(ids);
    }

    @Override
    public AnyviewPageInfo<Question> findByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        Page page = PageHelper.startPage(pageNumber, pageSize);
        List<Question> questions = questionDao.findByPage(params);
        return new AnyviewPageInfo<>(questions);
    }

    @Override
    public List<Question> findBySchemeId(Long schemeId) {
        return questionDao.findBySchemeId(schemeId);
    }

    @Override
    public Long findQuestionCountBySchemeId(Long schemeId) {
        return questionDao.findQuestionCountBySchemeId(schemeId);
    }

    @Override
    public PageInfo<Question> findPageAnother(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        AnyviewPageable pageable = new AnyviewPageable(pageNumber, pageSize, params);
        if (pageable.isPageable()) {
            PageHelper.startPage(pageable.getPageNumber(), pageable.getPageSize());
        }

        List<Question> questionList = questionDao.findByPageAnother(pageable.getParams());
        if (params.get("questionBankName") != null && !Objects.equals(params.get("questionBankName"), "") && params.get("schemeId") != null) {
            List<Question> questionsInScheme = questionDao.findBySchemeId((Long) params.get("schemeId"));
            Set<Long> questionIdsInScheme = new HashSet<>();
            for (Question q : questionsInScheme) {
                questionIdsInScheme.add(q.getId());
            }
            questionList.forEach(question -> {
                if (questionIdsInScheme.contains(question.getId())) {
                    question.setSelected(true);
                }
            });

        }
        return new PageInfo<>(questionList);
    }

    @Override
    public List<QuestionListDto> listByKnowledgePoint(Long knowledgePointId) {
        UserInfo user = SchemeApplicationHelper.getCurrentUserInfo();
        DozerBeanMapper mapper = new DozerBeanMapper();
        List<Question> questions = questionDao.listByKnowledgePointId(user, knowledgePointId);
        return questions.stream().map(x -> mapper.map(x, QuestionListDto.class)).collect(Collectors.toList());
    }


    @Override
    public int getProblemKind(Long pid) {
        return questionDao.getProblemKind(pid);
    }

    @Override
    public String getCodeTemplateByExerciseId(Long exerciseId) {
        return questionDao.getStudentAnswerTemplateByExerciseId(exerciseId);
    }

    @Override
    public void clearCodeBase(Long pid) {
        codeBaseDao.clearCodeBase(pid);
    }

    @Override
    public ResultDto getQuestionName(Integer bankId, Integer chapter) {
        if (chapter <= 0 || chapter >= 100) return ResultDto.buildErrorMessage("章节数只能为1-99 请重新输入", true);

        //获取已有的章节数据
        List<String> questionNameList = questionDao.getQuestionName(bankId, chapter);
        List<String> list = new ArrayList<>(QuestionConstant.QuestionNameMaxNumber);
        //当前章节没有数据
        if (questionNameList == null || questionNameList.size() == 0) {
            //寻找其他章节的数据
            String oneQuestionName = questionDao.getOneQuestionName(bankId);
            //题库为空的情况 选择默认值
            if (oneQuestionName==null) oneQuestionName = "DC01PE001";
            String targetPre = null;
            //拼接前缀
            if (chapter < 10) targetPre = oneQuestionName.substring(0, 2) + "0" + chapter + oneQuestionName.substring(4, 6);
            else  targetPre = oneQuestionName.substring(0, 2)+ chapter + oneQuestionName.substring(0, 2);

            //拼接后缀
            for (int i = 1; i <= QuestionConstant.QuestionNameMaxNumber; i++) {
                if (i<10) list.add(targetPre + "00" + i);
                else if (10<=i && i<100) list.add(targetPre + "0" +i);
                else if (100<=i && i<1000) list.add(targetPre  +i);

            }
            return ResultDto.buildSuccessData(list);
        }


        //名字前缀
        String preStr = null;
        String name = questionNameList.get(0);
        if (chapter<10) preStr = name.substring(0, 2) + "0" + chapter + name.substring(4,6) ;
        else preStr = name.substring(0, 2) + chapter + name.substring(4,6) ;

        //获取中间数字
        int num=1;
        for (int i = 0; i < questionNameList.size(); i++) {
            String targetName =null;
            if (num<10)targetName = preStr + "00" + num;
            else if ( 10<= num && num<100) targetName = preStr +"0" +num;
            else if ( 100<= num && num<1000) targetName = preStr  + num;
            else break;
            if (!questionNameList.get(i).contains(targetName)){
                list.add(targetName);
                i--;
                if (list.size()==QuestionConstant.QuestionNameMaxNumber) return ResultDto.buildSuccessData(list);
            }
            num++;
        }
        //中间数据获取完毕 但是没有到满的情况
        int size = list.size();
        for (int i = 1; i <= 5 - size; i++) {
           if (num+i<10)list.add(preStr+"00"+(num+i));
           else if(num+i<100 && 10<= num+i)list.add(preStr+"0"+(num+i));
           else if(num+i<1000 && 100<= num+i)list.add(preStr+(num+i));
           else return ResultDto.buildSuccessData(list);
        }


        return ResultDto.buildSuccessData(list);

        /*
        //获取名字数字
        for (int i = 0; i < questionNameList.size(); i++) {
            String questionName = questionNameList.get(i);
            questionName.replaceAll("e", "");
            String numStr = questionName.substring(QuestionConstant.QuestionNamePreStrIndex);
            int nameNum = Integer.parseInt(questionNameList.get(i));
            numList.add(nameNum);
        }
        Collections.sort(numList);

        int num = 1; //获取从小数起来的数字
        while (list.size() != 5) {
            if (!numList.contains(num)) list.add(num);
            num++;
        }

        //清空原本的
        questionNameList.clear();
        for (int i = 0; i < list.size(); i++) {
            //名字补0  全部为三位数  工整
            num = list.get(i);
            if (num < 10) questionNameList.add(preStr + "00" + num);
            else if (num < 100) questionNameList.add(preStr + "0" + num);
            else if (num < 1000) questionNameList.add(preStr + num);
            else break;

        }

        return questionNameList;
*/
    }


    /**
     * 修改题目与学校的关系 （先删除再增加）
     *
     * @param question  题目对象
     * @param schoolIds 部分公开学校id
     */
    private void delAndInsRelBetweenSchoolAndQuestion(Question question, List<Long> schoolIds) {
        Long questionId = question.getId();
        questionAndSchoolDao.delRelBetweenQuestionAndSchoolByQid(questionId);
        //若为部分公开则需添加关系内容
        if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            questionAndSchoolDao.insertRelBetweenQuestionAndSchool(questionId, schoolIds);
        }
        //若本校公开 则添加题目和大学的中间表关系
        QuestionBank questionBank = questionBankService.find(question.getBankId());
        if (Objects.requireNonNull(question.getPublicLevel()).equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            questionAndSchoolDao.insertRelBetweenQuestionAndSchool(question.getId(), Collections.singletonList(questionBank.getSchoolId()));
        }
    }

    /**
     * 增改题目的时候先删除知识点后再添加知识点
     */
    private void modifyRelBetweenQuestionAndKnowledgePoint(Long questionId, List<KnowledgePoint> knowledgePointList) {
        questionAndKnowledgePointDao.deleteByPid(questionId);

        QuestionAndKnowledgePoint questionAndKnowledgePoint = new QuestionAndKnowledgePoint();

        //判断知识点是否合理
        knowledgePointService.knowledgePointsIsExist(knowledgePointList);
        //遍历知识点集合
        for (KnowledgePoint knowledgePoint : knowledgePointList) {
            //根据知识点number获取知识点的id
            Map<String, String> map = Collections.singletonMap("number", knowledgePoint.getNumber());
            KnowledgePoint findKnowledge = knowledgePointDao.findByParams(map).get(0);
            //设置中间表内容
            questionAndKnowledgePoint.setKid(findKnowledge.getId());
            questionAndKnowledgePoint.setWeight(knowledgePoint.getWeight());
            questionAndKnowledgePoint.setPid(questionId);
            //添加知识点关系
            questionAndKnowledgePointDao.insert(questionAndKnowledgePoint);
        }
    }


}
