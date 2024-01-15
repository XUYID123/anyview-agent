package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.entity.Question;
import com.anyview.entity.Visualization;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.service.QuestionService;
import com.anyview.gdb.service.VisualService;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.*;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.util.*;

import static com.anyview.gdb.constant.DebugConstants.COMMA;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;

@Service
@Slf4j
public class DebugServiceImpl implements DebugService {

    @Resource
    private ExerciseService exerciseService;

    @Resource
    private VisualService visualService;

    private List<VisualData> visualData;

    @PostConstruct
    public void init(){
        visualData = transformVisualization(visualService.getAll());
    }

    @Resource
    QuestionService questionService;

    @Override
    public ResultDto<?> executeStartDebug(DebugFormat debugFormat) {
        Exercise exercise = exerciseService.getExercise(debugFormat.getEID());
        // 获取作业答案中的观测点
        List<String> watchPointList = exerciseService.getExerciseWatchPoints(exercise);
        // 根据问题更新时间决定是否重置做题数据
        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        debugFormat.setContent(question.getContent());
        Date questionUpdateTime = question.getUpdatedDate();
        //Map<?, ?> errorOrder = new HashMap<>();
        CodeHandler codeHandler = getHandlerOfCurUserIfNullWillReCreate(question.getLanguage(), 1);
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            exerciseService.resetRunExercise(exercise);
            exerciseService.saveRandom(exercise);
        }else if (exercise.getErrorOrder() != null) {
            // 获取错误测试集合
            //errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
            //把当前题目的随机值种子和随机值给到codeHandler
            codeHandler.setRandom(exercise.getRandom(),JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class));
            codeHandler.setRandomSeedAndErrorOrder(exercise.getRandom(),JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class));
        }

        Data data = codeHandler.startDebug(debugFormat, visualData, watchPointList);
        if (!debugFormat.getIsTeacher()&&data.getException().isEmpty()) {
            if (data.isEnd()) {
                exerciseService.setRandom(data, exercise);
                exerciseService.saveRecord(data, exercise);
            }
            exerciseService.saveResultToRedis(data, exercise, "debug");
            exercise.setBreakpoints(JSON.toJSONString(debugFormat.getBp().split(COMMA)));
            exerciseService.savePoints(exercise);
        }
        return ResultDto.buildSuccessData(wrapData(true, new HashMap<>(), data));
    }

    @Override
    public ResultDto<?> executeNextStep(NextStepFormat nextStepFormat) {
        String cmd = nextStepFormat.getCmd();
        boolean isTeacher = nextStepFormat.getIsTeacher();
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler == null) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        Data data =codeHandler.nextStepOj(cmd);
        if(!data.isNeedInput()) {
            if (data.isEnd() && !isTeacher) {
                Exercise exercise = exerciseService.getExercise(nextStepFormat.getEID());
                exerciseService.setRandom(data, exercise);
                exerciseService.saveRecord(data, exercise);
            }
        }
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(true, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeSkipOut(SkipOutFormat skipOutFormat){
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler == null) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        Data data =codeHandler.skipOutOj();
        HashMap<String, Object> dtoMap = new HashMap<>(16);
        return ResultDto.buildSuccessData(wrapData(true,dtoMap,data));
    }

    @Override
    public ResultDto<?> executeRestartDebug(RestartFormat restartFormat){
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler == null) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        Data data = codeHandler.restartDebugOj();
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(true, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeQuitDebug(QuitDebugFormat quitDebugFormat) {
        Integer exerciseId = quitDebugFormat.getEID();
        boolean isTeacher = quitDebugFormat.getIsTeacher();
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler == null) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        // 直接调用
        Data data = codeHandler.quitDebugOj();
        if (!isTeacher) {
            codeHandler.setRandomSeedAndErrorOrder(data);
            Exercise exercise = exerciseService.getExercise(exerciseId);
            exerciseService.setRandom(data, exercise);
            exerciseService.saveRecord(data, exercise);
        }
        return ResultDto.buildSuccessResult();
    }

    @Override
    public ResultDto<?> executeChangeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat) {
        boolean isTeacher = breakPointOrWatchpointFormat.getIsTeacher();
        if (!isTeacher) {
            saveBp(breakPointOrWatchpointFormat);
        }
        return ResultDto.buildSuccessData(getHandlerOfCurUserIfNullWillReCreate(exerciseService.getExerciseLanguageType(breakPointOrWatchpointFormat.getEID()), 1).changeBreakPoint(breakPointOrWatchpointFormat).getContent());
    }

    @Override
    // todo 增加eid参数 使用 getHandlerOfCurUserIfNullWillReCreate
    public ResultDto<?> executeGetFollowVariate(String name) {
        return ResultDto.buildSuccessData(getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).getFollowVariate(name).getContent());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResultDto<?> executeSetWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat) {
        boolean isTeacher = breakPointOrWatchpointFormat.getIsTeacher();

        if (!isTeacher) {
            Integer exerciseId = breakPointOrWatchpointFormat.getEID();
            Exercise exercise = exerciseService.getExercise(exerciseId);

            String preWatchPoints = exercise.getWatchpoints().trim();
            String preWatchPointsNew = preWatchPoints.replaceAll(" ", "");

            String addedWatchPoints = breakPointOrWatchpointFormat.getAddPoints().trim();
            String addedWatchPointsNew = addedWatchPoints.replaceAll(" ", "");

            String deletedWatchPoints = breakPointOrWatchpointFormat.getDelPoints().trim();
            String deletedWatchPointsNew = deletedWatchPoints.replaceAll(" ","");

            // 这是一个方法 在下面 获取新的所有观测点
            Map<String, String> stringStringMap =
                    changeWatchPoint(preWatchPoints, addedWatchPoints, deletedWatchPoints);

            exercise.setWatchpoints(JSON.toJSONString(stringStringMap));
            exerciseService.savePoints(exercise);

        }
        //获取语言
        int exerciseLanguageType = exerciseService.getExerciseLanguageType(breakPointOrWatchpointFormat.getEID());
        CodeHandler handlerOfCurUserIfNullWillReCreate =
                getHandlerOfCurUserIfNullWillReCreate(
                        exerciseLanguageType, 1);

        //设置的是观看的情况了
        SocketMsg<Map<String, Object>> mapSocketMsg =
                handlerOfCurUserIfNullWillReCreate.
                        setWatchPoint(breakPointOrWatchpointFormat);

        Map<String, Object> content = mapSocketMsg.getContent();

        return ResultDto.buildSuccessData(content);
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
        Map<String, String> watchpointsNew = new HashMap<>();
        String addedWatchPointsNew   =  addedWatchPoints.replaceAll(" ","");
        String deletedWatchPointsNew =  deletedWatchPoints.replaceAll(" ","");

        if (preWatchPoints != null) {
            watchpoints = JSON.toJavaObject(JSON.parseObject(preWatchPoints), Map.class);
            watchpointsNew = JSON.toJavaObject(JSON.parseObject(preWatchPoints.replaceAll(" ","")), Map.class);
        }

        if (watchpointsNew.containsValue(addedWatchPointsNew)) {
            addedWatchPoints = "";
        }

        if (!"".equals(deletedWatchPointsNew) && !watchpointsNew.containsValue(deletedWatchPointsNew)) {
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

    /**
     * 打包运行数据
     * @param debug debug标志位
     * @param dtoMap 数据Map
     * @param data 运行数据
     * @return 数据Map
     */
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

    /**
     * 保存断点
     * @param changeBpOrWpFormat 断点信息
     */
    public void saveBp(BreakPointOrWatchpointFormat changeBpOrWpFormat) {
        Integer exerciseId = changeBpOrWpFormat.getEID();
        Exercise exercise = exerciseService.getExercise(exerciseId);
        // 目前是断点的删除和添加都是一个请求  每一个请求都是只有一个添加或者删除 可以直接拿的感觉
        String[] addedBreakPoints = changeBpOrWpFormat.getAddPoints().trim().split(COMMA);
        String[] deletedBreakPoints = changeBpOrWpFormat.getDelPoints().trim().split(COMMA);
        List<String> breakpoints = new ArrayList<>();
        String bpStr = exercise.getBreakpoints();
        if (bpStr != null) {
            breakpoints = JSON.toJavaObject(JSON.parseArray(bpStr), List.class);
        }
        //循环ArrayList时，普通for循环比foreach循环花费的时间要少一点；
        // 循环LinkList时，普通for循环比foreach循环花费的时间要多很多
        //为什么不用普通for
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
