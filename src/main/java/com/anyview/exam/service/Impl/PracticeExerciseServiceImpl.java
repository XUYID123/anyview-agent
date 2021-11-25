package com.anyview.exam.service.Impl;

import com.anyview.dao.PracticeContentDao;
import com.anyview.dao.PracticeExerciseDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.*;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.service.PracticeService;
import com.anyview.service.impl.BaseServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.util.*;

/**
 * 练习-service
 * 主要用来写学生端的操作
 * @author Makonike
 * @date 2021-11-21 11:19
 **/
@Service
@Slf4j
public class PracticeExerciseServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeExerciseService {

    @Autowired
    private PracticeExerciseDao practiceExerciseDao;

    @Autowired
    private PracticeService practiceService;

    @Autowired
    private PracticeQuestionDao practiceQuestionDao;

    @Autowired
    private PracticeContentDao practiceContentDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceExerciseDao;
    }

    /**
     * 学生查找自己的所有练习，可筛选课程和各种字段排序
     * ==========关于参数
     * studentId 学生id 必选
     * courseArrangeId 课程编排id 可选
     * @param pageable 分页数据
     * ==========以下为可排序字段
     * name 练习名
     * questionNumber 所含问题
     * submitNumber 提交人数
     * beginTime 开始时间
     * finishTime 截至时间
     * status 状态 0-进行中 1-未进行 2-已结束
     * @return 学生自己的所有练习
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        return super.findByPage(pageable);
    }

    /**
     * 提交练习 提交的时候直接覆盖上一次的提交
     * @param practiceId 练习id
     * @param practiceQuestionExercises 学生答案
     * @param studentId 学生id
     */
    @Override
    @Transactional(rollbackFor = {RuntimeException.class, Error.class})
    public Long submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId) {
        Map<String, Object> map = new HashMap<>(1);
        Date currentTime = new Date();
        map.put("id", practiceId);
        List<Practice> practices = practiceService.findByParams(map);
        if(practices == null || practices.size() == 0){
            return null;
        }
        Practice practice = practices.get(0);
        // 未开始
        if(practice.getStatus() == 1){
            return null;
        }
        // 已结束
        if(practice.getFinishTime().before(currentTime)){
            return null;
        }

        // 删除上一次的学生答案, 如果是第一次提交就自增提交人数
        if(practiceExerciseDao.deleteAllExercise(practiceId, studentId) <= 0){
            practiceService.incrSubmitNumber(practiceId);
        }
        ObjectMapper objectMapper = new ObjectMapper();
        // 保存练习答案
        practiceQuestionExercises.forEach(e -> {
            e.setStudentId(studentId);
            e.setSubmitTime(currentTime);
            try {
                /// 将学生答案转换为json存储
                e.setExerciseContentJson(objectMapper.writeValueAsString(e.getExerciseContent()));
            } catch (JsonProcessingException ex) {
                log.warn(">> obj格式转换json失败！ > practiceContentId:{} > content:{}", e.getId(), e.getPracticeContent());
            }
        });
        return practiceExerciseDao.insertExercise(practiceQuestionExercises);
    }

    @Override
    public List<PracticeQuestionExercise> getList(Long practiceId, Long studentId) {
        List<PracticeQuestionExercise> practiceQuestionExercises = practiceExerciseDao.selectList(practiceId, studentId);
        ObjectMapper objectMapper = new ObjectMapper();

        // 转换每题答案为json格式
        practiceQuestionExercises.forEach(e -> {
            try {
                // 转换答案json为obj
                e.setExerciseContent(objectMapper.readValue(e.getExerciseContentJson(), List.class));
            } catch (JsonProcessingException ex) {
                log.warn(">> json格式转换obj失败！ > exercisesId:{} > content:{}", e.getId(), e.getExerciseContentJson());
            }
        });

        return practiceQuestionExercises;
    }

    /**
     * 获取某个练习下的所有练习题
     * @param practiceId 练习id
     * @return 某个练习下的所有练习题
     */
    @Override
    public List<PracticeQuestion> getById(Long practiceId){

        List<PracticeContent> practiceContents = practiceContentDao.selectByPracticeId(practiceId);
        ObjectMapper objectMapper = new ObjectMapper();
        List<PracticeQuestion> practiceQuestions = new ArrayList<>();
        if(practiceContents == null){
            return null;
        }
        practiceContents.forEach(e -> {
            log.info(e + "");
            PracticeQuestion practiceQuestion = practiceQuestionDao.find(e.getPracticeQuestionId());
            // 转换题干和选项 json为obj
            if (practiceQuestion.getQuestionStemJson() != null) {
                try {
                    practiceQuestion.setQuestionStem(objectMapper.readValue(practiceQuestion.getQuestionStemJson(), List.class));

                    if (practiceQuestion.getOptionsJson() != null) {
                        practiceQuestion.setOptions(objectMapper.readValue(practiceQuestion.getOptionsJson(), List.class));
                        /// 将所有答案的正确与否都改为否
//                    practiceQuestion.getOptions().forEach(o -> {
//                        o.setCorrect(false);
//                    });
                    }
                } catch (JsonProcessingException ex) {
                    log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > stemJson:{} > optionJson:{}", e.getId(), practiceQuestion.getQuestionStemJson(), practiceQuestion.getOptionsJson());
                }
            }
            practiceQuestions.add(practiceQuestion);
        });
        return practiceQuestions;
    }

}
