package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.LabExerciseDao;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Exercise;
import com.anyview.entity.LabExercise;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.gdb.service.LabCodeService;
import com.anyview.gdb.service.LabExerciseService;
import com.anyview.gdb.service.LabQuestIonService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.CompileFormat;
import com.anyview.gdb.utils.debugger.core.dto.ExeInputFormat;
import com.anyview.gdb.utils.debugger.core.dto.RunFormat;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.w3c.dom.html.HTMLLabelElement;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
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
    public ResultDto<?> executeCompile(CompileInfo compileInfo) throws TransformerConfigurationException {
        UserInfo currentUser = GdbApplicationHelper.getCurrentUserInfo();
        Integer eId = compileInfo.getLabExerciseId();
        Exercise exercise = labExerciseService.getExercise(eId);
        if (exercise == null) {
            return ResultDto.buildSimpleErrorMessage("ERROR: can not fetch exercise where eID=" + eId);
        }
        LabQuestion question = labQuestIonService.getById(exercise.getPid());
        setCompileInfo(compileInfo, question);
        String cmpResult = getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).compileLab(compileInfo);
        // TODO 暴力反射
        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, COMPILE_RIGHT_COUNT, COMPILE_ERROR_COUNT);
        exercise.setExerciseStatus(1);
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
        Exercise exercise = labExerciseService.getExercise(runInfo.getLabExerciseId());
        Date randomUpdateTime = exercise.getRandomUpdateTime();
        LabQuestion labQuestion = labQuestIonService.getById(exercise.getPid());
        Date questionUpdateTime = labQuestion.getUpdatedDate();
        CodeHandler codeHandler=getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser());
        // 做题数据的时间早于题目更新时间，该做题数据进行重置
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            exercise.setRandomUpdateTime(Calendar.getInstance().getTime());
        }
        runInfo.setContent(labQuestion.getContent());
        Data data = codeHandler.runLab(runInfo);
        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0;
//        if(!data.isNeedInput()) {
//            if (passed) {
//                // exam pass
////                // publish msg of question pass
////                if(!ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(exercise.getExerciseStatus())){
////                    // publish if not passed
////                    ExamReInfo examReInfo = new ExamReInfo(exercise.getVid(),
////                            exercise.getCid(), exercise.getEid());
////                    ExamRedisMsg<ExamReInfo> examRedisMsg = new ExamRedisMsg<>(examReInfo,
////                            EnumConstants.authorityEnum.student.getValue(), exercise.getSid());
////                    rabbitTemplate.convertAndSend("direct.exchange", "direct.routing-key", examRedisMsg);
////                }
////                exercise.setExerciseStatus(2);
////            }
////            if (!passed && exercise.getExerciseStatus() != 2) {
////                exercise.setExerciseStatus(1);
////            }
////            // 更新做题数据中的代码
////            // 条件为参数中的代码不为空(否则直接使用该数据作为update中的content参数以防止更新空数据)
////            if(!StringUtils.isEmpty(runInfo.getStuCode())){
////                exercise.setContent(new XMLUtil().stringToXML_String(runInfo.getStuCode()));
////            }
////            // 保存运行结果
////            labExerciseService.saveRunResult(data, runInfo.getIsTeacher(), exercise, errorOrder, labExerciseService.isEndedExam(exercise));
//        }
        // return
        dtoMap.put(PASS, passed);
        return ResultDto.buildSuccessData(wrapLabData(false, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeExeInput(ExeInputFormat exeInputFormat) {
        return null;
    }

    @Override
    public ResultDto<?> executeInterruptInput() {
        return null;
    }


    /**
     * 设置compileFormat
     * @param compileInfo 编译信息
     * @param labQuestion 实验题信息
     */
    private void setCompileInfo(CompileInfo compileInfo,LabQuestion labQuestion){
        compileInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        compileInfo.setQuestionLastUpdated(labQuestion.getUpdatedDate());
        compileInfo.setContent(labQuestion.getContent());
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
