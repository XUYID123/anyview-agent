package com.anyview.scheme.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.UserInfo;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionSolution;
import com.anyview.scheme.model.InsertAndUpdatePracticeQuestionDto;
import com.anyview.scheme.model.PracticeQuestionDto;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;
import static java.util.Collections.max;


/**
 * @author fzw
 * @date 2021-11-05 20:23
 */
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
    private ChapterDao chapterDao;
    @Autowired
    private KnowledgePointDao knowledgePointDao;
    @Autowired
    private PracticeQuestionAndSchoolDao practiceQuestionAndSchoolDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        super.baseDao = practiceQuestionDao;
    }



    @Override
    public String updateOrInsert(InsertAndUpdatePracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        String message;
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        //判断添加或更新
        PracticeQuestion practiceQuestion = practiceQuestionDto.getPracticeQuestion();
        practiceQuestionConversion(practiceQuestionDto);
        if (practiceQuestion.getId() != null) {
            practiceQuestion.setUpdatedUserData(userInfo);
            practiceQuestionDao.update(practiceQuestion);
            //判断是否存在答案
            Map<String, Long> map = Collections.singletonMap("practiceQuestionId", practiceQuestion.getId());
            List<PracticeQuestionSolution> practiceQuestionSolutions = practiceQuestionSolutionDao.findByParams(map);
            if (practiceQuestionSolutions.size() != 0) {
                //更新答案
                PracticeQuestionSolution practiceQuestionSolution = practiceQuestionDto.getSolution();
                practiceQuestionSolution.setId(practiceQuestionSolutions.get(0).getId());
                practiceQuestionSolutionDao.update(practiceQuestionSolution);
            }
            //删除知识点关系并添加新关系
            practiceQuestionAndKnowledgePointDao.deleteByPracticeQuestionId(practiceQuestion.getId());
            //删除公开学校关系
            practiceQuestionAndSchoolDao.deleteByPracticeQuestionId(practiceQuestion.getId());
            message = "更新成功";
        } else {
            //添加练习
            practiceQuestion.setCreatedUserData(userInfo);
            practiceQuestion.setUpdatedUserData(userInfo);
            practiceQuestionDao.insert(practiceQuestion);
            //更新number
            updaterNumber(practiceQuestion);
            //添加答案
            if (practiceQuestionDto.getSolution() != null) {
                practiceQuestionDto.getSolution().setPracticeQuestionId(practiceQuestion.getId());
                practiceQuestionSolutionDao.insert(practiceQuestionDto.getSolution());
            }
            message = "添加成功";
        }
        //添加练习题-知识点关系
        if (practiceQuestionDto.getKnowledgePointIds() != null && practiceQuestionDto.getKnowledgePointIds().size() > 0){
            practiceQuestionAndKnowledgePointDao.insertList(practiceQuestion.getId(), practiceQuestionDto.getKnowledgePointIds());
        }
        //添加的题-学校关系
        if (practiceQuestion.getPublicLevel().equals(EnumConstants.publiclevelEnum.schoolOpen.getValue())) {
            practiceQuestionAndSchoolDao.inserts(practiceQuestion.getId(), Arrays.asList(practiceQuestionDto.getSchoolIds()));
        }
        return message;
    }


    @Override
    public String deletes(List<Long> ids){
        //删除相关的练习题
        int num = 0;
        for (Long id : ids){
            num += practiceQuestionDao.delete(id);
            //删除和知识点的关系
            practiceQuestionAndKnowledgePointDao.deleteByPracticeQuestionId(id);
            //删除答案
            practiceQuestionSolutionDao.deleteByPracticeQuestionId(id);
        }
        return "共删除了" + num + "个练习题";
    }

    @Override
    public PracticeQuestionDto findPracticeQuestionDto(Long id) throws JsonProcessingException {
        PracticeQuestion question = practiceQuestionDao.find(id);
        if (question == null)  {
            throw new RuntimeException("无该练习题");
        }
        //进行转换
        PracticeQuestionDto practiceQuestionDto = new PracticeQuestionDto();
        practiceQuestionDto.setPracticeQuestion(question);
        //获取知识点集合
        List<KnowledgePoint> knowledgePointList = knowledgePointDao.findByPracticeQuestionId(id);
        practiceQuestionDto.setKnowledgePoints(knowledgePointList);
        //获取答案
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", id);
        List<PracticeQuestionSolution> practiceQuestionSolution =  practiceQuestionSolutionDao.findByParams(params);
        if (practiceQuestionSolution != null && practiceQuestionSolution.size() > 0) {
            practiceQuestionDto.setSolution(practiceQuestionSolution.get(0));
        }
        //添加学校
        List<String> publicSchools = practiceQuestionAndSchoolDao.getNameByPracticeQuestionId(question.getId());
        practiceQuestionDto.setPublicSchools(publicSchools);
        practiceQuestionDtoConversion(practiceQuestionDto);
        return practiceQuestionDto;
    }

    @Override
    public AnyviewPageInfo<PracticeQuestionDto> findSimplePracticeQuestionByPage(Integer pageNumber, Integer pageSize, Map<String, Object> params) {
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, params);
        if (anyviewPageable.isPageable()) {
            PageHelper.startPage(anyviewPageable.getPageNumber(), anyviewPageable.getPageSize());
        }
        List<PracticeQuestion> practiceQuestions = practiceQuestionDao.findSimplePracticeQuestionByPage(params);
        List<PracticeQuestionDto> practiceQuestionDtos = new LinkedList<>();
        //添加学校
        for (PracticeQuestion practiceQuestion : practiceQuestions) {
            List<String> publicSchools = practiceQuestionAndSchoolDao.getNameByPracticeQuestionId(practiceQuestion.getId());
            PracticeQuestionDto practiceQuestionDto = new PracticeQuestionDto();
            practiceQuestionDto.setPracticeQuestion(practiceQuestion);
            practiceQuestionDto.setPublicSchools(publicSchools);
            practiceQuestionDtos.add(practiceQuestionDto);
        }
        return new AnyviewPageInfo<>(practiceQuestionDtos);
    }

    @Override
    public List<PracticeQuestion> findByUser() {
        UserInfo userInfo = SchemeApplicationHelper.getCurrentUserInfo();
        Map<String, Object> param = new HashMap<>();
        param.put("idOfCreatedBy", userInfo.getId());
        param.put("roleIdOfCreatedBy", userInfo.getRoleId());
        return practiceQuestionDao.findSimplePracticeQuestionByPage(param);
    }

    /** 转换练习题的格式，使之可以存储到数据库 */
    private void practiceQuestionConversion(InsertAndUpdatePracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        //把所有提干和选项转为json
        ObjectMapper objectMapper = new ObjectMapper();
        PracticeQuestion practiceQuestion = practiceQuestionDto.getPracticeQuestion();
        practiceQuestion.setQuestionStemJson(objectMapper.writeValueAsString(practiceQuestion.getQuestionStem()));
        //判断是否是选择题,并转换为json
        boolean flag = practiceQuestion.getType().equals(SchemeEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())
                || practiceQuestion.getType().equals(SchemeEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue());
        if (flag && practiceQuestion.getOptions() != null) {
            practiceQuestion.setOptionsJson(objectMapper.writeValueAsString(practiceQuestion.getOptions()));
        }
        //判断是否有答案
        PracticeQuestionSolution practiceQuestionSolution = practiceQuestionDto.getSolution();
        if (practiceQuestionSolution != null) {
            practiceQuestionSolution.setSolutionContentJson(objectMapper.writeValueAsString(practiceQuestionSolution.getSolutionContent()));
        }
    }

    /** 把practiceQuestion中的json转化为object*/
    private void practiceQuestionDtoConversion(PracticeQuestionDto practiceQuestionDto) throws JsonProcessingException {
        ObjectMapper objectMapper = new ObjectMapper();
        PracticeQuestion practiceQuestion = practiceQuestionDto.getPracticeQuestion();
        if (practiceQuestion.getQuestionStemJson() != null) {
            practiceQuestion.setQuestionStem(objectMapper.readValue(practiceQuestion.getQuestionStemJson(), List.class));
        }
        if (practiceQuestion.getOptionsJson() != null) {
            practiceQuestion.setOptions(objectMapper.readValue(practiceQuestion.getOptionsJson(), List.class));
        }
        if (practiceQuestionDto.getSolution() != null) {
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionDto.getSolution();
            practiceQuestionSolution.setSolutionContent(objectMapper.readValue(practiceQuestionSolution.getSolutionContentJson(), List.class));
        }
    }

    private void updaterNumber(PracticeQuestion practiceQuestion) {
        String chapterNumber = chapterDao.findNumberById(practiceQuestion.getChapterId());
        String number;
        if (chapterNumber == null) {
            //说明number不存在
            throw new RuntimeException("无法获取广联章节的number");
        }
        //更具该章节id来获取所有number
        List<String> numbers = practiceQuestionDao.findNumberByChapterId(practiceQuestion.getChapterId());
        //获取原本的题库中最大的编号，并+1;
        numbers.removeAll(Collections.singleton(null));
        if (numbers.size() == 0) {
            number = chapterNumber + "001";
        } else {
            List<Integer> endNumbers = numbers.stream().map(Integer::parseInt).collect(Collectors.toList());
            int intNumber = max(endNumbers) + 1;
            number = String.format("%08d",intNumber);
        }
        practiceQuestionDao.updateNumber(number, practiceQuestion.getId());
    }


}
