package com.anyview.exam.service.Impl;

import com.anyview.dao.PracticeContentDao;
import com.anyview.dao.PracticeQuestionDao;
import com.anyview.dto.PracticeQuestionListDto;
import com.anyview.entity.PracticeContent;
import com.anyview.entity.PracticeQuestion;
import com.anyview.exam.service.PracticeQuestionService;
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
