package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dao.CodeContentDao;
import com.anyview.dao.CourseDesignCodeContentDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.gdb.service.*;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.VisualData;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import com.anyview.gdb.utils.debugger.core.dto.codeData.PointChangeInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.WatchPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.DebugInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.RunInfoCourseDesign;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.*;
import com.anyview.gdb.vo.BreakPointVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.gdb.constant.DebugConstants.COMMA;
import static com.anyview.gdb.constant.DebugConstants.DataConstants.*;
import static com.anyview.gdb.factory.XdbCodeHandlerFactory.getHandlerOfCurUserIfNullWillReCreate;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;
import static com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data.createAdditionError;

/**
 * @author 王子晴
 * @create 2023-10-23-13:11
 */
@Service
@Slf4j
public class CourseDesignDebugServiceImpl implements CourseDesignDebugService {

    @Resource
    private CourseDesignExerciseService courseDesignExerciseService;

    @Resource
    private CourseDesignCodeService courseDesignCodeService;

    @Resource
    private CourseDesignQuestionService courseDesignQuestionService;

    @Resource
    private VisualService visualService;

    @Resource
    private CourseDesignCodeContentDao courseDesignCodeContentDao;

    @Resource
    private CodeContentDao codeContentDao;

    private List<VisualData> visualData;

    @PostConstruct
    public void init() {
        visualData = transformVisualization(visualService.getAll());
    }

    @Override
    public void updateVisualData() {
        visualData = transformVisualization(visualService.getAll());
    }

    @Override
    public ResultDto<?> executeStartDebug(DebugInfoCourseDesign debugInfoCourseDesign) {
//        ResultDto<?> resultDto = labCodeService.executeCompile(debugInfo);
//        if (!resultDto.toString().contains("编译成功<br>")) {
//            return resultDto;
//        }

        CourseDesignExercise courseDesignExercise = courseDesignExerciseService.getExercise(debugInfoCourseDesign.getCourseDesignExerciseId());
        // 获取作业答案中的观测点
        List<String> watchPointList = formatWatchPointList(courseDesignExercise.getWatchPoints());
        // 根据问题更新时间决定是否重置做题数据
        Date updateTime = courseDesignExercise.getUpdateTime();
        CourseDesignQuestion courseDesignQuestion = courseDesignQuestionService.getById(courseDesignExercise.getQuestionId());
        debugInfoCourseDesign.setContent(courseDesignQuestion.getQuestionContent());
        Date questionUpdateTime = courseDesignQuestion.getUpdatedDate();

        if (updateTime == null || updateTime.before(questionUpdateTime)) {
            courseDesignExercise.setUpdateTime(Calendar.getInstance().getTime());
        }

        //把DebugInfoCourseDesign转换为DebugInfo(因为这里是用lab的来运行的，所以要转换一下类)
        DebugInfo debugInfo = debugInfoCourseDesignToDebugInfo(debugInfoCourseDesign);

        Data data = getHandlerOfCurUserIfNullWillReCreate(courseDesignQuestion.getLanguage(), 0).startDebugLab(debugInfo, visualData, watchPointList);
        // 结果集
        Map<String, Object> dtoMap = new HashMap<>();
        // data.Exception ?
        if (!debugInfoCourseDesign.getIsTeacher()) {
            setCourseDesignExerciseBreakPoint(courseDesignExercise, debugInfoCourseDesign.getBreakPointInfo());
            // 保存代码信息
            if (courseDesignExerciseService.saveCode(courseDesignExercise.getId(), debugInfoCourseDesign.getBreakPointInfo(), GdbApplicationHelper.getCurrentUserInfo().isTeacher()).isErrorResult()) {
                log.error("运行时代码保存失败!: " + "\n"
                        + "lebExerciseId: " + courseDesignExercise.getId() + "\n"
                        + "codeInfos:" + debugInfoCourseDesign.getBreakPointInfo()
                );
                // 代码保存不成功，service内已经回滚
                dtoMap.put(ADDITIONAL_INFO, createAdditionError("代码保存失败！"));
            }
            courseDesignExerciseService.updateDetailCourseDesignExercise(courseDesignExercise);
        }
        return ResultDto.buildSuccessData(wrapData(dtoMap, data));
    }

