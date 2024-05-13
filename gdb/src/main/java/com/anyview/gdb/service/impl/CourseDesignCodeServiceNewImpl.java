package com.anyview.gdb.service.impl;

import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseDesignCodeContent;
import com.anyview.entity.CourseDesignExercise;
import com.anyview.entity.CourseDesignQuestion;
import com.anyview.gdb.enums.MatchType;
import com.anyview.gdb.service.CourseDesignCodeServiceNew;
import com.anyview.gdb.service.CourseDesignExerciseService;
import com.anyview.gdb.service.CourseDesignExerciseServiceNew;
import com.anyview.gdb.service.CourseDesignQuestionService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.SensitiveWordsUtil;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignCompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignRunInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.enums.LanguageEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.CompileConstants.*;
import static com.anyview.gdb.constant.DebugConstants.CompileConstants.COMPILE_INTERRUPT_BR;
import static com.anyview.gdb.constant.DebugConstants.DataConstants.ADDITIONAL_INFO;
import static com.anyview.gdb.constant.DebugConstants.RESULT;
import static com.anyview.gdb.constant.DebugConstants.RunConstants.*;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;
import static com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data.createAdditionError;

/**
 * @author: lintao
 * @date: 2024/5/11 21:39
 * @description:
 */
@Service
@Slf4j
public class CourseDesignCodeServiceNewImpl implements CourseDesignCodeServiceNew {

    @Resource
    private CourseDesignExerciseServiceNew courseDesignExerciseService;

    @Resource
    private CourseDesignQuestionService courseDesignQuestIonService;




    @Override
    public ResultDto<?> executeCompile(CourseDesignCompileInfo compileInfo) throws TransformerConfigurationException {
        UserInfo currentUser = GdbApplicationHelper.getCurrentUserInfo();

        CourseDesignExercise courseDesignExercise = new CourseDesignExercise();
        ArrayList<CourseDesignCodeContent> list = new ArrayList<>();
        for (CodingFileInfo codeInfo : compileInfo.getCodeInfos()) {
            CourseDesignCodeContent content = new CourseDesignCodeContent();
            content.setEContent(codeInfo.getCodeContent());
        }
        courseDesignExercise.setCodeContentList(list);
        Map<String, Object> dtoMap = MapUtil.obj2Map(courseDesignExercise, COMPILE_RIGHT_COUNT, COMPILE_ERROR_COUNT);
        //检测用户代码中是否含有禁用函数
        for (CodingFileInfo codingFileInfo : compileInfo.getCodeInfos()) {
            Set<String> sensitiveFunc = SensitiveWordsUtil.getSensitiveWords(codingFileInfo.getCodeContent(), MatchType.MAX_MATCH);
            if (sensitiveFunc.size() > 0) {
                dtoMap.put(RESULT, "编译失败<br>不支持" + sensitiveFunc + "函数，请对" + codingFileInfo.getPath() + "中的程序进行修改！");
                return ResultDto.buildSuccessData(dtoMap);
            }
        }

        // 编译
        String cmpResult = getHandlerOfCurUserIfNullWillReCreate(LanguageEnum.Java, 0).compileCourseDesignNew(compileInfo);

        // 保存代码
        if (currentUser.isStudent()){
            if (courseDesignExerciseService.saveCode(compileInfo)) {
                log.error("运行时代码保存失败!: " + "\n"
                        + "lebExerciseId: " + courseDesignExercise.getId() + "\n"
                        + "codeInfos:" + compileInfo.getCodeInfos()
                );
                // 代码保存不成功，service内已经回滚
                dtoMap.put(ADDITIONAL_INFO, createAdditionError("代码保存失败！"));
            }
        }

       // courseDesignExerciseService.saveCode(eId, compileInfo.getCodeInfos(), GdbApplicationHelper.getCurrentUserInfo().isTeacher());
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
    public ResultDto<?> executeRun(CourseDesignCompileInfo runInfo) throws TransformerConfigurationException {

        ResultDto<?> resultDto = executeCompile(runInfo);
//        if (!resultDto.toString().contains("编译成功<br>")) {
//            return resultDto;
//        }

        CourseDesignExercise courseDesignExercise = courseDesignExerciseService.getExercise(runInfo.getLabExerciseId());
        Date exerciseUpdateTime = courseDesignExercise.getUpdateTime();
        CourseDesignQuestion courseDesignQuestion = courseDesignQuestIonService.getById(courseDesignExercise.getQuestionId());
        Date questionUpdateTime = courseDesignQuestion.getUpdatedDate();
        CodeHandler codeHandler = getHandlerOfCurUserIfNullWillReCreate(courseDesignQuestion.getLanguage(), 0);
        // 做题数据的时间早于题目更新时间，该做题数据进行重置
        if (exerciseUpdateTime == null || exerciseUpdateTime.before(questionUpdateTime)) {
            courseDesignExercise.setUpdateTime(Calendar.getInstance().getTime());
        }
        runInfo.setContent(courseDesignQuestion.getQuestionContent());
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
            if (Objects.nonNull(runInfo.getCodeInfos()) && !runInfo.getCodeInfos().isEmpty()) {
                courseDesignExercise.setCodeContentList(formatCodeInfo(runInfo.getCodeInfos()));
                // todo update
            }
            // 保存代码信息
            if (courseDesignExerciseService.saveCode(courseDesignExercise.getId(), runInfo.getCodeInfos(), GdbApplicationHelper.getCurrentUserInfo().isTeacher()).isErrorResult()) {
                log.error("运行时代码保存失败!: " + "\n"
                        + "lebExerciseId: " + courseDesignExercise.getId() + "\n"
                        + "codeInfos:" + runInfo.getCodeInfos()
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



}
