package com.anyview.exam.service.Impl;

import com.anyview.dao.PracticeContentDao;
import com.anyview.dao.PracticeExerciseDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.dto.ResultDto;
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
     *  <br/> ==========关于参数 <br/>
     * studentId 学生id 必选  <br/>
     * courseArrangeId 课程编排id 可选  <br/>
     * @param pageable 分页数据  <br/>
     * ==========以下为可排序字段 <br/>
     * name 练习名  <br/>
     * questionNumber 所含问题  <br/>
     * submitNumber 提交人数  <br/>
     * beginTime 开始时间  <br/>
     * finishTime 截至时间  <br/>
     * status 状态 0-进行中 1-未进行 2-已结束  <br/>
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
    public ResultDto<?> submit(Long practiceId, List<PracticeQuestionExercise> practiceQuestionExercises, Long studentId) {
        Date currentTime = new Date();
        Map<String, Object> map = new HashMap<>(1);
        // TODO: 这里应该限制学生提交能搜索的练习范围
        map.put("id", practiceId);
        List<Practice> practices = practiceService.findByParams(map);
        if(practices.size() == 0){
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        Practice practice = practices.get(0);
        // 未开始
        if(practice.getStatus() == 1){
            return ResultDto.buildSimpleErrorMessage("练习未开始!");
        }
        // 已结束
        if(practice.getFinishTime().before(currentTime) || practice.getStatus() == 2){
            return ResultDto.buildSimpleErrorMessage("练习已结束!");
        }

        // 删除上一次的学生答案, 如果是第一次提交就自增提交人数
        if(practiceExerciseDao.deleteAllExercise(practiceId, studentId) <= 0){
            practiceService.incrSubmitNumber(practiceId);
        }
        // 设置
        practiceQuestionExercises.forEach(e -> {
            e.setStudentId(studentId);
            e.setSubmitTime(currentTime);
        });
        return practiceExerciseDao.insertExercise(practiceQuestionExercises) > 0
                ? ResultDto.buildSuccessMessage("提交成功！") : ResultDto.buildSimpleErrorMessage("提交失败，请联系教师或管理员！");
    }

    @Override
    public List<PracticeQuestionExercise> getList(Long practiceId, Long studentId) {
        return practiceExerciseDao.selectList(practiceId, studentId);
    }

    /**
     * 获取某个练习下的所有练习题
     * @param practiceId 练习id
     * @return 某个练习下的所有练习题
     */
    @Override
    public List<PracticeQuestionListDto> getById(Long practiceId){

        List<PracticeQuestionListDto> practiceQuestionList = new ArrayList<>();
        List<PracticeContent> practiceContents = practiceContentDao.selectByPracticeId(practiceId);
        ObjectMapper objectMapper = new ObjectMapper();
        if(practiceContents == null){
            return null;
        }
        practiceContents.forEach(e -> {
            PracticeQuestionListDto practiceQuestionListDto = new PracticeQuestionListDto();
            practiceQuestionListDto.setPracticeContent(e);
            PracticeQuestion practiceQuestion = practiceQuestionDao.find(e.getPracticeQuestionId());
            // 转换题干和选项 json为obj
            try {
                if (practiceQuestion.getOptionsJson() != null) {
                    practiceQuestion.setOptions(objectMapper.readValue(practiceQuestion.getOptionsJson(), List.class));
                }
            } catch (JsonProcessingException ex) {
                log.warn(">> json格式转换obj失败！ > practiceQuestionId:{} > optionJson:{}", e.getId(), practiceQuestion.getOptionsJson());
            }
            practiceQuestionListDto.setPracticeQuestion(practiceQuestion);
            practiceQuestionList.add(practiceQuestionListDto);
        });
        return practiceQuestionList;
    }

}
