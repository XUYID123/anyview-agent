package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CodeContent;
import com.anyview.entity.Exercise;
import com.anyview.entity.LabExercise;
import com.anyview.entity.LabQuestion;
import com.anyview.gdb.service.LabCodeService;
import com.anyview.gdb.service.LabExerciseService;
import com.anyview.gdb.service.LabQuestIonService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.ExeInputFormat;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.ExeInputInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
import static com.anyview.gdb.constant.DebugConstants.ExeInputConstants.RUN;
import static com.anyview.gdb.constant.DebugConstants.RESULT;
import static com.anyview.gdb.constant.DebugConstants.RunConstants.*;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.createCodeHandlerIdOfCurrentUser;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getHandlerByIdNotNull;

/**
 * @author 欧家骏
 */
@Service
public class LabCodeServiceImpl implements LabCodeService {

    @Resource
    LabExerciseService labExerciseService;

    @Resource
    LabQuestIonService labQuestIonService;

    @Override
    public ResultDto<?> executeInitDebugger(Integer languageId) {
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultDto<?> executeCompile(CompileInfo compileInfo){
        UserInfo currentUser = GdbApplicationHelper.getCurrentUserInfo();
        Long eId = compileInfo.getLabExerciseId();
        LabExercise labExercise = labExerciseService.getExercise(eId);
        if (labExercise == null) {
            return ResultDto.buildSimpleErrorMessage("ERROR: can not fetch exercise where eID=" + eId);
        }
        LabQuestion question = labQuestIonService.getById(labExercise.getQuestionId());
        setCompileInfo(compileInfo, question);
        String cmpResult = getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).compileLab(compileInfo);
        // TODO 暴力反射
        Map<String, Object> dtoMap = MapUtil.obj2Map(labExercise, COMPILE_RIGHT_COUNT, COMPILE_ERROR_COUNT);
        labExercise.setExerciseStatus(1);
        // 编译中断
        if (cmpResult.contains(COMPILE_INTERRUPT)) {
            dtoMap.put(RESULT, COMPILE_INTERRUPT_BR);
            return ResultDto.buildSuccessData(dtoMap);
        }
        dtoMap.put(RESULT, cmpResult);
        return ResultDto.buildSuccessData(dtoMap);
    }

    @Override
    public ResultDto<?> executeRun(RunInfo runInfo) throws TransformerConfigurationException {
        LabExercise labExercise = labExerciseService.getExercise(runInfo.getLabExerciseId());
        Date exerciseUpdateTime = labExercise.getUpdateTime();
        LabQuestion labQuestion = labQuestIonService.getById(labExercise.getQuestionId());
        Date questionUpdateTime = labQuestion.getUpdatedDate();
        CodeHandler codeHandler=getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser());
        // 做题数据的时间早于题目更新时间，该做题数据进行重置
        if (exerciseUpdateTime == null || exerciseUpdateTime.before(questionUpdateTime)) {
            labExercise.setUpdateTime(Calendar.getInstance().getTime());
        }
        runInfo.setContent(labQuestion.getQuestionContent());
        // gdb运行
        Data data = codeHandler.runLab(runInfo);
        Map<String, Object> dtoMap = MapUtil.obj2Map(labExercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0;
        if(!data.isNeedInput()) {
//                // publish msg of question pass
//                if(!ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(exercise.getExerciseStatus())){
//                    // publish if not passed
//                    ExamReInfo examReInfo = new ExamReInfo(exercise.getVid(),
//                            exercise.getCid(), exercise.getEid());
//                    ExamRedisMsg<ExamReInfo> examRedisMsg = new ExamRedisMsg<>(examReInfo,
//                            EnumConstants.authorityEnum.student.getValue(), exercise.getSid());
//                    rabbitTemplate.convertAndSend("direct.exchange", "direct.routing-key", examRedisMsg);
//                }
            // 更新做题数据中的代码
            // 条件为参数中的代码不为空(否则直接使用该数据作为update中的content参数以防止更新空数据)
            if(Objects.nonNull(runInfo.getCodeInfos()) && !runInfo.getCodeInfos().isEmpty()){
                labExercise.setCodeContentList(formatCodeInfo(runInfo.getCodeInfos()));
                // todo update
            }
            // 保存运行结果
            labExerciseService.saveRunResult(data, labExercise);
        }
        dtoMap.put(PASS, passed);
        return ResultDto.buildSuccessData(wrapLabData(false, dtoMap, data));
    }

