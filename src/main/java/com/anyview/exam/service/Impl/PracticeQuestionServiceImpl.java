package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.PracticeEnum;
import com.anyview.dao.PracticeContentDao;
import com.anyview.dao.PracticeDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeContent;
import com.anyview.entity.PracticeQuestion;
import com.anyview.exam.service.PracticeQuestionService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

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

    /**
     * 获取某个练习下的所有练习题
     * @param practiceId 练习id
     * @return 某个练习下的所有练习题
     */
    @Override
    public List<PracticeQuestionListDto> getById(Long practiceId){

        List<PracticeQuestionListDto> practiceQuestionList = new ArrayList<>();
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        // 是学生就要判断练习是不是没发布，如果没发布就不允许获取
        if(EnumConstants.authorityEnum.student.getValue().equals(user.getRoleId())){
            Practice practice = practiceDao.find(practiceId);
            if (practice == null || PracticeEnum.PracticeStatusEnum.notStarted.getValue().equals(practice.getStatus())){
                return practiceQuestionList;
            }
        }

        List<PracticeContent> practiceContents = practiceContentDao.selectByPracticeId(practiceId);
        ObjectMapper objectMapper = new ObjectMapper();
        if(practiceContents != null && practiceContents.size() > 0){
            practiceContents.forEach(e -> {
                PracticeQuestionListDto practiceQuestionListDto = new PracticeQuestionListDto();
                practiceQuestionListDto.setPracticeContent(e);
                PracticeQuestion practiceQuestion = practiceQuestionDao.find(e.getPracticeQuestionId());
                if(practiceQuestion != null){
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
                }
            });
        }
        return practiceQuestionList;
    }
}
