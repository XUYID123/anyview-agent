package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.dao.ExerciseDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.service.QuestionService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.XMLUtil;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.HandleErrorOrderConstants.*;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.createCodeHandlerIdOfCurrentUser;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getHandlerById;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-19 17:52
 */
@Service
public class ExerciseServiceImpl implements ExerciseService {

    private final ExerciseDao exerciseDao;

    @Resource
    private QuestionService questionService;


    @Autowired
    public ExerciseServiceImpl(ExerciseDao exerciseDao) {
        this.exerciseDao = exerciseDao;
    }


    @Override
    public ResultDto<?> getErrorOrder(Integer exerciseId) {
        Exercise exercise =  exerciseDao.getExerciseByEid(exerciseId);

        Map<String, String> errorOrder = new LinkedHashMap<>();
        if (exercise.getErrorOrder() != null) {
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        }
        return ResultDto.buildSuccessData(errorOrder);
    }

    @Override
    public ResultDto<?> handleErrorOrder(String order, String action, Integer exerciseId) {
        Exercise exercise =  exerciseDao.getExerciseByEid(exerciseId);
        Map<String, String> errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);

        int count = 0;
        for (String od : errorOrder.keySet()) {
            if (errorOrder.get(od).charAt(1) == '1') {
                count++;
            }
        }
        if (count == errorOrder.size() - 1 && DISABLE.equals(action) && exercise.getExerciseStatus() != TWO) {
            return ResultDto.buildSimpleErrorMessage(FAILED);
        }

        if (REMOVE.equals(action) && exercise.getExerciseStatus() != TWO) {
            return ResultDto.buildSimpleErrorMessage(FAILED);
        }
        errorOrder = getHandlerById(createCodeHandlerIdOfCurrentUser()).handleErrorOrder(order, action, errorOrder);
        if (errorOrder.isEmpty()) {
            exercise.setRandom(0);
        }
        exercise.setErrorOrder(JSON.toJSONString(errorOrder));

        saveRandom(exercise);
        return ResultDto.buildSuccessMessage(SUCCESS);
    }

    @Override
    public ResultDto<?> getBreakpoints(Integer exerciseId) {
        Exercise exercise = exerciseDao.getExerciseByEid(exerciseId);
        if (exercise.getBreakpoints() != null) {
            return ResultDto.buildSuccessData(JSON.parseArray(exercise.getBreakpoints()));
        }
        return ResultDto.buildSimpleErrorMessage("获取失败，请刷新页面");
    }


    @Override
    public ResultDto<?> getPastCode(Integer exerciseId, Integer type) {
        Exercise exercise = exerciseDao.getExerciseByEid(exerciseId);

        String code = type == 0 ? exercise.getFirstPastCode() : exercise.getLastPastCode();
        if (code != null) {
            try {
                code = XMLUtil.exerciseContent(code);
            } catch (DocumentException e) {
                e.printStackTrace();
            }
        }
        return ResultDto.buildSuccessData(code);
    }

    @Override
    public ResultDto<?> saveStudentCode(Integer exerciseId, String studentCode) throws TransformerConfigurationException {
        Exercise exercise = exerciseDao.getExerciseByEid(exerciseId);
        exercise.setContent(new XMLUtil().stringToXML_String(studentCode));
        if (exerciseDao.saveExercise1(exercise) == 1) {
            return ResultDto.buildSuccessMessage("保存成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("保存失败，请尝试重新保存");
        }
    }

    @Override
    public int updateExercise(Exercise exercise1) {
        return exerciseDao.saveExercise1(exercise1);
    }

    @Override
    public Exercise getExercise(int eid) {
        return exerciseDao.getExerciseByEid(eid);
    }

    @Override
    public void saveRandom(Exercise exercise) {
        exerciseDao.saveRandom(exercise);
    }

    @Override
    public void savePastCode(Exercise exercise) {
        exerciseDao.savePastCode(exercise);
    }

    @Override
    public void savePoints(Exercise exercise) {
        exerciseDao.savePoints(exercise);
    }

    @Override
    public List<String> getExerciseWatchPoints(Exercise exercise) {
        String wpStr = exercise.getWatchpoints();
        List<String> watchPointList = new ArrayList<>();
        if (wpStr != null && !GdbApplicationHelper.getCurrentUserInfo().isTeacher()) {
            Map<String, String> watchpoints = JSON.toJavaObject(JSON.parseObject(wpStr), Map.class);
            for (int i = 1; i < watchpoints.size() + 1; i++) {
                watchPointList.add(watchpoints.get(String.valueOf(i)));
            }
        }
        return watchPointList;
    }

    @Override
    public void resetExerciseWorkDataAccordingToQuestionUpdateTime(Exercise exercise) {
        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        Date questionUpdateTime = question.getUpdatedDate();
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            exercise.setRandom(0);
            exercise.setErrorOrder("{}");
            exercise.setRandomUpdateTime(Calendar.getInstance().getTime());
            saveRandom(exercise);
        }

    }

//    @Override
//    public void updateStatus(int sid) {
//        exerciseDao.updateStatus(sid);
//    }
//
//    @Override
//    public void saveExam(int eid) {
//        exerciseDao.saveExam(eid);
//    }
}