    @Override
    public ResultDto<?> executeNextStep(NextStepInfo nextStepInfo) {
        String cmd = nextStepInfo.getCmd();
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (Objects.isNull(codeHandler)) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        Data data = codeHandler.nextStepLab(cmd);
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(dtoMap, data));
    }

    @Override
    public ResultDto<?> executeSkipOut(SkipOutInfo skipOutInfo) {
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (Objects.isNull(codeHandler)) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        Data data = codeHandler.skipOutLab();
        Map<String, Object> dtoMap = new HashMap<>(16);
        return ResultDto.buildSuccessData(wrapData(dtoMap, data));
    }

    @Override
    public ResultDto<?> executeRestartDebug(RestartInfo restartInfo) {
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (Objects.isNull(codeHandler)) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        Data data = codeHandler.restartDebugLab();
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(dtoMap, data));
    }

    @Override
    public ResultDto<?> executeQuitDebug(QuitDebugInfo quitDebugInfo) {
        CodeHandler codeHandler = getHandlerById(createCodeHandlerIdOfCurrentUser());
        if (codeHandler == null) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.SUCCESS.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        // 直接调用
        codeHandler.quitDebugLab();
        return ResultDto.buildSuccessResult();
    }

    @Override
    public ResultDto<?> executeChangeBreakPoint(BreakPointInfo breakPointInfo) {
        boolean isTeacher = breakPointInfo.getIsTeacher();
        if (!isTeacher) {
            saveBreakPoints(breakPointInfo);
        }
        return ResultDto.buildSuccessData(getHandlerOfCurUserIfNullWillReCreate(courseDesignExerciseService.getQuestionLanguageByExerciseId(breakPointInfo.getLabExerciseId()), 0).changeBreakPointLab(breakPointInfo).getContent());
    }

    @Override
    public ResultDto<?> getBreakpoints(Long courseDesignExerciseId) {

        List<CourseDesignCodeContent> codeContentList = courseDesignCodeContentDao.queryAllCourseDesignExerciseByCourseDesignExerciseId(courseDesignExerciseId);
        List<BreakPointVo> breakPointVos = codeContentList
                .stream()
                .map(codeContent ->
                        new BreakPointVo(
                                codeContent.getBreakpoint(),
                                codeContent.getPath()
                        )
                )
                .collect(Collectors.toList());
        return ResultDto.buildSuccessData(breakPointVos);
    }

    @Override
    // todo 增加 courseDesignExerciseID参数
    public ResultDto<?> executeGetFollowVariate(String name) {
        return ResultDto.buildSuccessData(getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).getFollowVariate(name).getContent());
    }

    @Override
    public ResultDto<?> executeSetWatchPoint(WatchPointInfo watchPointInfo) {
        boolean isTeacher = watchPointInfo.isTeacher();
        if (!isTeacher) {
            Long courseDesignExerciseId = watchPointInfo.getLabExerciseId();
            CourseDesignExercise courseDesignExercise = courseDesignExerciseService.getExercise(courseDesignExerciseId);
            String watchPoints = courseDesignExercise.getWatchPoints();
            String addedWatchPoints = watchPointInfo.getAddPoints().trim();
            String deletedWatchPoints = watchPointInfo.getDelPoints().trim();

            courseDesignExercise.setWatchPoints(JSON.toJSONString(changeWatchPoint(watchPoints, addedWatchPoints, deletedWatchPoints)));
            courseDesignExerciseService.saveWatchPoint(courseDesignExercise);
        }
        return ResultDto.buildSuccessData(getHandlerOfCurUserIfNullWillReCreate(courseDesignExerciseService.getQuestionLanguageByExerciseId(watchPointInfo.getLabExerciseId()), 0).setWatchPointLab(watchPointInfo).getContent());
    }

    private void saveBreakPoints(BreakPointInfo breakPointInfo) {
        List<CodeContent> codeContentList = codeContentDao.queryAllCodeContentByLabExerciseId(breakPointInfo.getLabExerciseId());
        // 修改代码的逻辑
        for (PointChangeInfo info : breakPointInfo.getPointInfo()) {
            for (CodeContent content : codeContentList) {
                if (content.getPath().equals(info.getPath())) {
                    content.setLabExerciseId(breakPointInfo.getLabExerciseId());
                    String[] addedBreakPoints = info.getAddPoints().trim().split(COMMA);
                    String[] deletedBreakPoints = info.getDelPoints().trim().split(COMMA);
                    List<String> breakpoints = new ArrayList<>();
                    String bpStr = content.getBreakPoint();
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
                    content.setBreakPoint(JSON.toJSONString(breakpoints));
                    codeContentDao.update(content);
                    break;
                }
            }
        }
    }

    /**
     * 将basic的Visualization转换为debugger的VisualData类型
     *
     * @param visualizations 从VisualService里读到的Visualization列表
     * @return debugger对应的VisualData列表
     */
    private List<VisualData> transformVisualization(List<Visualization> visualizations) {
        List<VisualData> visualData = new ArrayList<>();
        for (Visualization v : visualizations) {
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
        dtoMap.put(PATH, data.getPath());
        dtoMap.put(BACKTRACE, data.getBackTrace());
        dtoMap.put(LINE_NUM, data.getLineNum());
        dtoMap.put(VARIABLES, data.getVariables());
        dtoMap.put(WATCH_POINT, data.getWatchPoint());

        return dtoMap;
    }

    /**
     * 改变观察点
     *
     * @param preWatchPoints     之前的观察点集合
     * @param addedWatchPoints   被增加的观察点集合
     * @param deletedWatchPoints 被删除的观察点集合
     * @return 改变后的观察点集合
     */
    private Map<String, String> changeWatchPoint(String preWatchPoints, String addedWatchPoints, String deletedWatchPoints) {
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
     * 观察点转换格式
     *
     * @param watchPoints 观察点
     * @return list String 格式
     */
    private List<String> formatWatchPointList(String watchPoints) {
        List<String> watchPointList = new ArrayList<>();
        if (watchPoints != null && !GdbApplicationHelper.getCurrentUserInfo().isTeacher()) {
            Map<String, String> watchpoints = JSON.toJavaObject(JSON.parseObject(watchPoints), Map.class);
            for (int i = 1; i < watchpoints.size() + 1; i++) {
                watchPointList.add(watchpoints.get(String.valueOf(i)));
            }
        }
        return watchPointList;
    }

    /**
     * 设置断点
     *
     * @param courseDesignExercise courseDesignExercise
     * @param updateBreakPointInfo 更新后的断点信息
     */
    private void setCourseDesignExerciseBreakPoint(CourseDesignExercise courseDesignExercise, List<CodingFileInfoNew> updateBreakPointInfo) {
        List<CourseDesignCodeContent> codeContentList = courseDesignExercise.getCodeContentList();
        for (CourseDesignCodeContent codeContent : codeContentList) {
            for (CodingFileInfoNew codingFileInfo : updateBreakPointInfo) {
                if (codeContent.getPath().equals(codingFileInfo.getPath())) {
                    codeContent.setBreakpoint(JSON.toJSONString(codingFileInfo.getBreakPoints().split(COMMA)));
                }
            }
        }
    }

    /**
     * 把DebugInfoCourseDesign转换为DebugInfo
     *
     * @param debugInfoCourseDesign 调试运行消息格式
     * @return 实验题调试消息格式
     */
    public DebugInfo debugInfoCourseDesignToDebugInfo(DebugInfoCourseDesign debugInfoCourseDesign) {
        DebugInfo debugInfo = new DebugInfo();

        List<CodingFileInfo> codingFileInfoList = new ArrayList<>();
        for (CodingFileInfoNew codeInfoNew : debugInfoCourseDesign.getBreakPointInfo()) {
            CodingFileInfo codingFileInfo = new CodingFileInfo();
            BeanUtils.copyProperties(codeInfoNew, codingFileInfo);
            codingFileInfoList.add(codingFileInfo);
        }

        BeanUtils.copyProperties(debugInfoCourseDesign, debugInfo);
        debugInfo.setBreakPointInfo(codingFileInfoList);

        return debugInfo;
    }

}
