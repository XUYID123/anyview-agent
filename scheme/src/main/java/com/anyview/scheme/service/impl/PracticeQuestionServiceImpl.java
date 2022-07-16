package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.scheme.model.PracticeQuestionDto;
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
import java.util.*;
import java.util.stream.Collectors;
import static java.util.Collections.max;


/**
 * @author fzw
 * @date 2021-11-05 20:23
 */
@Slf4j
@Transactional
@Service
public class PracticeQuestionServiceImpl  extends BaseServiceImpl<Long, PracticeQuestion> implements PracticeQuestionService {

    @Autowired
    private PracticeQuestionDao practiceQuestionDao;
    @Autowired
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;
    @Autowired
    private PracticeQuestionAndKnowledgePointDao practiceQuestionAndKnowledgePointDao;
    @Autowired
    private KnowledgePointDao knowledgePointDao;
    @Autowired
    private PracticeQuestionAndSchoolDao practiceQuestionAndSchoolDao;
    @Autowired
    private PracticeContentDao practiceContentDao;
    @Autowired
    private PracticeExerciseDao practiceExerciseDao;
    @Autowired
    private FileServiceImpl fileService;
    @Autowired
    private QuestionBankDao questionBankDao;
    @Override
    @PostConstruct
    protected void setBaseDao() {
        super.baseDao = practiceQuestionDao;
    }



    @Override
    public ResultDto<String> updateOrInsert(PracticeQuestionDto practiceQuestionDto)  {
        ResultDto<String> resultDto;
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //更新题库信息
        updateBank(practiceQuestionDto, userInfo);
        //进行转换
        practiceQuestionConversion(practiceQuestionDto);
        if (practiceQuestionDto.getId() != null) {
            //更新练习，需要判断练习题中是否有练习关联着这个题目
            List<PracticeContent> practiceContents = practiceContentDao.findByPracticeQuestionId(practiceQuestionDto.getId());
            if (practiceContents.size() == 0) {
                //如果没有练习题，进行更新操作
                practiceQuestionDto.setUpdatedUserData(userInfo);
                practiceQuestionDao.update(practiceQuestionDto);
                //删除知识点关系并添加新关系
                practiceQuestionAndKnowledgePointDao.deleteByPracticeQuestionId(practiceQuestionDto.getId());
                //删除公开学校关系
                practiceQuestionAndSchoolDao.deleteByPracticeQuestionId(practiceQuestionDto.getId());
            } else {
                //把练习题库id设置为空，进行添加操作
                practiceQuestionDao.setBankIdNull(practiceQuestionDto.getId());
                //获取number
                practiceQuestionDto.setName(practiceQuestionDao.findNameById(practiceQuestionDto.getId()));
                //设置创建者和更新者信息
                PracticeQuestion practiceQuestion = practiceQuestionDao.findCreateDataById(practiceQuestionDto.getId());
                setCreateUserInfo(practiceQuestionDto, practiceQuestion);
                practiceQuestionDto.setUpdatedUserData(userInfo);
                //添加
                practiceQuestionDto.setId(null);
                practiceQuestionDao.insert(practiceQuestionDto);
            }
            resultDto = ResultDto.buildSuccessData("更新成功");

        } else {
            practiceQuestionDto.setCreatedUserData(userInfo);
            practiceQuestionDto.setUpdatedUserData(userInfo);
            //设置number
            setNumber(practiceQuestionDto);
            //添加
            practiceQuestionDao.insert(practiceQuestionDto);
            resultDto = ResultDto.buildSuccessData("添加成功");
        }
        PracticeQuestionSolution solution = getSolution(practiceQuestionDto);
        if (solution != null) {
            //判断是否有解析，有则更新没有则添加
            if (Objects.isNull(solution.getId())){
                practiceQuestionSolutionDao.insert(solution);
            } else {
                practiceQuestionSolutionDao.update(solution);
            }
        }
        //添加练习题-知识点关系
        if (Objects.nonNull(practiceQuestionDto.getKnowledgePoints())&& practiceQuestionDto.getKnowledgePoints().size() > 0){
            checkKnowledgePoint(practiceQuestionDto.getKnowledgePoints());
            practiceQuestionAndKnowledgePointDao.insertList(practiceQuestionDto.getId(), practiceQuestionDto.getKnowledgePoints());
        }
        //添加的题-学校关系
        //如果是给指定学校公开
        if (practiceQuestionDto.getPublicLevel().equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            practiceQuestionAndSchoolDao.inserts(practiceQuestionDto.getId(), practiceQuestionDto.getSpecificSchoolIds());
        }
        //给本校公开
        if (practiceQuestionDto.getPublicLevel().equals(EnumConstants.publiclevelEnum.ownSchoolOpen.getValue())) {
            practiceQuestionAndSchoolDao.insert(practiceQuestionDto.getId(), userInfo.getSchoolId());
        }
        return resultDto;
    }


