package com.anyview.exam.service.Impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.exam.service.ExerciseService;
import com.anyview.exam.service.QuestionService;
import com.anyview.service.impl.BaseServiceImpl;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Author CZM
 * @create 2020/11/8
 */
@Service
public class ExerciseServiceImpl extends BaseServiceImpl<Long, Exercise> implements ExerciseService {
    @Autowired
    private ExerciseDao exerciseDao;

    @Autowired
    private QuestionService questionService;
    /**
     *	默认学生答案
     */
    public static String defaultContent = "未查询到答案，有可能是学生从未保存过这道题目的答案。";

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = exerciseDao;
    }

    @Override
    public Map<String, String> getAnswerByExerciseId(Long exerciseId) {
        Exercise exercise = find(exerciseId);
        Question question = questionService.find(exercise.getPid());
        Map<String, String> answer = new HashMap<>(4);
        answer.put("questionContent",question.getSubject());
        answer.put("questionAnswer",question.getStdAnswer());
        answer.put("studentContent", getText(exercise.getContent()));
        answer.put("studentExamCode", getText(exercise.getExamCode()));
        return answer;

    }

    @Override
    public Exercise findForChangeTime(Long eid) {
        return exerciseDao.findForChangeTime(eid);
    }

    @Override
    public void updateExerciseTime(Exercise exercise) {
        exerciseDao.updateExerciseTime(exercise);
    }

    /**
     * 解析xml学生答案
     * @param answer
     * @return
     */
    private static String getText(String answer){
        if (answer == null){
            return defaultContent;
        }
        Document document = null;
        try {
            document = DocumentHelper.parseText(answer);
            Element root = document.getRootElement();
            return root.getText();
        } catch (DocumentException e) {
            return defaultContent;
        }
    }

}
