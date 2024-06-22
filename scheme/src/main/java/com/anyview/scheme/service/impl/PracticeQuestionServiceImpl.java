package com.anyview.scheme.service.impl;
import com.anyview.scheme.service.excel.labquestion.GenerateLabQuestionsExcel;
import com.anyview.scheme.service.excel.practicequestion.GeneratePracticeQuestionsExcel;
import org.springframework.data.redis.core.RedisTemplate;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.FileEnum;
import com.anyview.constants.QuestionEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.dozer.DozerBeanMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.math.BigDecimal;
import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import java.util.*;
import java.util.stream.Collectors;

import static java.util.Collections.max;
import static java.util.Comparator.comparing;


/**
 * @author fzw
 * @date 2021-11-05 20:23
 */
@Slf4j
@Transactional
@Service
public class PracticeQuestionServiceImpl extends BaseServiceImpl<Long, PracticeQuestion> implements PracticeQuestionService {

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    @Resource
    private PracticeQuestionAndKnowledgePointDao practiceQuestionAndKnowledgePointDao;

    @Resource
    private PracticeQuestionAndSchoolDao practiceQuestionAndSchoolDao;

    @Resource
    private OptionSelectDao optionSelectDao;

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private PracticeExerciseDao practiceExerciseDao;

    @Autowired
    private FileServiceImpl fileService;