    /**
     *  更新练习题时需要更新题库
     */
    private void updateBank(PracticeQuestionDto practiceQuestionDto, UserInfo userInfo) {
        QuestionBank questionBank = new QuestionBank();
        questionBank.setId(practiceQuestionDto.getBankId());
        questionBank.setUpdatedUserData(userInfo);
        questionBankDao.update(questionBank);
    }

    private void setCreateUserInfo(PracticeQuestionDto practiceQuestionDto, PracticeQuestion practiceQuestion) {
        practiceQuestionDto.setCreatedDate(practiceQuestion.getCreatedDate());
        practiceQuestionDto.setCreatedBy(practiceQuestion.getCreatedBy());
        practiceQuestionDto.setIdOfCreatedBy(practiceQuestion.getIdOfCreatedBy());
        practiceQuestionDto.setRoleIdOfCreatedBy(practiceQuestion.getRoleIdOfCreatedBy());
    }

    @Override
    public Long instantlyAdd(PracticeQuestionDto practiceQuestionDto)  {
        //进行转换
        practiceQuestionConversion(practiceQuestionDto);
        //添加用户信息
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        practiceQuestionDto.setCreatedUserData(userInfo);
        practiceQuestionDto.setUpdatedUserData(userInfo);
        //转换为练习题
        //设置私有
        practiceQuestionDto.setPublicLevel(EnumConstants.publiclevelEnum.secrecy.getValue());
        //添加，并设置number,直接就是id即可
        practiceQuestionDao.insert(practiceQuestionDto);
        practiceQuestionDao.updateName(practiceQuestionDto.getId().toString(),practiceQuestionDto.getId());
        //添加练习题-知识点关系
        if (practiceQuestionDto.getKnowledgePoints() != null && practiceQuestionDto.getKnowledgePoints().size() > 0){
            checkKnowledgePoint(practiceQuestionDto.getKnowledgePoints());
            practiceQuestionAndKnowledgePointDao.insertList(practiceQuestionDto.getId(), practiceQuestionDto.getKnowledgePoints());
        }
        //添加解析器
        PracticeQuestionSolution solution = getSolution(practiceQuestionDto);
        if (solution != null) {
            practiceQuestionSolutionDao.insert(solution);
        }
        return practiceQuestionDto.getId();
    }

    @Override
    public String deletes(List<Long> ids){
        //删除相关的练习题
        int num = 0;
        //判断是否有练习使用了该题目，如果使用了，那么则改为教师立即添加的题目，如果没有使用，那么直接删除
        for (Long id : ids){
            //判断是否有练习使用了该题目
            List<PracticeContent> practiceContents = practiceContentDao.findByPracticeQuestionId(id);
            if (practiceContents.size() != 0) {
                //设置为不属于该题库的题目
                num += practiceQuestionDao.setBankIdNull(id);
            } else {
                num += practiceQuestionDao.delete(id);
                //删除和知识点的关系
                practiceQuestionAndKnowledgePointDao.deleteByPracticeQuestionId(id);
                //删除答案
                practiceQuestionSolutionDao.delete(id);
            }
        }
        return "共删除了" + num + "个练习题";
    }

