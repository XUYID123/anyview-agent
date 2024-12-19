package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.dto.*;
import com.anyview.entity.Exercise;
import com.anyview.entity.ExerciseVersion;
import com.anyview.entity.Question;
import com.anyview.gdb.enums.ExerciseStatusEnum;
import com.anyview.gdb.enums.MatchType;
import com.anyview.gdb.enums.constants.ProblemTypeConstants;
import com.anyview.gdb.factory.XdbCodeHandlerFactory;
import com.anyview.gdb.service.*;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.SensitiveWordsUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.CompileFormat;
import com.anyview.gdb.utils.debugger.core.dto.ExeInputFormat;
import com.anyview.gdb.utils.debugger.core.dto.lab.InitInfo;
import com.anyview.gdb.utils.debugger.core.dto.RunFormat;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDate;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
import static com.anyview.gdb.constant.DebugConstants.ExeInputConstants.RUN;
import static com.anyview.gdb.constant.DebugConstants.RESULT;
import static com.anyview.gdb.constant.DebugConstants.RunConstants.*;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.createCodeHandler;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;

/**
 * @author 欧家骏
 * @date 2022/3/23
 */
@Service
@Slf4j
public class CodeServiceImpl implements CodeService {

    @Resource
    private CourseArrangeDao courseArrangeDao;

    @Resource
    private ExerciseService exerciseService;

    @Resource
    private ExerciseVersionService exerciseVersionService;

    @Resource
    private QuestionService questionService;

    @Resource
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private TestClient testClient;
    /**
     * todo 取消初始化，容器内元素主键改为 身份组_用户id_题目编号/题目id，改为在每一步xdb操作时，查找题目编号/题目id，若未找到再创建handler
     */
    @Override
    public ResultDto<?> executeInitDebugger(InitInfo initInfo) {
        String codeHandlerId = createCodeHandlerIdOfCurrentUser();

        try {
            getHandlerOfCurUserIfNullWillReCreate(initInfo.getLanguageId(), initInfo.getWorkType());
        } catch (Exception e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.error(errors.toString());
            log.error("参数：{},{},{},{}",initInfo.getLanguageId(), initInfo.getWorkType(), codeHandlerId, CurrentUserInfo.get().getName());
        }

        return ResultDto.buildSuccessResult();
    }

