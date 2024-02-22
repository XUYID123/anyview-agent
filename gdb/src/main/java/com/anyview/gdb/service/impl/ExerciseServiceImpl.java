package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.dao.ExerciseDao;
import com.anyview.dao.ExerciseVersionDao;
import com.anyview.dao.QuestionDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.entity.ExerciseVersion;
import com.anyview.entity.Question;
import com.anyview.gdb.enums.ExerciseStatusEnum;
import com.anyview.gdb.enums.constants.MqConstants;
import com.anyview.gdb.enums.constants.ProblemTypeConstants;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.service.QuestionService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.RedisUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.utils.AnyviewSystemUtil;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationAdapter;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.HandleErrorOrderConstants.*;
import static com.anyview.gdb.constant.DebugConstants.RunConstants.CURLY_BRACKET;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-19 17:52
 */
@Slf4j
@Service
public class ExerciseServiceImpl implements ExerciseService {

    @Resource
    private final ExerciseDao exerciseDao;

    @Resource
    private CourseArrangeDao courseArrangeDao;

    @Resource
    private QuestionDao questionDao;

    @Resource
    private QuestionService questionService;

    @Resource
    private RabbitTemplate rabbitTemplate;

    @Resource
    private ExerciseVersionDao exerciseVersionDao;

    @Autowired
    public ExerciseServiceImpl(ExerciseDao exerciseDao) {
        this.exerciseDao = exerciseDao;
    }

    @Override
    public int getExerciseLanguageType(Integer exerciseId) {
        return questionDao.getQuestionLanguageByExerciseId(exerciseId);
    }


    @Override
    public ResultDto<?> getErrorOrder(Integer exerciseId) {
        Exercise exercise = exerciseDao.getExerciseByEid(exerciseId);

        Map<String, String> errorOrder = new LinkedHashMap<>();
        if (exercise.getErrorOrder() != null) {
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        }
        return ResultDto.buildSuccessData(errorOrder);
    }