    @Override
    public PracticeQuestionDto findPracticeQuestionDto(Long id){
        PracticeQuestion question = practiceQuestionDao.find(id);
        if (question == null)  {
            throw new RuntimeException("无该练习题");
        }
        //进行转换
        DozerBeanMapper mapper = new DozerBeanMapper();
        PracticeQuestionDto practiceQuestionDto = mapper.map(question, PracticeQuestionDto.class);
        //获取知识点集合
        List<KnowledgePoint> knowledgePointList = knowledgePointDao.findByPracticeQuestionId(id);
        practiceQuestionDto.setKnowledgePoints(knowledgePointList);
        //获取答案
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", id);
        List<PracticeQuestionSolution> practiceQuestionSolutions =  practiceQuestionSolutionDao.findByParams(params);
        if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
            practiceQuestionDto.setSolutionContent(practiceQuestionSolution.getSolutionContent());
            practiceQuestionDto.setOptionSolutionJson(practiceQuestionSolution.getOptionSolutionJson());
        }
        //添加学校
        List<String> publicSchools = practiceQuestionAndSchoolDao.getNameByPracticeQuestionId(question.getId());
        practiceQuestionDto.setSpecificSchools(publicSchools);
        List<Long> publicSchoolIds = practiceQuestionAndSchoolDao.getIdByPracticeQuestionId(question.getId());
        practiceQuestionDto.setSpecificSchoolIds(publicSchoolIds);
        practiceQuestionDtoConversion(practiceQuestionDto);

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
    public Long updateInPractice(PracticeQuestionDto practiceQuestionDto) {
        Long id = null;
        //判断是否是题库里面的题目
        Long bankId = practiceQuestionDao.findBankId(practiceQuestionDto.getId());
        //用于判断是否需要新添加一道题
        boolean flag = true;
        List<PracticeContent> practiceContents = practiceContentDao.findByPracticeQuestionId(practiceQuestionDto.getId());
        if (Objects.isNull(bankId)) {
            //如果不是题库里面的题,且没有关联其他练习，则不需要新添加一道题目
            flag = false;
            for (PracticeContent practiceContent : practiceContents) {
                if (!practiceContent.getPracticeId().equals(practiceQuestionDto.getPracticeId())) {
                    flag = true;
                    break;
                }
            }
        }
        //获取旧题目的类型
        Long oldPracticeQuestionId = practiceQuestionDto.getId();
        Integer oldType = practiceQuestionDao.findType(practiceQuestionDto.getId());
        if (flag) {
            //添加一道新题目
            practiceQuestionDto.setId(null);
            id = instantlyAdd(practiceQuestionDto);
        } else {
            //更新题目，由于practiceQuestionId是一定会有的
            practiceQuestionDto.setPublicLevel(EnumConstants.publiclevelEnum.secrecy.getValue());
            updateOrInsert(practiceQuestionDto);
            id = practiceQuestionDto.getId();
        }
        //更新练习内容和学生答案
        updatePracticeContentAndExercise(practiceQuestionDto, practiceContents, oldPracticeQuestionId, oldType);

        return id;
    }

    /**
     * 更新练习内容和学生答案
     */
    void updatePracticeContentAndExercise(PracticeQuestionDto practiceQuestion, List<PracticeContent> practiceContents,Long oldPracticeQuestionId, Integer oldType) {
        for (PracticeContent practiceContent : practiceContents) {
            if (practiceContent.getPracticeId().equals(practiceQuestion.getPracticeId())
                    && practiceContent.getPracticeQuestionId().equals(oldPracticeQuestionId)){
                //更新练习内容id
                practiceContent.setPracticeQuestionId(practiceQuestion.getId());
                practiceContentDao.update(practiceContent);
                //更新学生答案
                if (!practiceQuestion.getType().equals(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())) {
                    //如果练习题不是填空题，那么更新所有的练习题的作业答案为初始值
                    String exerciseJson = Arrays.toString(new boolean[practiceQuestion.getOptions().size()]);
                    practiceExerciseDao.updateExerciseByPracticeContentId(practiceContent.getId(), exerciseJson);
                }
                if (!oldType.equals(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())
                        && practiceQuestion.getType().equals(SchemeEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue())) {
                    //如果之前是填空题，现在不是填空题，需要把学生答案置空
                    practiceExerciseDao.updateExerciseByPracticeContentId(practiceContent.getId(), "");
                }

            }
        }
    }