    @Resource
    private QuestionBankDao questionBankDao;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        super.baseDao = practiceQuestionDao;
    }


    @Override
    public void getPracticeQuestionExcelFromBankId(ServletOutputStream outputStream, Long bankId) {
        GeneratePracticeQuestionsExcel.generate(outputStream, practiceQuestionDao.findSimplePracticeQuestionByBankId(bankId));
    }

    @Override
    public ResultDto<String> updateOrInsert(PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        ResultDto<String> resultDto;
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //更新题库信息
        updateBank(practiceQuestionDto, userInfo);
        //进行转换


        practiceQuestionCheckAndConversion(practiceQuestionDto);

        if (practiceQuestionDto.getId() != null) {
            //更新练习
            PracticeQuestion practiceQuestion = practiceQuestionDao.find(practiceQuestionDto.getId());

            practiceQuestionDto.setUpdatedUserData(userInfo);
            practiceQuestionDao.update(practiceQuestionDto);
            //TODO
            //如果是书面作业的题目更改 然后学生不变 可能是这里的问题
            //这里可能会出问题
            practiceQuestionDao.updateSameQuestionStem(practiceQuestion.getQuestionStem(), practiceQuestionDto.getQuestionStem());//这里找的是数据库中和目标一样的题目内容的所有 我不明白为什么两者会被分开

            //一份在学生端 一份在教师端 考虑到可能考核简介会一样 我选择将
            //原本的题目数据作为基准点


            //删除知识点关系并添加新关系
            practiceQuestionAndKnowledgePointDao.deleteByPracticeQuestionId(practiceQuestionDto.getId());
            //删除公开学校关系
            practiceQuestionAndSchoolDao.deleteByPracticeQuestionId(practiceQuestionDto.getId());
            //删除所有选项
            optionSelectDao.dropAllByQuestionId(practiceQuestionDto.getId());
            resultDto = ResultDto.buildSuccessData("更新成功");
        } else {
            practiceQuestionDto.setCreatedUserData(userInfo);
            practiceQuestionDto.setUpdatedUserData(userInfo);
            //设置number
            if (Objects.isNull(practiceQuestionDto.getName()) || "".equals(practiceQuestionDto.getName())) {
                setNumber(practiceQuestionDto);
            }
            //添加
            practiceQuestionDao.insert(practiceQuestionDto);
            resultDto = ResultDto.buildSuccessData("添加成功");
        }
        PracticeQuestionSolution solution = getSolutionByPracticeQuestionDto(practiceQuestionDto);
        if (solution != null) {
            //判断是否有解析，有则更新没有则添加
            if (Objects.isNull(solution.getId())) {
                practiceQuestionSolutionDao.insert(solution);
            } else {
                practiceQuestionSolutionDao.update(solution);
            }
        }

        //选择题添加选项
        insertOptionSelectJsons(practiceQuestionDto);
        //添加练习题-知识点关系
        if (Objects.nonNull(practiceQuestionDto.getKnowledgePoints()) && practiceQuestionDto.getKnowledgePoints().size() > 0) {
            checkKnowledgePoint(practiceQuestionDto.getKnowledgePoints());
            practiceQuestionAndKnowledgePointDao.insertList(practiceQuestionDto.getId(), practiceQuestionDto.getKnowledgePoints());
        }
        //添加的题-学校关系
        if (Objects.nonNull(practiceQuestionDto.getPublicLevel())) {
            //如果是给指定学校公开
            if (practiceQuestionDto.getPublicLevel().equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
                practiceQuestionAndSchoolDao.inserts(practiceQuestionDto.getId(), practiceQuestionDto.getSpecificSchoolIds());
            }
            //给本校公开
            if (practiceQuestionDto.getPublicLevel().equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
                practiceQuestionAndSchoolDao.insert(practiceQuestionDto.getId(), userInfo.getSchoolId());
            }
        }

        return resultDto;
    }


    /**
     * 更新练习题时需要更新题库
     */
    private void updateBank(PracticeQuestionDto practiceQuestionDto, UserInfo userInfo) {
        QuestionBank questionBank = new QuestionBank();
        questionBank.setId(practiceQuestionDto.getBankId());
        questionBank.setUpdatedUserData(userInfo);
        questionBankDao.update(questionBank);
    }


    @Override
    public Long instantlyAdd(PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        //进行转换
        practiceQuestionCheckAndConversion(practiceQuestionDto);
        //添加用户信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        practiceQuestionDto.setCreatedUserData(userInfo);
        practiceQuestionDto.setUpdatedUserData(userInfo);
        //转换为练习题
        //设置私有
        practiceQuestionDto.setPublicLevel(EnumConstants.publiclevelEnum.secrecy.getValue());
        //添加，并设置number,直接就是id即可
        practiceQuestionDao.insert(practiceQuestionDto);
        practiceQuestionDao.updateName(practiceQuestionDto.getId().toString(), practiceQuestionDto.getId());
        //添加选项
        insertOptionSelectJsons(practiceQuestionDto);
        //添加练习题-知识点关系
        if (practiceQuestionDto.getKnowledgePoints() != null && practiceQuestionDto.getKnowledgePoints().size() > 0) {
            checkKnowledgePoint(practiceQuestionDto.getKnowledgePoints());
            practiceQuestionAndKnowledgePointDao.insertList(practiceQuestionDto.getId(), practiceQuestionDto.getKnowledgePoints());
        }
        //添加解析
        PracticeQuestionSolution solution = getSolutionByPracticeQuestionDto(practiceQuestionDto);
        if (Objects.nonNull(solution)) {
            practiceQuestionSolutionDao.insert(solution);
        }
        return practiceQuestionDto.getId();
    }


    private void insertOptionSelectJsons(PracticeQuestionDto practiceQuestionDto) {
        //选择题添加选项
        if (QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue().equals(practiceQuestionDto.getType())
                || QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue().equals(practiceQuestionDto.getType())) {
            //添加practiceQuestionId
            for (int i = 0; i < practiceQuestionDto.getOptionSelects().size(); i++) {
                practiceQuestionDto.getOptionSelects().get(i).setPracticeQuestionId(practiceQuestionDto.getId());
                practiceQuestionDto.getOptionSelects().get(i).setOrder(i);
            }
            optionSelectDao.insertBatch(practiceQuestionDto.getOptionSelects());
        }
    }

    @Override
    public String deletes(List<Long> ids) {
        //删除相关的练习题
        int num = 0;
        //判断是否有练习使用了该题目，如果使用了，那么则改为教师立即添加的题目，如果没有使用，那么直接删除
        for (Long id : ids) {
            //判断是否有练习使用了该题目
            List<PracticeContent> practiceContents = practiceContentDao.findByPracticeQuestionId(id);
            if (practiceContents.size() != 0) {
                //设置为不属于该题库的题目
                num += practiceQuestionDao.setBankIdNull(id);
            } else {
                num += practiceQuestionDao.delete(id);
                //删除选项
                optionSelectDao.dropAllByQuestionId(id);
                //删除和知识点的关系
                practiceQuestionAndKnowledgePointDao.deleteByPracticeQuestionId(id);
                //删除学校关系
                practiceQuestionAndSchoolDao.deleteByPracticeQuestionId(id);
                //删除答案
                practiceQuestionSolutionDao.delete(id);
            }
        }
        return "共删除了" + num + "个练习题";
    }

    @Override
    public PracticeQuestionDto findPracticeQuestionDto(Long id) throws JsonProcessingException {
        PracticeQuestion question = practiceQuestionDao.find(id);
        System.out.println(question);
        if (question == null) {
            throw new RuntimeException("无该练习题");
        }
        //进行转换
        DozerBeanMapper mapper = new DozerBeanMapper();
        PracticeQuestionDto practiceQuestionDto = mapper.map(question, PracticeQuestionDto.class);
        //获取知识点集合
        List<KnowledgePoint> knowledgePointList = practiceQuestionAndKnowledgePointDao.findKnowledgePointByPracticeQuestionId(id);
        practiceQuestionDto.setKnowledgePoints(knowledgePointList);
        //获取答案
        PracticeQuestionSolution practiceQuestionSolution = getSolution(practiceQuestionDto.getId());
        practiceQuestionDto.setSolutionContent(practiceQuestionSolution.getSolutionContent());
        practiceQuestionDto.setOptionSolution(practiceQuestionSolution.getOptionSolution());
        //获取选项
        if (QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue().equals(practiceQuestionDto.getType())
                || QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue().equals(practiceQuestionDto.getType())) {
            List<OptionSelect> optionSelects = getOptionSelectList(practiceQuestionDto.getId());
            practiceQuestionDto.setOptionSelects(optionSelects);
        }
        // 前端不能接收null
        if (practiceQuestionDto.getOptionSelects() == null) {
            practiceQuestionDto.setOptionSelects(new ArrayList<>());
        }
        //添加学校
        List<String> publicSchools = practiceQuestionAndSchoolDao.getNameByPracticeQuestionId(question.getId());
        practiceQuestionDto.setSpecificSchools(publicSchools);
        List<Long> publicSchoolIds = practiceQuestionAndSchoolDao.getIdByPracticeQuestionId(question.getId());
        practiceQuestionDto.setSpecificSchoolIds(publicSchoolIds);

        //查询已有的题号
        Long bankId = question.getBankId();
        List<PracticeQuestion> simplePracticeQuestion = practiceQuestionDao.findSimplePracticeQuestionByBankId(bankId);
        Set<Integer> simplePracticeQuestionNums = simplePracticeQuestion.stream().map(PracticeQuestion::getNum).collect(Collectors.toSet());
        simplePracticeQuestionNums.add(1);
        //获取所有的题号
        List<Integer> totalPracticeQuestionNums = new ArrayList<>();
        for (int i = 1; i < 1000; i++) {
            totalPracticeQuestionNums.add(i);
        }
        //得到可用的题号
        totalPracticeQuestionNums.removeAll(simplePracticeQuestionNums);
        practiceQuestionDto.setAvailableNums(new ArrayList<>(totalPracticeQuestionNums));

        return practiceQuestionDto;
    }

    @Override
    public PageInfo<PracticeQuestionDto> findSimplePracticeQuestionByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        //添加user来进行过滤
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, params);
        if (anyviewPageable.isPageable()) {
            PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
        }
        List<PracticeQuestion> practiceQuestions = practiceQuestionDao.findSimplePracticeQuestionByPage(params);
        PageInfo<PracticeQuestion> pageInfo = new PageInfo<>(practiceQuestions);
        List<PracticeQuestionDto> practiceQuestionDtos = new LinkedList<>();
        for (PracticeQuestion practiceQuestion : practiceQuestions) {
            //添加学校
            List<String> publicSchools = practiceQuestionAndSchoolDao.getNameByPracticeQuestionId(practiceQuestion.getId());
            DozerBeanMapper mapper = new DozerBeanMapper();
            PracticeQuestionDto practiceQuestionDto = mapper.map(practiceQuestion, PracticeQuestionDto.class);
            practiceQuestionDto.setSpecificSchools(publicSchools);
            //添加知识点集合名称
            List<String> knowledgePointNames = practiceQuestionAndKnowledgePointDao.getKnowledgePointNameByPracticeQuestionId(practiceQuestion.getId());
            practiceQuestionDto.setKnowledgePointNames(knowledgePointNames);
            practiceQuestionDtos.add(practiceQuestionDto);
        }
        PageInfo<PracticeQuestionDto> questionPageInfo = new PageInfo<>(practiceQuestionDtos);
        questionPageInfo.setTotal(pageInfo.getTotal());
        return questionPageInfo;
    }

    @Override
    public List<PracticeQuestion> findByUser() {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        Map<String, Object> param = new HashMap<>();
        param.put("idOfCreatedBy", userInfo.getId());
        param.put("roleIdOfCreatedBy", userInfo.getRoleId());
        return practiceQuestionDao.findSimplePracticeQuestionByPage(param);
    }


    @Override
    public Long updateInPractice(PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        // 获取旧题目的类型
        Integer oldType = practiceQuestionDao.findType(practiceQuestionDto.getId());
        // 设置公开级别并更新
        practiceQuestionDto.setPublicLevel(EnumConstants.publiclevelEnum.secrecy.getValue());
        updateOrInsert(practiceQuestionDto);
        // 更新学生答案
        updatedExercise(practiceQuestionDto, oldType);
        return practiceQuestionDto.getId();
    }


    /**
     * 根据practiceQuestion获取选项
     */
    public List<OptionSelect> getOptionSelectList(Long pqId) {
        List<OptionSelect> os = optionSelectDao.findListByLabPracticeQuestionId(pqId);
        os.sort(Comparator.comparingInt(OptionSelect::getOrder));
        return os;
    }

    /**
     * 根据practiceQuestion获取答案
     */
    public PracticeQuestionSolution getSolution(Long practiceQuestionId) throws JsonProcessingException {
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", practiceQuestionId);
        List<PracticeQuestionSolution> practiceQuestionSolutions =  practiceQuestionSolutionDao.findByParams(params);
        if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
            ObjectMapper objectMapper = new ObjectMapper();
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
            String optionSolutionJson = practiceQuestionSolution.getOptionSolutionJson();
            if (optionSolutionJson != null) {
                practiceQuestionSolution.setOptionSolution(objectMapper.readValue(optionSolutionJson, List.class));
            }
            return practiceQuestionSolution;
        }
        return new PracticeQuestionSolution();
    }


    /**
     * 更新练习内容和学生答案
     * DONE: 根据接口修改传参值
     */
    public void updatedExercise(PracticeQuestionDto practiceQuestion, Integer oldType) {
        List<PracticeContent> practiceContents = practiceContentDao.findByPracticeQuestionId(practiceQuestion.getId());
        for (PracticeContent practiceContent : practiceContents) {
            //更新学生答案
            if (!practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())) {
                // 如果练习题不是填空题，那么更新所有的练习题的作业答案为初始值
                // TODO: 待定--注意这里分数也要初始化，还有练习状态等
                String exerciseJson = Arrays.toString(new boolean[practiceQuestion.getOptionSelects().size()]);
                practiceExerciseDao.updateExerciseByPracticeContentId(practiceContent.getId(), exerciseJson);
            } else if (!oldType.equals(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())
                    && practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())) {
                // 如果之前是填空题，现在不是填空题，需要把学生答案置空
                practiceExerciseDao.updateExerciseByPracticeContentId(practiceContent.getId(), "");
            }
        }
    }


    private PracticeQuestionSolution getSolutionByPracticeQuestionDto(PracticeQuestionDto practiceQuestionDto) {
        PracticeQuestionSolution solution = new PracticeQuestionSolution();
        //添加答案
        Long solutionId = practiceQuestionSolutionDao.findIdByPracticeQuestionId(practiceQuestionDto.getId());
        solution.setId(solutionId);
        solution.setOptionSolution(practiceQuestionDto.getOptionSolution());
        solution.setPracticeQuestionId(practiceQuestionDto.getId());
        solution.setOptionSolutionJson(practiceQuestionDto.getOptionSolutionJson());
        //设置解析内容
        solution.setSolutionContent(practiceQuestionDto.getSolutionContent());
        return solution;
    }

    /**
     * 转换练习题的格式，使之可以存储到数据库
     */
    private void practiceQuestionCheckAndConversion(PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        //不是选择题直接返回
        if (!practiceQuestionDto.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue()) &&
                !practiceQuestionDto.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue())) {
            return;
        }
        //检验选择题选项和答案
        String s = checkPracticeQuestionOptionSelect(practiceQuestionDto);
        if (Objects.nonNull(s)) {
            throw new RuntimeException(s);
        }
        //转换答案
        ObjectMapper objectMapper = new ObjectMapper();
        practiceQuestionDto.setOptionSolutionJson(objectMapper.writeValueAsString(practiceQuestionDto.getOptionSolution()));
    }

    @Override
    public String checkPracticeQuestionOptionSelect(PracticeQuestionDto practiceQuestionDto) {
        //不是选择题直接返回
        if (!practiceQuestionDto.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue()) &&
                !practiceQuestionDto.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue())) {
            return null;
        }
        //检验选项
        if (Objects.isNull(practiceQuestionDto.getOptionSelects()) || practiceQuestionDto.getOptionSelects().size() <= 1) {
            return "选择题选项数量不足";
        }
        //检验答案与选项是否匹配
        if (practiceQuestionDto.getOptionSolution().size() != practiceQuestionDto.getOptionSelects().size()) {
            return "选择题答案设置和选择题数目不匹配";
        }
        //检验单选题和多选题正确答案数目是否正确
        int num = 0;
        for (int i = 0; i < practiceQuestionDto.getOptionSolution().size(); i++) {
            if (practiceQuestionDto.getOptionSolution().get(i)) {
                num++;
            }
        }
        if (num == 0) {
            return "选项未设置答案";
        }
        if (num > 1 && QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue().equals(practiceQuestionDto.getType())) {
            return "单选题设置选项过多";
        }
        return null;
    }

    /**
     * 判断一个类型是否是文件类型
     */
    private boolean isFile(Integer type) {
        return type.equals(FileEnum.contentKind.PICTURE.getValue())
                || type.equals(FileEnum.contentKind.VOICE.getValue()) || type.equals(FileEnum.contentKind.VIDEO.getValue());
    }

    private void setNumber(PracticeQuestion practiceQuestion) {
        //number为练习题库id+章+递增的id
        String number;
        //更具该章节id来获取所有number
        List<String> numbers = practiceQuestionDao.findNameByChapterAndQuestionBankId(practiceQuestion.getChapter(),
                practiceQuestion.getBankId());
        //获取原本的题库中最大的编号，并+1;
        numbers.removeAll(Collections.singleton(null));
        if (numbers.size() == 0) {
            //number规则：知识点集合number+题库number+章节+章内编号
            number = practiceQuestion.getBankId() + practiceQuestion.getChapter() + "0001";
        } else {
            List<Integer> endNumbers = numbers.stream().map(x -> Integer.parseInt(x.substring(x.length() - 4))).collect(Collectors.toList());
            int intNumber = max(endNumbers) + 1;
            number = practiceQuestion.getBankId().toString() + String.format("%02d", practiceQuestion.getChapter()) + String.format("%04d", intNumber);
        }
        practiceQuestion.setName(number);
    }


    private void checkKnowledgePoint(List<KnowledgePoint> knowledgePoints) {
        BigDecimal d = new BigDecimal("0");
        for (KnowledgePoint knowledgePoint : knowledgePoints) {
            BigDecimal weight = new BigDecimal(Double.toString(knowledgePoint.getWeight()));
            d = new BigDecimal(Double.toString(d.add(weight).doubleValue()));
        }
        if (!new Double(1).equals(d.doubleValue())) {
            throw new RuntimeException("知识点权值不为1");
        }
    }
}
