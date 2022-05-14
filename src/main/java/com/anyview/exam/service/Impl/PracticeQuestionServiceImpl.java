package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.PracticeEnum;
import com.anyview.dao.*;
import com.anyview.dto.PracticeQuestionInfo;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.exam.service.PracticeQuestionService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * @author Makonike
 * @date 2022-01-20 11:26
 **/
@Service
@Slf4j
public class PracticeQuestionServiceImpl implements PracticeQuestionService {

    @Resource
    private PracticeContentDao practiceContentDao;

    @Resource
    private PracticeQuestionDao practiceQuestionDao;

    @Resource
    private PracticeDao practiceDao;

    @Resource
    private PracticeQuestionSolutionDao practiceQuestionSolutionDao;

    @Resource
    private OptionSelectDao optionSelectDao;

    @Resource
    private PracticeQuestionAndKnowledgePointDao practiceQuestionAndKnowledgePointDao;

    /**
     * 获取某个练习下的所有练习题
     * @param practiceId     练习id
     * @param isAutoEvaluate 是否是自动批改
     * @return 某个练习下的所有练习题
     */
    @Override
    public PracticeQuestionInfo getById(Long practiceId, Boolean isAutoEvaluate){

        List<PracticeQuestionListDto> practiceQuestionList = new ArrayList<>();
        PracticeQuestionInfo practiceQuestionInfo = new PracticeQuestionInfo();
        UserInfo user = null;
        if (!isAutoEvaluate){
            user = ExamApplicationHelper.getCurrentUserInfo();
        }
        // 是学生就要判断练习是不是没发布，如果没发布就不允许获取
        if(!isAutoEvaluate && EnumConstants.authorityEnum.student.getValue().equals(user.getId())){
            Practice practice = practiceDao.find(practiceId);
            if (practice == null || PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())){
                return new PracticeQuestionInfo();
            }
        }

        List<PracticeContent> practiceContents = practiceContentDao.selectByPracticeId(practiceId);
        ObjectMapper objectMapper = new ObjectMapper();
        if(practiceContents != null && practiceContents.size() > 0){
            UserInfo finalUser = user;
            practiceContents.forEach(e -> {
                PracticeQuestionListDto practiceQuestionListDto = new PracticeQuestionListDto();
                practiceQuestionListDto.setPracticeContent(e);
                PracticeQuestion practiceQuestion = practiceQuestionDao.find(e.getPracticeQuestionId());

                Practice practice = practiceDao.findWithCourseName(practiceId);
                if (practice != null){
                    practiceQuestionInfo.setPracticeName(practice.getName());
                    practiceQuestionInfo.setCourseName(practice.getCourseName());
                    // 如果是非学生可以直接获取题目答案，是学生的话要判断一下练习是不是结束状态
                    if (!isAutoEvaluate && !(EnumConstants.authorityEnum.student.getValue().equals(finalUser.getId())) || PracticeEnum.PracticeStatusEnum.end.getValue().equals(practice.getStatus())){
                        addSolution(practiceQuestionListDto, e.getPracticeQuestionId());
                    }
                }

                if(practiceQuestion != null){
                    // 获取选择题选项
                    practiceQuestion.setOptionSelects(optionSelectDao.findListByLabPracticeQuestionId(practiceQuestion.getId()));

                    practiceQuestionListDto.setPracticeQuestion(practiceQuestion);
                    practiceQuestionList.add(practiceQuestionListDto);
                }
            });
        }
        practiceQuestionInfo.setPracticeQuestionList(practiceQuestionList);
        return practiceQuestionInfo;
    }

    /**
     * 添加题目解析
     * @param practiceQuestionListDto 传输数据dto
     * @param pqId 练习题id
     */
    @Override
    public void addSolution(PracticeQuestionListDto practiceQuestionListDto, Long pqId){
        ObjectMapper objectMapper = new ObjectMapper();
        // 添加答案解析
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", pqId);
        List<PracticeQuestionSolution> practiceQuestionSolutions =  practiceQuestionSolutionDao.findByParams(params);
        if (practiceQuestionSolutions != null && practiceQuestionSolutions.size() > 0) {
            PracticeQuestionSolution practiceQuestionSolution = practiceQuestionSolutions.get(0);
            practiceQuestionListDto.setSolutionContent("");
            String solutionContent = practiceQuestionSolution.getSolutionContent();
            if (solutionContent != null && !"null".equals(solutionContent) && !"[]".equals(solutionContent)){
                practiceQuestionListDto.setSolutionContent(solutionContent);
            }
            List<Boolean> studentSolutions = new ArrayList<>();
            try {
                // 将json string转为object
                // 选择题才转
                if(practiceQuestionSolution.getOptionSolutionJson() != null){
                    studentSolutions = objectMapper.readValue(practiceQuestionSolution.getOptionSolutionJson(), List.class);
                }
                practiceQuestionListDto.setOptionSolution(studentSolutions);
            } catch (JsonProcessingException ex) {
                log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionSolutionJson:{}"
                        , practiceQuestionListDto.getPracticeQuestion().getId()
                        , practiceQuestionSolution.getOptionSolutionJson());
            }
        } else {
            practiceQuestionListDto.setSolutionContent("");
            practiceQuestionListDto.setOptionSolution(new ArrayList<>());
        }
    }

    @Override
    public void copyOptionSelect(Long srcId, Long destId) {
        List<OptionSelect> os = optionSelectDao.findListByLabPracticeQuestionId(srcId);
        if (os.size() == 0) {
            return;
        }
        os.forEach(o -> {
            o.setQuestionId(destId);
            o.setId(null);
        });
        optionSelectDao.insertBatch(os);
    }

    @Override
    public void copyKnowledgePoint(Long srcId, Long destId) {
        List<PracticeQuestionKnowledgePoint> pk = practiceQuestionAndKnowledgePointDao.findByPracticeQuestionId(srcId);
        if (pk != null && pk.size() != 0) {
            pk.forEach(k -> {
                k.setPracticeQuestionId(destId);
            });
            practiceQuestionAndKnowledgePointDao.insertBatch(pk);
        }
    }

    @Override
    public Long copy(Long id) {
        PracticeQuestion pq = practiceQuestionDao.find(id);

        pq.setId(null);
        practiceQuestionDao.insert(pq);
        // 获取答案
        Map<String, Object> params = Collections.singletonMap("practiceQuestionId", id);
        List<PracticeQuestionSolution> list =  practiceQuestionSolutionDao.findByParams(params);
        if (list != null && list.size() == 1) {
            PracticeQuestionSolution pqs = list.get(0);
            pqs.setPracticeQuestionId(pq.getId());
            pqs.setId(null);
            practiceQuestionSolutionDao.insert(pqs);
        }
        // 拷贝选项
        copyOptionSelect(id, pq.getId());
        // 拷贝关联知识点
        copyKnowledgePoint(id, pq.getId());
        return pq.getId();
    }


}