    @Override
    public ResultDto<?> handleErrorOrder(String order, String action, Integer exerciseId) {
        Exercise exercise = exerciseDao.getExerciseByEid(exerciseId);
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
        errorOrder = getHandlerOfCurUserIfNullWillReCreate(getExerciseLanguageType(exerciseId), 1).handleErrorOrder(order, action, errorOrder);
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
        if (exercise != null) {
            return ResultDto.buildSuccessData(JSON.parseArray(exercise.getBreakpoints()));
        }
        return ResultDto.buildSimpleErrorMessage("获取失败");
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

    /*   新加一个  autoSave  字段  用来判断用户是主动点击保存代码还是点击关闭 进行保存 */
    @Override
    public ResultDto<?> saveStudentCode(Integer exerciseId, String studentCode, Boolean isTeacher, Integer autoSave) throws TransformerConfigurationException {
        if (isTeacher) {
            return ResultDto.buildSimpleErrorMessage("保存失败，您没有权限修改并保存代码");
        }

        Exercise exercise = exerciseDao.getExerciseByEid(exerciseId);
        /*这个是代码格式转化*/
        exercise.setContent(new XMLUtil().stringToXML_String(studentCode));
        //new XMLUtil().parseDocument(); 这个是代码转化回来的代码


        // 新加的自动保存

        if (exerciseDao.saveExercise1(exercise) == 1) {
            Long studentId = GdbApplicationHelper.getCurrentUserInfo().getId();
            Integer saveMultipleVersionCode = null;
            try {
                saveMultipleVersionCode = courseArrangeDao.isSaveMultipleVersionCode(studentId, Long.valueOf(exerciseId));
            } catch (Exception e) {
                saveMultipleVersionCode = 1;
            }

            if (saveMultipleVersionCode != null && saveMultipleVersionCode == 1 && autoSave != null) {
                try {
                    Exercise exerciseByEid = exerciseDao.getExerciseByEid(exerciseId);
                    ExerciseVersion exerciseVersion = new ExerciseVersion(exerciseByEid);
                    exerciseVersion.setSid(studentId);
                    exerciseVersion.setAutoSave(autoSave);
                    exerciseVersionDao.insert(exerciseVersion);
                } catch (Exception e) {
                    return ResultDto.buildSimpleErrorMessage("当前代码保存成功，但是多版本代码保存失败 请尝试重新保存");
                }
            }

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

    @Override
    public void resetRunExercise(Exercise exercise) {
        exercise.setRandom(0);
        exercise.setErrorOrder(CURLY_BRACKET);
        exercise.setRandomUpdateTime(Calendar.getInstance().getTime());
    }

    @Override
    public Boolean isEndedExam(Exercise exercise) {
        return exercise.getKind() != null && exercise.getKind() == 1 && exercise.getExerciseStatus() == 2;
    }

    @Override
    public void saveRecord(Data data, Exercise exercise) {
        exercise.setRightDataCount(exercise.getRightDataCount() + data.getRight_num());
        exercise.setErrorDataCount(exercise.getErrorDataCount() + data.getError_num());
        if (!data.getException().isEmpty()) {
            exercise.setExceptionCount(exercise.getExceptionCount() + 1);
        }
        updateExercise(exercise);
    }

    @Override
    @Transactional
    public void saveRunResult(Data data, boolean isTeacher, Exercise exercise, Map errorOrder, boolean endedExam, Integer kind) {
        if (data.isEnd() && !isTeacher) {
            setRandom(data, exercise);
            if ((errorOrder == null || errorOrder.isEmpty()) && data.getRight_num() > 0 && data.getError_num() == 0 &&
                    "".equals(data.getException())) {
                if (exercise.getFirstPastTime() == null) {
                    exercise.setFirstPastTime(getDate());
                }
                String studentAnswer = exercise.getContent();
                if (exercise.getFirstPastCode() == null) {
                    exercise.setFirstPastCode(studentAnswer);
                    exercise.setLastPastCode(studentAnswer);
                    savePastCode(exercise);
                    //保存第一次通过热点数据
                    saveResultToRedis(data, exercise, "complete");
                    //代码检测，只检测第一次通过的,事务提交后检测
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronizationAdapter() {
                        @Override
                        public void afterCommit() {
                            if (kind < ProblemTypeConstants.EXAMPLES_PROBLEM) {
                                detectCode(exercise);
                            }
                        }
                    });
                } else {
                    exercise.setLastPastCode(studentAnswer);
                    savePastCode(exercise);
                }


                if (!endedExam) {
                    exercise.setExerciseStatus(2);
                    exercise.setRunRightCount(exercise.getRunRightCount() + 1);
                }

            } else if (data.getError_num() > 0 && !endedExam) {
                exercise.setRunErrCount(exercise.getRunErrCount() + 1);
                if (!ExerciseStatusEnum.COMPLETED.getStatus().equals(exercise.getExerciseStatus())) {
                    exercise.setExerciseStatus(1);
                }
            }

            if (!endedExam) {
                exercise.setRightDataCount(exercise.getRightDataCount() + data.getRight_num());
                exercise.setErrorDataCount(exercise.getErrorDataCount() + data.getError_num());
            }

            exercise.setLastPastTime(getDate());
            updateExercise(exercise);



            // 新加的自动保存  我觉得应该只要 run 和 关闭 以及自主代码保存
            Long exerciseId = exercise.getEid();
            Long studentId = GdbApplicationHelper.getCurrentUserInfo().getId();
            Integer saveMultipleVersionCode = courseArrangeDao.isSaveMultipleVersionCode(studentId, Long.valueOf(exerciseId));

            if (saveMultipleVersionCode != null && saveMultipleVersionCode == 1 ) {
                    Exercise exerciseByEid = exerciseDao.getExerciseByEid(Math.toIntExact(exerciseId));
                    ExerciseVersion exerciseVersion = new ExerciseVersion(exerciseByEid);
                    exerciseVersion.setSid(studentId);
                    exerciseVersion.setAutoSave(1);
                    exerciseVersionDao.insert(exerciseVersion);
            }
        }


    }


    @Override
    public void saveResultToRedis(Data data, Exercise exercise, String operation) {

        // Key: operation:complete/compile/run/debug:cid:vid
        String key = "operation:" + operation + ":" + exercise.getCid() + ":" + exercise.getVid();
        // Score:currentTimeMillis
        long score = System.currentTimeMillis();
        // Value: sid-pid(-errorDataCount)-时间戳后8位
        String value = exercise.getSid() + "-" + exercise.getPid();

        // 运行才保存errorDataCount
        if ("run".equals(operation)) {
            // 题目已经完成后，errorDataCount一律设为0
            if (exercise.getExerciseStatus().equals(ExerciseStatusEnum.COMPLETED.getStatus())) {
                value += "-0";
            } else {
                value += "-" + data.getError_num();
            }
        }

        value += "-" + score % 100000000L;

        RedisUtil.zSet(key, value, score);
        RedisUtil.expireat(key, AnyviewSystemUtil.getEndTime());

    }

    @Override
    public void detectCode(Exercise exercise) {
        HashMap<String, Integer> map = new HashMap<>(4);
        map.put("eid", exercise.getEid().intValue());
        rabbitTemplate.convertAndSend(MqConstants.DIRECT_EXCHANGE, MqConstants.CODEBASE_ROUTING, map);
        log.info("发送的消息为：{}", map);
    }

    @Override
    public void setRandom(Data data, Exercise exercise) {

        Map<String, String> errorOrderMap = data.getErrorOrder();
        if (!(!data.getException().isEmpty() || data.getError_num() != 0 || errorOrderMap.size() <= 0 || "quitDebug".equals(data.getStatus()))) {
            List<String> keySet = new ArrayList<>(errorOrderMap.keySet());
            for (String o : keySet) {
                if (errorOrderMap.get(o).charAt(0) != '1' && errorOrderMap.get(o).charAt(1) != '1') {
                    errorOrderMap.remove(o);
                }
            }
        }
        /* 只剩下最后一组错误数据时，将其状态更新为未被禁用 */
        int count = 0;
        String orderRecord = "";
        for (String o : errorOrderMap.keySet()) {
            if (errorOrderMap.get(o).charAt(0) != '1') {
                count++;
                orderRecord = o;
            }
        }

        if (count == 1) {
            StringBuilder errorResult = new StringBuilder(errorOrderMap.get(orderRecord));
            errorResult.setCharAt(1, '0');
            errorOrderMap.replace(orderRecord, errorResult.toString());
        }
        data.setErrorOrder(new HashMap<>(errorOrderMap));

        long randomSeed = data.getRandomSeed();
        Map<String, String> errorOrder = data.getErrorOrder();
        List<String> keySet = new ArrayList<>(errorOrder.keySet());
        for (String order : keySet) {
            if (errorOrder.get(order).charAt(0) == '1') {
                errorOrder.remove(order);
            } else if (errorOrder.get(order).charAt(0) == '2') {
                errorOrder.replace(order, "0" + errorOrder.get(order).substring(1));
            }
        }

        //System.out.println("saving random: " + random);
        exercise.setRandom(randomSeed);
        exercise.setErrorOrder(JSON.toJSONString(errorOrder));
        exercise.setRandomUpdateTime(getDate());

        saveRandom(exercise);

    }

    public Date getDate() {
        Calendar calendar = Calendar.getInstance();
//        calendar.add(Calendar.HOUR, 8);
        return calendar.getTime();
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