    @Override
    public ResultDto<?> executeCompile(CompileFormat compileFormat) throws TransformerConfigurationException {

        UserInfo currentUser = GdbApplicationHelper.getCurrentUserInfo();

        compileFormat.setQuestionFullName(compileFormat.getQuestionRes().getQuestionFullName());

        Integer eId = compileFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eId);
        if (exercise == null) {
            return ResultDto.buildSimpleErrorMessage("ERROR: can not fetch exercise where eID=" + eId);
        }
        // TODO 暴力反射
        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, COMPILE_RIGHT_COUNT, COMPILE_ERROR_COUNT);
        //检测用户代码中是否含有禁用函数
        Set<String> sensitiveFunc = SensitiveWordsUtil.getSensitiveWords(compileFormat.getStuCode(), MatchType.MAX_MATCH);
        if (sensitiveFunc.size() > 0){
            dtoMap.put(RESULT, "编译失败<br>不支持"+sensitiveFunc+"函数，请对程序进行修改！");
            return ResultDto.buildSuccessData(dtoMap);
        }
        Question question = questionService.getById(exercise.getPid());
        setCompileFormat(compileFormat, question);
        String cmpResult = getHandlerOfCurUserIfNullWillReCreate(question.getLanguage(), 1).compile(compileFormat);
        if (!ExerciseStatusEnum.COMPLETED.getStatus().equals(exercise.getExerciseStatus())){
            exercise.setExerciseStatus(1);
        }
        // 编译中断
        if (cmpResult.contains(COMPILE_INTERRUPT)) {
            dtoMap.put(RESULT, COMPILE_INTERRUPT_BR);
            return ResultDto.buildSuccessData(dtoMap);
        }

        // 非教师执行则进行数据更新
        if (!currentUser.isTeacher()) {
            // todo MQ异步处理更新
            if (!exerciseService.isEndedExam(exercise)) {
                if (cmpResult.contains(COMPILE_SUCCESS)) {
                    exercise.setCmpRightCount(exercise.getCmpRightCount() + 1);
                } else {
                    exercise.setCmpErrorCount(exercise.getCmpErrorCount() + 1);
                }
            }
            String xml = new XMLUtil().stringToXML_String(compileFormat.getStuCode());
            exercise.setContent(xml);
            exercise.setCmpCount(exercise.getCmpRightCount() + exercise.getCmpErrorCount());
            //TODO
            exerciseService.updateExercise(exercise);
            exerciseService.saveResultToRedis(null, exercise, "compile");


            //多版本代码保存

            if (compileFormat.getIsDebug()!=null&&!compileFormat.getIsDebug()) {
                try {

                        Long studentId = currentUser.getId();
                        Long exerciseId = Long.valueOf(compileFormat.getEID());
                        Integer saveMultipleVersionCode = null;

                        try {
                            saveMultipleVersionCode = courseArrangeDao.isSaveMultipleVersionCode(studentId, exerciseId);
                        } catch (Exception e) {
                            saveMultipleVersionCode = 1;
                            cmpResult = cmpResult + "           本次多版本代码存在有班级选择保存与不保存的情况  默认选择保存";
                        }

                        if (saveMultipleVersionCode!=null && saveMultipleVersionCode == 1){
                            Exercise exerciseData = exerciseService.getExercise(Math.toIntExact(exerciseId));
                            ExerciseVersion exerciseVersion = new ExerciseVersion(exerciseData);
                            exerciseVersion.setSid(studentId);
                            exerciseVersion.setAutoSave(1);
                            exerciseVersionService.insertExerciseVersion(exerciseVersion);
                        }

                } catch (Exception e) {
                    log.error(e.toString());
                    return ResultDto.buildSimpleErrorMessage("多版本代码保存失败  " + e.toString());
                }
            }

        }
        dtoMap.put(RESULT, cmpResult);
        return ResultDto.buildSuccessData(dtoMap);
    }

    @Override
    public ResultDto<?> executeRunGroup(RunFormat runFormat) throws TransformerConfigurationException {
        Exercise exercise = exerciseService.getExercise(runFormat.getEID());
        //获取题目的更新日期？
        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        //获取题目的更新日期？
        Date questionUpdateTime = question.getUpdatedDate();
        Map<?, ?> errorOrder = new HashMap<>();
        //申请一个code容器  虽然不知道怎么实现的
        CodeHandler codeHandler = getHandlerOfCurUserIfNullWillReCreate(question.getLanguage(), 1);
        // 做题数据的时间早于题目更新时间，该做题数据进行重置
        // 题目更新 直接将自己本来写的代码归空
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            exerciseService.resetRunExercise(exercise);
            exerciseService.saveRandom(exercise);
        }
        if (exercise.getErrorOrder() != null) {
            // 获取错误测试集合
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
            //把当前题目的随机值种子和随机值给到codeHandler
            //重复方法
            codeHandler.setRandom(exercise.getRandom(),JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class));
            codeHandler.setRandomSeedAndErrorOrder(exercise.getRandom(),JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class));
        }
        runFormat.setContent(question.getContent());
        //核心方法
        Data data = codeHandler.runGroup(runFormat);
        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0 && errorOrder.isEmpty() && "".equals(data.getException());
        if(!data.isNeedInput()) {
            if (passed) {
                // exam pass
                // publish msg of question pass
                if(!ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(exercise.getExerciseStatus())){
                    // publish if not passed
                    ExamReInfo examReInfo = new ExamReInfo(exercise.getVid(),
                            exercise.getCid(), exercise.getEid());
                    ExamRedisMsg<ExamReInfo> examRedisMsg = new ExamRedisMsg<>(examReInfo,
                            EnumConstants.authorityEnum.student.getValue(), exercise.getSid());
                    rabbitTemplate.convertAndSend("direct.exchange", "direct.routing-key", examRedisMsg);
                }
                exercise.setExerciseStatus(2);
            }
            if (!passed && !ExerciseStatusEnum.COMPLETED.getStatus().equals(exercise.getExerciseStatus())) {
                exercise.setExerciseStatus(1);
            }
            // 更新做题数据中的代码
            // 条件为参数中的代码不为空(否则直接使用该数据作为update中的content参数以防止更新空数据)
            if(!StringUtils.isEmpty(runFormat.getStuCode())){
                exercise.setContent(new XMLUtil().stringToXML_String(runFormat.getStuCode()));
            }
            // 保存运行结果
            exerciseService.saveRunResult(data, runFormat.getIsTeacher(),
                    exercise, errorOrder, exerciseService.isEndedExam(exercise),
                    runFormat.getKind());

            if (!runFormat.getIsTeacher() && data.isEnd()) {
                exerciseService.saveResultToRedis(data, exercise, "run");
            }
        }
        dtoMap.put(PASS, passed);
        // 如果是在考试中，则更新考试的分数表
        if (runFormat.getTestId() != null){
            Long userId = GdbApplicationHelper.getCurrentUserInfo().getId();
            if (passed){
                log.info("提交属于考试，尝试更新考试成绩");
                ResultDto<?> resultDto = testClient.updateScore(runFormat.getTestId(), Math.toIntExact(userId), Math.toIntExact(exercise.getCid()), runFormat.getEID(), Math.toIntExact(exercise.getPid()), 1);
                log.info("更新考试成绩结果：{}", resultDto);
            }
        }
        return ResultDto.buildSuccessData(wrapData(false, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeExeInput(ExeInputFormat exeInputFormat) {
        Integer exerciseId = exeInputFormat.getEID();
        Exercise exercise = exerciseService.getExercise(exerciseId);
        String inputStr = exeInputFormat.getInputStr();
        boolean isTeacher = exeInputFormat.getIsTeacher();

        Data data = getHandlerOfCurUserIfNullWillReCreate(exerciseService.getExerciseLanguageType(exerciseId), 1).exeInput(inputStr);
        if (data.isEnd() && !isTeacher) {
            exerciseService.setRandom(data, exercise);
            exerciseService.saveRecord(data, exercise);
        }
        Map<String, Object> dtoMap;
        if (data.getStatus().contains(RUN)||data.getStatus().contains("run")||data.getStatus().contains("RepeatStart")) {
            boolean endedExam = exerciseService.isEndedExam(exercise);
            //这种数据库io都可以转化为消息队列
            exerciseService.saveRunResult(data, isTeacher, exercise, JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class), endedExam,exeInputFormat.getKind());
            if (data.isEnd()) {
                exerciseService.saveResultToRedis(data, exercise, "run");
            }
            dtoMap = MapUtil.obj2Map(exercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
            boolean passed = exercise.getFirstPastCode() != null;
            dtoMap.put(PASS, passed);
            return ResultDto.buildSuccessData(wrapData(false, dtoMap, data));
        }
        if (data.isEnd() && !isTeacher) {
            exerciseService.setRandom(data, exercise);
            exerciseService.saveRecord(data, exercise);
        }
        dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(false, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeInterruptInput() {
        // todo 修改为 getHandlerOfCurUserIfNullWillReCreate(exerciseService.getExerciseLanguageType(exerciseId), 1)
        getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).interruptInput();
        return ResultDto.buildSuccessMessage("终止程序输入成功！");
    }

    /**
     * 设置compileFormat
     * @param compileFormat compileFormat
     * @param question question
     */
    private void setCompileFormat(CompileFormat compileFormat,Question question){
        compileFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        compileFormat.setQuestionLastUpdated(question.getUpdatedDate());
        compileFormat.setContent(question.getContent());
    }

    public Map<String, Object> wrapData(boolean debug, Map<String, Object> dtoMap, Data data) {
        dtoMap.put("end", data.isEnd());
        dtoMap.put("output", data.getOutput());
        dtoMap.put("exception", data.getException());
        dtoMap.put("errorOrder", data.getErrorOrder());
        dtoMap.put("needInput", data.isNeedInput());
        dtoMap.put("order", data.getOrder());

        dtoMap.put("backtrace", data.getBackTrace());
        dtoMap.put("lineNum", data.getLineNum());
        dtoMap.put("variables", data.getVariables());
        dtoMap.put("watchPoint", data.getWatchPoint());

        return dtoMap;
    }

}