    /**
     * 将代码转换为xml格式 并转换为CodeContent类
     * @param codingFileInfos 代码信息
     */
    private List<CodeContent> formatCodeInfo(List<CodingFileInfo> codingFileInfos) throws TransformerConfigurationException {
        List<CodeContent> codeContentList = new ArrayList<>();
        for (CodingFileInfo codingFileInfo : codingFileInfos) {
            CodeContent codeContent = new CodeContent();
            codeContent.setPath(codingFileInfo.getPath());
            codeContent.setEContent(new XMLUtil().stringToXML_String(codingFileInfo.getCodeContent()));
            codeContent.setBreakPoint(codingFileInfo.getBreakPoints());
            codeContentList.add(codeContent);
        }
        return codeContentList;
    }

    @Override
    public ResultDto<?> executeExeInput(ExeInputInfo exeInputInfo) {
        Long labExerciseId = exeInputInfo.getLabExerciseId();
//        Exercise exercise = exerciseService.getExercise(exerciseId);
        String inputStr = exeInputInfo.getInputStr();
        boolean isTeacher = exeInputInfo.getIsTeacher();

        Data data = getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).exeInput(inputStr);
//        if (data.isEnd() && !isTeacher) {
//            exerciseService.setRandom(data, exercise);
//            exerciseService.saveRecord(data, exercise);
//        }
        Map<String, Object> dtoMap;
//        if (data.getStatus().contains(RUN)||data.getStatus().contains("run")||data.getStatus().contains("RepeatStart")) {
//            boolean endedExam = exerciseService.isEndedExam(exercise);
//            exerciseService.saveRunResult(data, isTeacher, exercise, JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class), endedExam);
//            dtoMap = MapUtil.obj2Map(exercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
//            boolean passed = exercise.getFirstPastCode() != null;
//            dtoMap.put(PASS, passed);
//            return ResultDto.buildSuccessData(wrapData(false, dtoMap, data));
//        }
//        if (data.isEnd() && !isTeacher) {
//            exerciseService.setRandom(data, exercise);
//            exerciseService.saveRecord(data, exercise);
//        }
        dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapLabData(false, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeInterruptInput() {
        getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).interruptInput();
        return ResultDto.buildSuccessMessage("终止程序输入成功！");
    }


    /**
     * 设置compileFormat
     * @param compileInfo 编译信息
     * @param labQuestion 实验题信息
     */
    private void setCompileInfo(CompileInfo compileInfo,LabQuestion labQuestion){
        compileInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        compileInfo.setQuestionLastUpdated(labQuestion.getUpdatedDate());
        compileInfo.setContent(labQuestion.getQuestionContent());
    }

    public Map<String, Object> wrapLabData(boolean debug, Map<String, Object> dtoMap, Data data) {
        dtoMap.put("end", data.isEnd());
        dtoMap.put("output", data.getOutput());
        dtoMap.put("exception", data.getException());
//        dtoMap.put("errorOrder", data.getErrorOrder());
        dtoMap.put("needInput", data.isNeedInput());
        dtoMap.put("order", data.getOrder());

        dtoMap.put("backtrace", data.getBackTrace());
        dtoMap.put("lineNum", data.getLineNum());
        dtoMap.put("variables", data.getVariables());
        dtoMap.put("watchPoint", data.getWatchPoint());

        return dtoMap;
    }
}
