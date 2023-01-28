package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CodeContent;
import com.anyview.entity.LabExercise;
import com.anyview.entity.LabQuestion;
import com.anyview.gdb.enums.ExerciseStatusEnum;
import com.anyview.gdb.enums.MatchType;
import com.anyview.gdb.enums.constants.LabProblemTypeConstants;
import com.anyview.gdb.service.LabCodeService;
import com.anyview.gdb.service.LabExerciseService;
import com.anyview.gdb.service.LabQuestIonService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.SensitiveWordsUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.ExeInputInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.COMMA;
import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
import static com.anyview.gdb.constant.DebugConstants.DataConstants.*;
import static com.anyview.gdb.constant.DebugConstants.RESULT;
import static com.anyview.gdb.constant.DebugConstants.RunConstants.*;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.createCodeHandlerIdOfCurrentUser;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getHandlerByIdNotNull;
import static com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data.createAdditionError;

/**
 * @author 欧家骏
 */
@Service
@Slf4j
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
        Map<String, Object> dtoMap = MapUtil.obj2Map(labExercise, COMPILE_RIGHT_COUNT, COMPILE_ERROR_COUNT);
        //检测用户代码中是否含有禁用函数
        for (CodingFileInfo codingFileInfo : compileInfo.getCodeInfos()) {
            Set<String> sensitiveFunc = SensitiveWordsUtil.getSensitiveWords(codingFileInfo.getCodeContent(), MatchType.MAX_MATCH);
            if (sensitiveFunc.size() > 0){
                dtoMap.put(RESULT, "编译失败<br>不支持"+sensitiveFunc+"函数，请对"+codingFileInfo.getPath()+"中的程序进行修改！");
                return ResultDto.buildSuccessData(dtoMap);
            }
        }

        // 设置额外的编译信息
        LabQuestion question = labQuestIonService.getById(labExercise.getQuestionId());
        setCompileInfo(compileInfo, question);
        // 编译
        String cmpResult = getHandlerOfCurUserIfNullWillReCreate(question.getLanguage(), 0).compileLab(compileInfo);

        // 保存代码
        if(labExerciseService.saveCode(labExercise.getId(), compileInfo.getCodeInfos()).isErrorResult()){
            log.error("运行时代码保存失败!: " + "\n"
                    + "lebExerciseId: " + labExercise.getId() + "\n"
                    + "codeInfos:" + compileInfo.getCodeInfos()
            );
            // 代码保存不成功，service内已经回滚
            dtoMap.put(ADDITIONAL_INFO, createAdditionError("代码保存失败！"));
        }
        labExerciseService.saveCode(eId, compileInfo.getCodeInfos());
        // TODO 解决暴力反射
        // 编译中断
        if (cmpResult.contains(COMPILE_INTERRUPT)) {
            dtoMap.put(RESULT, COMPILE_INTERRUPT_BR);
            return ResultDto.buildSuccessData(dtoMap);
        }
        // 正常返回
        dtoMap.put(RESULT, cmpResult);
        return ResultDto.buildSuccessData(dtoMap);
    }

    @Override
    public ResultDto<?> executeRun(RunInfo runInfo) throws TransformerConfigurationException {
        LabExercise labExercise = labExerciseService.getExercise(runInfo.getLabExerciseId());
        Date exerciseUpdateTime = labExercise.getUpdateTime();
        LabQuestion labQuestion = labQuestIonService.getById(labExercise.getQuestionId());
        Date questionUpdateTime = labQuestion.getUpdatedDate();
        CodeHandler codeHandler = getHandlerOfCurUserIfNullWillReCreate(labQuestion.getLanguage(), 0);
        // 做题数据的时间早于题目更新时间，该做题数据进行重置
        if (exerciseUpdateTime == null || exerciseUpdateTime.before(questionUpdateTime)) {
            labExercise.setUpdateTime(Calendar.getInstance().getTime());
        }
        runInfo.setContent(labQuestion.getQuestionContent());
        // gdb运行
        Data data = codeHandler.runLab(runInfo);
        Map<String, Object> dtoMap = MapUtil.obj2Map(labExercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0;
//        需要代码检测
        if (passed&& runInfo.getProblemType().equals(LabProblemTypeConstants.PROGRAMMING_QUESTION)){
            labExerciseService.detectCode(labExercise);
        }
        if(!data.isNeedInput()) {
            // exam 与 代码检测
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
            // 保存代码信息
            if(labExerciseService.saveCode(labExercise.getId(), runInfo.getCodeInfos()).isErrorResult()){
                log.error("运行时代码保存失败!: " + "\n"
                        + "lebExerciseId: " + labExercise.getId() + "\n"
                        + "codeInfos:" + runInfo.getCodeInfos()
                );
                // 代码保存不成功，service内已经回滚
                dtoMap.put(ADDITIONAL_INFO, createAdditionError("代码保存失败！"));
            }
            // todo 保存运行结果 不保存代码信息
            labExerciseService.saveRunResult(data, labExercise);
        }
        dtoMap.put(PASS, passed);
        return ResultDto.buildSuccessData(wrapData(dtoMap, data));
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
            codeContent.setBreakPoint(JSON.toJSONString(codingFileInfo.getBreakPoints().split(COMMA)));
            codeContentList.add(codeContent);
        }
        return codeContentList;
    }

    @Override
    public ResultDto<?> executeExeInput(ExeInputInfo exeInputInfo) {
        Long labExerciseId = exeInputInfo.getLabExerciseId();
        String inputStr = exeInputInfo.getInputStr();
        boolean isTeacher = exeInputInfo.getIsTeacher();
        Data data = getHandlerOfCurUserIfNullWillReCreate(labExerciseService.getQuestionLanguageByExerciseId(labExerciseId), 0).exeInput(inputStr);
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(dtoMap, data));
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

    /**
     * 打包运行数据
     * @param dtoMap 数据Map
     * @param data 运行数据
     * @return 数据Map
     */
    public Map<String, Object> wrapData(Map<String, Object> dtoMap, Data data) {
        dtoMap.put(END, data.isEnd());
        dtoMap.put(OUTPUT, data.getOutput());
        dtoMap.put(EXCEPTION, data.getException());
        dtoMap.put(NEED_INPUT, data.isNeedInput());
        dtoMap.put(ORDER, data.getOrder());

        dtoMap.put(BACKTRACE, data.getBackTrace());
        dtoMap.put(LINE_NUM, data.getLineNum());
        dtoMap.put(VARIABLES, data.getVariables());
        dtoMap.put(WATCH_POINT, data.getWatchPoint());

        return dtoMap;
    }
}