    private PracticeQuestionSolution getSolution(PracticeQuestionDto practiceQuestionDto){
        PracticeQuestionSolution solution = new PracticeQuestionSolution();
        //添加答案
        boolean flag = Objects.nonNull(practiceQuestionDto.getSolutionContent()) && !"".equals(practiceQuestionDto.getSolutionContent())
                ||  Objects.nonNull(practiceQuestionDto.getOptionsJson()) && !"".equals(practiceQuestionDto.getOptionsJson());
        if (flag) {
            Long solutionId = practiceQuestionSolutionDao.findIdByPracticeQuestionId(practiceQuestionDto.getId());
            solution.setId(solutionId);
            solution.setOptionSolution(practiceQuestionDto.getOptionSolution());
            solution.setPracticeQuestionId(practiceQuestionDto.getId());
            solution.setOptionSolutionJson(practiceQuestionDto.getOptionSolutionJson());
            //设置解析内容
            solution.setSolutionContent(practiceQuestionDto.getSolutionContent());
            return solution;
        }
        return null;
    }

    /** 转换练习题的格式，使之可以存储到数据库 */
    private void practiceQuestionConversion(PracticeQuestionDto practiceQuestionDto) {
        //把所有提干和选项转为json
        ObjectMapper objectMapper = new ObjectMapper();
        //判断是否是选择题,并转换为json
        boolean flag = practiceQuestionDto.getType().equals(SchemeEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())
                || practiceQuestionDto.getType().equals(SchemeEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue());
        if (flag ) {
            //设置选择题
            if (Objects.isNull(practiceQuestionDto.getOptions()) || practiceQuestionDto.getOptions().size() <= 1) {
                throw new RuntimeException("选择题选项数量不足");
            } else {
                //添加文件名称，前端不一定要传递过来
                for (List<ContentPart> contentParts :practiceQuestionDto.getOptions() ){
                    contentParts.forEach(p-> {
                        if(isFile(p.getType())){
                            String name = fileService.getNameByUrl(p.getValue());
                            p.setName(name);
                        }
                    });
                }
                try {
                    practiceQuestionDto.setOptionsJson(objectMapper.writeValueAsString(practiceQuestionDto.getOptions()));
                } catch (JsonProcessingException e) {
                    log.warn(e.getMessage());
                }
            }
            //设置选择题答案
            if (Objects.isNull(practiceQuestionDto.getOptionSolution()) || practiceQuestionDto.getOptionSolution().size() == 0){
                throw new RuntimeException("未设置选择题答案");
            } else if (practiceQuestionDto.getOptionSolution().size() != practiceQuestionDto.getOptions().size()) {
                throw new RuntimeException("选择题答案设置和选择题数目不匹配");
            } else {
                try {
                    practiceQuestionDto.setOptionSolutionJson(objectMapper.writeValueAsString(practiceQuestionDto.getOptionSolution()));
                } catch (JsonProcessingException e) {
                    log.warn("jsonwarn",e);
                }
            }
        }
    }

    /**判断一个类型是否是文件类型 */
    private boolean isFile(Integer type) {
        return type.equals(SchemeEnum.contentKind.PICTURE.getValue())
                || type.equals(SchemeEnum.contentKind.VOICE.getValue())||type.equals(SchemeEnum.contentKind.VIDEO.getValue());
    }

    /** 把practiceQuestion中的json转化为object*/
    private void practiceQuestionDtoConversion(PracticeQuestionDto practiceQuestionDto) {
        ObjectMapper objectMapper = new ObjectMapper();
        try{
            if (practiceQuestionDto.getOptionsJson() != null) {
                practiceQuestionDto.setOptions(objectMapper.readValue(practiceQuestionDto.getOptionsJson(), List.class));
            }
            if (practiceQuestionDto.getOptionSolutionJson() != null) {
                practiceQuestionDto.setOptionSolution(objectMapper.readValue(practiceQuestionDto.getOptionSolutionJson(), List.class));
            }
        } catch (JsonProcessingException e) {
            log.warn("jsonwarn",e);
        }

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
            number = practiceQuestion.getBankId().toString() + practiceQuestion.getChapter() + String.format("%04d",intNumber);
        }
        practiceQuestion.setName(number);
    }


    private void checkKnowledgePoint(List<KnowledgePoint> knowledgePoints) {

        BigDecimal d = new BigDecimal("0");
        for(KnowledgePoint knowledgePoint : knowledgePoints){
            BigDecimal weight = new BigDecimal(Double.toString(knowledgePoint.getWeight()));
            d = new BigDecimal(Double.toString(d.add(weight).doubleValue()));
        }
        if (!new Double(1).equals( d.doubleValue())) {
            throw new RuntimeException("知识点权值不为1");
        }
    }
}
