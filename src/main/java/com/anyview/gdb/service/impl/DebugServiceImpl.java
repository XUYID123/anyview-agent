package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.*;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.entity.Visualization;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.service.QuestionService;
import com.anyview.gdb.service.VisualService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.XMLUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.COMMA;
import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
import static com.anyview.gdb.constant.DebugConstants.ExeInputConstants.RUN;
import static com.anyview.gdb.constant.DebugConstants.RESULT;
import static com.anyview.gdb.constant.DebugConstants.RunConstants.*;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;

@Service
@Slf4j
public class DebugServiceImpl implements DebugService {


    @Resource
    private ExerciseService exerciseService;

    @Resource
    private VisualService visualService;

    private List<VisualData> visualData;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @PostConstruct
    public void init(){
        visualData = transformVisualization(visualService.getAll());
    }



    @Resource
    QuestionService questionService;

    @Override
    public ResultDto<?> executeInitDebugger(Integer languageId) {
        String codeHandlerId = createCodeHandlerIdOfCurrentUser();
        cleanCodeHandler(codeHandlerId);
        createAndPutCodeHandler(languageId, codeHandlerId);
        return ResultDto.buildSuccessResult();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultDto<?> executeCompile(CompileFormat compileFormat) throws TransformerConfigurationException {
        UserInfo currentUser = GdbApplicationHelper.getCurrentUserInfo();
        Integer eId = compileFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eId);
        if (exercise == null) {
            return ResultDto.buildSimpleErrorMessage("ERROR: can not fetch exercise where eID=" + eId);
        }
        Question question = questionService.getById(exercise.getPid());
        setCompileFormat(compileFormat, question);
        String cmpResult = getHandlerById(createCodeHandlerIdOfCurrentUser()).compile(compileFormat);
        // todo 暴力反射
        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, COMPILE_RIGHT_COUNT, COMPILE_ERROR_COUNT);
        // todo 此行todo为合并后注意事项
        exercise.setExerciseStatus(1);
        // 编译中断
        if (cmpResult.contains(COMPILE_INTERRUPT)) {
            dtoMap.put(RESULT, COMPILE_INTERRUPT_BR);
            return ResultDto.buildSuccessData(dtoMap);
        }
        // 非教师执行则进行数据更新
        if (!currentUser.isTeacher()) {
            if (!isEndedExam(exercise)) {
                if (cmpResult.contains(COMPILE_SUCCESS)) {
                    exercise.setCmpRightCount(exercise.getCmpRightCount() + 1);
                } else {
                    exercise.setCmpErrorCount(exercise.getCmpErrorCount() + 1);
                }
            }
            String xml = new XMLUtil().stringToXML_String(compileFormat.getStuCode());
            exercise.setContent(xml);
            exercise.setCmpCount(exercise.getCmpRightCount() + exercise.getCmpErrorCount());
            exerciseService.updateExercise(exercise);
            log.info("----------------------------------------------------");
        }
        dtoMap.put(RESULT, cmpResult);
        return ResultDto.buildSuccessData(dtoMap);
    }

    @Override
    @Transactional
    public ResultDto<?> executeRunGroup(RunFormat runFormat) {
        Exercise exercise = exerciseService.getExercise(runFormat.getEID());
        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        Date questionUpdateTime = question.getUpdatedDate();
        runFormat.setContent(question.getContent());
        Map<?, ?> errorOrder = new HashMap<>();
        CodeHandler codeHandler=getHandlerById(createCodeHandlerIdOfCurrentUser());
        // 未运行过 重置做题的响应数据
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            resetRunExercise(exercise);
            exerciseService.saveRandom(exercise);
        } else if (exercise.getErrorOrder() != null) {
            // 获取错误测试集合
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
            //把当前题目的随机值种子和随机值给到codeHandler
            codeHandler.setRandom(exercise.getRandom(),JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class));
        }
        Data data = codeHandler.runGroup(runFormat);
        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0 && errorOrder.isEmpty();
        if(!data.isNeedInput()) {
            if (passed) {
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
            if (!passed && exercise.getExerciseStatus() != 2) {
                exercise.setExerciseStatus(1);
            }
            XMLUtil xmlUtil = new XMLUtil();
            String xml = null;
            try {
                xml = xmlUtil.stringToXML_String(runFormat.getStuCode());
            } catch (TransformerConfigurationException e) {
                e.printStackTrace();
            }
            exercise.setContent(xml);
            saveRunResult(data, runFormat.getIsTeacher(), exercise, errorOrder, isEndedExam(exercise));
        }
        dtoMap.put(PASS, passed);
        return ResultDto.buildSuccessData(wrapData(false, dtoMap, data));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultDto<?> executeStartDebug(DebugFormat debugFormat) {
        Exercise exercise = exerciseService.getExercise(debugFormat.getEID());
        // 获取作业答案中的观测点
        List<String> watchPointList = exerciseService.getExerciseWatchPoints(exercise);
        // 根据问题更新时间决定是否重置做题数据
        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        debugFormat.setContent(question.getContent());
        Date questionUpdateTime = question.getUpdatedDate();
        Map<?, ?> errorOrder = new HashMap<>();
        CodeHandler codeHandler=getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            resetRunExercise(exercise);
            exerciseService.saveRandom(exercise);
        }else if (exercise.getErrorOrder() != null) {
            // 获取错误测试集合
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
            //把当前题目的随机值种子和随机值给到codeHandler
            codeHandler.setRandom(exercise.getRandom(),JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class));
        }

        Data data = codeHandler.startDebug(debugFormat, visualData, watchPointList);
        if (!debugFormat.getIsTeacher()&&data.getException().isEmpty()) {
            if (data.isEnd()) {
                setRandom(data, exercise);
                saveRecord(data, exercise);
            }
            exercise.setBreakpoints(JSON.toJSONString(debugFormat.getBp().split(COMMA)));
            exerciseService.savePoints(exercise);
        }
        return ResultDto.buildSuccessData(wrapData(true, new HashMap<>(), data));
    }

    @Override
    public ResultDto<?> executeNextStep(NextStepFormat nextStepFormat) {
        String cmd = nextStepFormat.getCmd();
        boolean isTeacher = nextStepFormat.getIsTeacher();
        Data data = getHandlerById(createCodeHandlerIdOfCurrentUser()).nextStep(cmd);
        if(!data.isNeedInput()) {
            if (data.isEnd() && !isTeacher) {
                Exercise exercise = exerciseService.getExercise(nextStepFormat.getEID());
                setRandom(data, exercise);
                saveRecord(data, exercise);
            }
        }
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(true, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeQuitDebug(QuitDebugFormat quitDebugFormat) {
        Integer exerciseId = quitDebugFormat.getEID();
        boolean isTeacher = quitDebugFormat.getIsTeacher();
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler == null) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        // 直接调用
        Data data = codeHandler.quitDebug();
        if (!isTeacher) {
            codeHandler.setRandomSeedAndErrorOrder(data);
            Exercise exercise = exerciseService.getExercise(exerciseId);
            setRandom(data, exercise);
            saveRecord(data, exercise);
        }
        return ResultDto.buildSuccessResult();
    }

    @Override
    public ResultDto<?> executeChangeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat) {
        boolean isTeacher = breakPointOrWatchpointFormat.getIsTeacher();
        if (!isTeacher) {
            saveBp(breakPointOrWatchpointFormat);
        }
        return ResultDto.buildSuccessData(getHandlerById(createCodeHandlerIdOfCurrentUser()).changeBreakPoint(breakPointOrWatchpointFormat).getContent());
    }

    @Override
    public ResultDto<?> executeGetFollowVariate(String name) {
        return ResultDto.buildSuccessData(getHandlerById(createCodeHandlerIdOfCurrentUser()).getFollowVariate(name).getContent());
    }

    @Override
    @Transactional
    public ResultDto<?> executeSetWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat) {
        boolean isTeacher = breakPointOrWatchpointFormat.getIsTeacher();
        if (!isTeacher) {
            Integer exerciseId = breakPointOrWatchpointFormat.getEID();
            Exercise exercise = exerciseService.getExercise(exerciseId);
            String watchPoints = exercise.getWatchpoints();
            String addedWatchPoints = breakPointOrWatchpointFormat.getAddPoints().trim();
            String deletedWatchPoints = breakPointOrWatchpointFormat.getDelPoints().trim();

            exercise.setWatchpoints(JSON.toJSONString(changeWatchPoint(watchPoints,addedWatchPoints,deletedWatchPoints)));
            exerciseService.savePoints(exercise);
        }
        return ResultDto.buildSuccessData(getHandlerById(createCodeHandlerIdOfCurrentUser()).setWatchPoint(breakPointOrWatchpointFormat).getContent());
    }


    @Override
    public ResultDto<?> executeExeInput(ExeInputFormat exeInputFormat) {
        Integer exerciseId = exeInputFormat.getEID();
        Exercise exercise = exerciseService.getExercise(exerciseId);
        String inputStr = exeInputFormat.getInputStr();
        boolean isTeacher = exeInputFormat.getIsTeacher();

        Data data = getHandlerById(createCodeHandlerIdOfCurrentUser()).exeInput(inputStr);
        if (data.isEnd() && !isTeacher) {
            setRandom(data, exercise);
            saveRecord(data, exercise);
        }
        Map<String, Object> dtoMap;
        if (data.getStatus().contains(RUN)||data.getStatus().contains("run")||data.getStatus().contains("RepeatStart")) {
            boolean endedExam = isEndedExam(exercise);
            saveRunResult(data, isTeacher, exercise, JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class), endedExam);
            dtoMap = MapUtil.obj2Map(exercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
            boolean passed = exercise.getFirstPastCode() != null;
            dtoMap.put(PASS, passed);
            return ResultDto.buildSuccessData(wrapData(false, dtoMap, data));
        }
        if (data.isEnd() && !isTeacher) {
            setRandom(data, exercise);
            saveRecord(data, exercise);
        }
        dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(false, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeInterruptInput() {
        getHandlerById(createCodeHandlerIdOfCurrentUser()).interruptInput();
        return ResultDto.buildSuccessMessage("终止程序输入成功！");
    }

    /**
     * 改变观察点
     * @param preWatchPoints 之前的观察点集合
     * @param addedWatchPoints 被增加的观察点集合
     * @param deletedWatchPoints 被删除的观察点集合
     * @return 改变后的观察点集合
     */
    private Map<String, String> changeWatchPoint(String preWatchPoints, String addedWatchPoints, String deletedWatchPoints){
        Map<String, String> watchpoints = new HashMap<>();
        if (preWatchPoints != null) {
            watchpoints = JSON.toJavaObject(JSON.parseObject(preWatchPoints), Map.class);
        }
        if (watchpoints.containsValue(addedWatchPoints)) {
            addedWatchPoints = "";
        }
        if (!"".equals(deletedWatchPoints) && !watchpoints.containsValue(deletedWatchPoints)) {
            deletedWatchPoints = "";
        }
        if (!"".equals(addedWatchPoints) && !"".equals(deletedWatchPoints)) {
            for (int i = 1; i < watchpoints.size() + 1; i++) {
                if (watchpoints.get(String.valueOf(i)).equals(deletedWatchPoints)) {
                    watchpoints.replace(String.valueOf(i), addedWatchPoints);
                    break;
                }
            }
        } else if (!"".equals(deletedWatchPoints)) {
            int count = 0;
            for (int i = 1; i < watchpoints.size() + 1; i++) {
                if (watchpoints.get(String.valueOf(i)).equals(deletedWatchPoints)) {
                    for (int j = i; j < watchpoints.size(); j++) {
                        watchpoints.replace(String.valueOf(j), watchpoints.get(String.valueOf(j + 1)));
                    }
                    count++;
                }
            }
            for (int i = 0; i < count; i++) {
                watchpoints.remove(String.valueOf(watchpoints.size()));
            }
        } else if (!"".equals(addedWatchPoints)) {
            watchpoints.put(String.valueOf(watchpoints.size() + 1), addedWatchPoints);
        }
        return watchpoints;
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

    /**
     * 运行重置做题相应数据
     * @param exercise 做题数据
     */
    private void resetRunExercise(Exercise exercise){
        exercise.setRandom(0);
        exercise.setErrorOrder(CURLY_BRACKET);
        exercise.setRandomUpdateTime(Calendar.getInstance().getTime());
    }


    /**
     * 将basic的Visualization转换为debugger的VisualData类型
     * @param visualizations 从VisualService里读到的Visualization列表
     * @return debugger对应的VisualData列表
     */
    private List<VisualData> transformVisualization(List<Visualization> visualizations) {
        List<VisualData> visualData = new ArrayList<>();
        for(Visualization v: visualizations) {
            VisualData data = new VisualData();
            data.setData(v.getData());
            data.setPointer(v.getPointer());
            data.setSizeName(v.getSizeName());
            data.setType(v.getType());
            data.setTypeName(v.getTypeName());
            visualData.add(data);
        }
        return visualData;
    }

    //    public void getRandom(Exercise exercise) {
//        long randomSeed = exercise.getRandom();
//        Map<String, String> errorOrder = new HashMap<>();
//        if (exercise.getErrorOrder() != null)
//            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
//        DebugController.SID_CODESERVICE_WITH_CACHE.
//                get(DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString()))
//                .getCodeService().setRandom(randomSeed,errorOrder);
//    }

    public void setRandom(Data data, Exercise exercise) {

        Map<String,String> errorOrderMap=data.getErrorOrder();
        if(!(!data.getException().isEmpty() || data.getError_num() != 0 || errorOrderMap.size() <= 0 || "quitDebug".equals(data.getStatus()))){
            List<String> keySet=new ArrayList<>(errorOrderMap.keySet());
            for(String o:keySet){
                if(errorOrderMap.get(o).charAt(0)!='1'&&errorOrderMap.get(o).charAt(1)!='1'){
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

        exerciseService.saveRandom(exercise);

    }

    public void saveRecord(Data data, Exercise exercise) {
        exercise.setRightDataCount(exercise.getRightDataCount() + data.getRight_num());
        exercise.setErrorDataCount(exercise.getErrorDataCount() + data.getError_num());
        if (!data.getException().isEmpty()) {
            exercise.setExceptionCount(exercise.getExceptionCount() + 1);
        }
        exerciseService.updateExercise(exercise);
    }

    public Date getDate() {
        Calendar calendar = Calendar.getInstance();
//        calendar.add(Calendar.HOUR, 8);
        return calendar.getTime();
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

    public Boolean isEndedExam(Exercise exercise) {
        return exercise.getKind() != null && exercise.getKind() == 1 && exercise.getExerciseStatus() == 2;
    }

    @Transactional
    public void saveRunResult(Data data, boolean isTeacher, Exercise exercise, Map errorOrder, boolean endedExam) {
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
                }
                exercise.setLastPastCode(studentAnswer);
                exerciseService.savePastCode(exercise);

                if (!endedExam) {
                    exercise.setExerciseStatus(2);
                    exercise.setRunRightCount(exercise.getRunRightCount() + 1);
                }

            } else if (data.getError_num() > 0 && !endedExam) {
                exercise.setRunErrCount(exercise.getRunErrCount() + 1);
                if(exercise.getExerciseStatus() != 2){
                    exercise.setExerciseStatus(1);
                }
            }

            if (!endedExam) {
                exercise.setRightDataCount(exercise.getRightDataCount() + data.getRight_num());
                exercise.setErrorDataCount(exercise.getErrorDataCount() + data.getError_num());
            }

            exercise.setLastPastTime(getDate());
            exerciseService.updateExercise(exercise);
        }

    }

    public void saveBp(BreakPointOrWatchpointFormat changeBpOrWpFormat) {
        Integer exerciseId = changeBpOrWpFormat.getEID();
        Exercise exercise = exerciseService.getExercise(exerciseId);
        String[] addedBreakPoints = changeBpOrWpFormat.getAddPoints().trim().split(COMMA);
        String[] deletedBreakPoints = changeBpOrWpFormat.getDelPoints().trim().split(COMMA);
        List<String> breakpoints = new ArrayList<>();
        String bpStr = exercise.getBreakpoints();
        if (bpStr != null) {
            breakpoints = JSON.toJavaObject(JSON.parseArray(bpStr), List.class);
        }
        for (String bp : addedBreakPoints) {
            bp = bp.trim();
            if (!"".equals(bp) && !breakpoints.contains(bp)) {
                breakpoints.add(bp);
            }
        }
        breakpoints.removeAll(Arrays.asList(deletedBreakPoints));

        exercise.setBreakpoints(JSON.toJSONString(breakpoints));
        exerciseService.savePoints(exercise);
    }
}
