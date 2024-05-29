package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.gdb.enums.MatchType;
import com.anyview.gdb.service.*;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.SensitiveWordsUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CompileInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.RunInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.ExeInputInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.COMMA;
import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
import static com.anyview.gdb.constant.DebugConstants.CompileConstants.COMPILE_INTERRUPT_BR;
import static com.anyview.gdb.constant.DebugConstants.DataConstants.*;
import static com.anyview.gdb.constant.DebugConstants.DataConstants.WATCH_POINT;
import static com.anyview.gdb.constant.DebugConstants.RESULT;
import static com.anyview.gdb.constant.DebugConstants.RunConstants.*;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.createCodeHandlerIdOfCurrentUser;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getHandlerByIdNotNull;
import static com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data.createAdditionError;

/**
 * @author 王子晴
 * @create 2023-10-23-13:10
 */
@Service
@Slf4j
public class CourseDesignCodeServiceImpl implements CourseDesignCodeService {

    @Resource
    private CourseDesignExerciseService courseDesignExerciseService;

    @Resource
    private CourseDesignQuestionService courseDesignQuestIonService;

    @Override
    public ResultDto<?> executeInitDebugger(Integer languageId) {
        return null;
    }

    @Override
    public ResultDto<?> executeCompile(CompileInfoCourseDesign compileInfoCourseDesign) {
        UserInfo currentUser = GdbApplicationHelper.getCurrentUserInfo();
        Long eId = compileInfoCourseDesign.getCourseDesignExerciseId();
        CourseDesignExercise courseDesignExercise = courseDesignExerciseService.getExercise(eId);
        if (courseDesignExercise == null) {
            return ResultDto.buildSimpleErrorMessage("ERROR: can not fetch exercise where eID=" + eId);
        }
        Map<String, Object> dtoMap = MapUtil.obj2Map(courseDesignExercise, COMPILE_RIGHT_COUNT, COMPILE_ERROR_COUNT);
        //检测用户代码中是否含有禁用函数，&& 判断文件内容是否为空
        for (CodingFileInfoNew codingFileInfo : compileInfoCourseDesign.getCodeInfos()) {
            if(codingFileInfo.getCodeContent()==null||codingFileInfo.getCodeContent().equals("")){
                return ResultDto.buildImportantErrorMessage("ERROR: 文件"+codingFileInfo.getPath()+"的内容不能为空");
            }
            Set<String> sensitiveFunc = SensitiveWordsUtil.getSensitiveWords(codingFileInfo.getCodeContent(), MatchType.MAX_MATCH);
            if (sensitiveFunc.size() > 0) {
                dtoMap.put(RESULT, "编译失败<br>不支持" + sensitiveFunc + "函数，请对" + codingFileInfo.getPath() + "中的程序进行修改！");
                return ResultDto.buildSuccessData(dtoMap);
            }
        }

        // 设置额外的编译信息
        CourseDesignQuestion question = courseDesignQuestIonService.getById(courseDesignExercise.getQuestionId());
        setCompileInfo(compileInfoCourseDesign, question);

        //把CompileInfoCourseDesign转换成CompileInfo(因为这里是用lab的来编译的，所以要转换一下类)
        CompileInfo compileInfo = compileInfoCourseDesignToCompileInfo(compileInfoCourseDesign);

        // 编译
        String cmpResult = getHandlerOfCurUserIfNullWillReCreate(question.getLanguage(), 0).compileLab(compileInfo);

        // 保存代码
        if (courseDesignExerciseService.saveCode(courseDesignExercise.getId(), compileInfoCourseDesign.getCodeInfos(), GdbApplicationHelper.getCurrentUserInfo().isTeacher()).isErrorResult()) {
            log.error("运行时代码保存失败!: " + "\n"
                    + "lebExerciseId: " + courseDesignExercise.getId() + "\n"
                    + "codeInfos:" + compileInfoCourseDesign.getCodeInfos()
            );
            // 代码保存不成功，service内已经回滚
            dtoMap.put(ADDITIONAL_INFO, createAdditionError("代码保存失败！"));
        }
        courseDesignExerciseService.saveCode(eId, compileInfoCourseDesign.getCodeInfos(), GdbApplicationHelper.getCurrentUserInfo().isTeacher());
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
    public ResultDto<?> executeRun(RunInfoCourseDesign runInfoCourseDesign) throws TransformerConfigurationException {
//        ResultDto<?> resultDto = executeCompile(runInfo);
//        if (!resultDto.toString().contains("编译成功<br>")) {
//            return resultDto;
//        }

        CourseDesignExercise courseDesignExercise = courseDesignExerciseService.getExercise(runInfoCourseDesign.getCourseDesignExerciseId());
        Date exerciseUpdateTime = courseDesignExercise.getUpdateTime();
        CourseDesignQuestion courseDesignQuestion = courseDesignQuestIonService.getById(courseDesignExercise.getQuestionId());
        Date questionUpdateTime = courseDesignQuestion.getUpdatedDate();
        CodeHandler codeHandler = getHandlerOfCurUserIfNullWillReCreate(courseDesignQuestion.getLanguage(), 0);
        // 做题数据的时间早于题目更新时间，该做题数据进行重置
        if (exerciseUpdateTime == null || exerciseUpdateTime.before(questionUpdateTime)) {
            courseDesignExercise.setUpdateTime(Calendar.getInstance().getTime());
        }
        runInfoCourseDesign.setContent(courseDesignQuestion.getQuestionContent());

        //把RunInfoCourseDesign转换为RunInfo(因为这里是用lab的来运行的，所以要转换一下类)
        RunInfo runInfo = runInfoCourseDesignToRunInfo(runInfoCourseDesign);

        // gdb运行
        Data data = codeHandler.runLab(runInfo);
        Map<String, Object> dtoMap = MapUtil.obj2Map(courseDesignExercise, RUN_ERROR_COUNT, RUN_RIGHT_COUNT);
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0;
//        需要代码检测
        if (!data.isNeedInput()) {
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
            if (Objects.nonNull(runInfoCourseDesign.getCodeInfos()) && !runInfoCourseDesign.getCodeInfos().isEmpty()) {
                courseDesignExercise.setCodeContentList(formatCodeInfo(runInfoCourseDesign.getCodeInfos()));
                // todo update
            }
            // 保存代码信息
            if (courseDesignExerciseService.saveCode(courseDesignExercise.getId(), runInfoCourseDesign.getCodeInfos(), GdbApplicationHelper.getCurrentUserInfo().isTeacher()).isErrorResult()) {
                log.error("运行时代码保存失败!: " + "\n"
                        + "lebExerciseId: " + courseDesignExercise.getId() + "\n"
                        + "codeInfos:" + runInfoCourseDesign.getCodeInfos()
                );
                // 代码保存不成功，service内已经回滚
                dtoMap.put(ADDITIONAL_INFO, createAdditionError("代码保存失败！"));
            }
            // todo 保存运行结果 不保存代码信息
            courseDesignExerciseService.saveRunResult(data, courseDesignExercise);
        }
        dtoMap.put(PASS, passed);
        return ResultDto.buildSuccessData(wrapData(dtoMap, data));
    }

    /**
     * 将代码转换为xml格式 并转换为CodeContent类
     *
     * @param codingFileInfos 代码信息
     */
    private List<CourseDesignCodeContent> formatCodeInfo(List<CodingFileInfoNew> codingFileInfos) throws TransformerConfigurationException {
        List<CourseDesignCodeContent> codeContentList = new ArrayList<>();
        for (CodingFileInfoNew codingFileInfo : codingFileInfos) {
            CourseDesignCodeContent codeContent = new CourseDesignCodeContent();
            codeContent.setPath(codingFileInfo.getPath());
            codeContent.setEContent(new XMLUtil().stringToXML_String(codingFileInfo.getCodeContent()));
            codeContent.setBreakpoint(JSON.toJSONString(codingFileInfo.getBreakPoints().split(COMMA)));
            codeContentList.add(codeContent);
        }
        return codeContentList;
    }

    @Override
    public ResultDto<?> executeExeInput(ExeInputInfo exeInputInfo) {
        Long courseDesignExerciseId = exeInputInfo.getLabExerciseId();
        String inputStr = exeInputInfo.getInputStr();
        boolean isTeacher = exeInputInfo.getIsTeacher();
        Data data = getHandlerOfCurUserIfNullWillReCreate(courseDesignExerciseService.getQuestionLanguageByExerciseId(courseDesignExerciseId), 0).exeInput(inputStr);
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
     *
     * @param compileInfo          编译信息
     * @param courseDesignQuestion 课设题信息
     */
    private void setCompileInfo(CompileInfoCourseDesign compileInfo, CourseDesignQuestion courseDesignQuestion) {
        compileInfo.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        compileInfo.setQuestionLastUpdated(courseDesignQuestion.getUpdatedDate());
        compileInfo.setContent(courseDesignQuestion.getQuestionContent());
    }

    /**
     * 打包运行数据
     *
     * @param dtoMap 数据Map
     * @param data   运行数据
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

    /**
     * 把CompileInfoCourseDesign转换成CompileInfo(因为这里是用lab的来编译的，所以要转换一下类)
     * @param compileInfoCourseDesign 课设编译信息
     * @return 实验题编译信息
     */
    public CompileInfo compileInfoCourseDesignToCompileInfo(CompileInfoCourseDesign compileInfoCourseDesign){
        CompileInfo compileInfo = new CompileInfo();

        List<CodingFileInfo> codingFileInfoList = new ArrayList<>();
        for (CodingFileInfoNew codeInfoNew : compileInfoCourseDesign.getCodeInfos()) {
            CodingFileInfo codingFileInfo = new CodingFileInfo();
            BeanUtils.copyProperties(codeInfoNew,codingFileInfo);
            codingFileInfoList.add(codingFileInfo);
        }

        BeanUtils.copyProperties(compileInfoCourseDesign,compileInfo);
        compileInfo.setCodeInfos(codingFileInfoList);

        return compileInfo;
    }

    /**
     * 把RunInfoCourseDesign转换为RunInfo
     * @param runInfoCourseDesign  课设运行消息格式
     * @return 实验题运行消息格式
     */
    public RunInfo runInfoCourseDesignToRunInfo(RunInfoCourseDesign runInfoCourseDesign){
        RunInfo runInfo = new RunInfo();

        List<CodingFileInfo> codingFileInfoList = new ArrayList<>();
        for (CodingFileInfoNew codingFileInfoNew : runInfoCourseDesign.getCodeInfos()) {
            CodingFileInfo codingFileInfo = new CodingFileInfo();
            BeanUtils.copyProperties(codingFileInfoNew,codingFileInfo);
            codingFileInfoList.add(codingFileInfo);
        }

        BeanUtils.copyProperties(runInfoCourseDesign,runInfo);
        runInfo.setCodeInfos(codingFileInfoList);

        return runInfo;
    }
}
