package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dao.CodeContentDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.gdb.service.LabDebugService;
import com.anyview.gdb.service.LabExerciseService;
import com.anyview.gdb.service.LabQuestIonService;
import com.anyview.gdb.service.VisualService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.VisualData;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.PointChangeInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.WatchPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.BreakPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.DebugInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.NextStepInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.QuitDebugInfo;
import com.anyview.gdb.vo.BreakPointVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.gdb.constant.DebugConstants.COMMA;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.createCodeHandlerIdOfCurrentUser;
import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.getHandlerByIdNotNull;

/**
 * @author ojj
 */
@Service
public class LabDebugServiceImpl implements LabDebugService {

    @Resource
    private LabExerciseService labExerciseService;

    @Resource
    private VisualService visualService;

    @Resource
    private CodeContentDao codeContentDao;

    private List<VisualData> visualData;

    @PostConstruct
    public void init(){
        visualData = transformVisualization(visualService.getAll());
    }

    @Resource
    LabQuestIonService labQuestionService;

    @Override
    @Transactional
    public ResultDto<?> executeStartDebug(DebugInfo debugInfo) {
        LabExercise labExercise = labExerciseService.getExercise(debugInfo.getLabExerciseId());
        // 获取作业答案中的观测点
        List<String> watchPointList = formatWatchPointList(labExercise.getWatchPoints());
        // 根据问题更新时间决定是否重置做题数据
        Date updateTime = labExercise.getUpdateTime();
        LabQuestion labQuestion = labQuestionService.getById(labExercise.getQuestionId());
        debugInfo.setContent(labQuestion.getQuestionContent());
        Date questionUpdateTime = labQuestion.getUpdatedDate();

        if (updateTime == null || updateTime.before(questionUpdateTime)) {
            labExercise.setUpdateTime(Calendar.getInstance().getTime());
        }
        Data data = getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).startDebugLab(debugInfo, visualData, watchPointList);
        // data.Exception ?
//        if (!debugInfo.getIsTeacher()) {
//            setLabExerciseBreakPoint(labExercise, debugInfo.getBreakPointInfo());
//            labExerciseService.updateDetailLabExercise(labExercise);
//        }
        return ResultDto.buildSuccessData(wrapData(true, new HashMap<>(), data));
    }

    /**
     * 观察点转换格式
     * @param watchPoints 观察点
     * @return list String 格式
     */
    private List<String> formatWatchPointList(String watchPoints){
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
     * @param labExercise labExercise
     * @param updateBreakPointInfo 更新后的断点信息
     */
    private void setLabExerciseBreakPoint(LabExercise labExercise, List<CodingFileInfo> updateBreakPointInfo){
        List<CodeContent> codeContentList = labExercise.getCodeContentList();
        for (CodeContent codeContent : codeContentList) {
            for (CodingFileInfo codingFileInfo : updateBreakPointInfo) {
                if(codeContent.getPath().equals(codingFileInfo.getPath())){
                    codeContent.setBreakPoint(JSON.toJSONString(codingFileInfo.getBreakPoints().split(COMMA)));
                    updateBreakPointInfo.remove(codingFileInfo);
                }
            }
        }
    }

    @Override
    public ResultDto<?> executeNextStep(NextStepInfo nextStepInfo) {
        String cmd = nextStepInfo.getCmd();
        boolean isTeacher = nextStepInfo.getIsTeacher();
        Data data = getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).nextStepLab(cmd);
        if(!data.isNeedInput()) {
            if (data.isEnd() && !isTeacher) {
                //todo save
//                LabExercise labExercise = labExerciseService.getExercise(nextStepInfo.getLabExerciseId());
//                exerciseService.saveRecord(data, exercise);
            }
        }
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(wrapData(true, dtoMap, data));
    }

    @Override
    public ResultDto<?> executeQuitDebug(QuitDebugInfo quitDebugInfo) {
        Integer labExerciseId = quitDebugInfo.getLabExerciseId();
        boolean isTeacher = quitDebugInfo.getIsTeacher();
        CodeHandler codeHandler = getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser());
        if (codeHandler == null) {
            return ResultDto.buildErrorMessage(ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }
        // 直接调用
        Data data = codeHandler.quitDebugLab();
        if (!isTeacher) {
            // todo save
//            codeHandler.setRandomSeedAndErrorOrder(data);
//            Exercise exercise = exerciseService.getExercise(exerciseId);
//            exerciseService.setRandom(data, exercise);
//            exerciseService.saveRecord(data, exercise);
        }
        return ResultDto.buildSuccessResult();
    }

    @Override
    public ResultDto<?> executeChangeBreakPoint(BreakPointInfo breakPointInfo) {
        boolean isTeacher = breakPointInfo.getIsTeacher();
        if (!isTeacher) {
            saveBreakPoints(breakPointInfo);
        }
        return ResultDto.buildSuccessData(getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).changeBreakPointLab(breakPointInfo).getContent());
    }

    @Override
    public ResultDto<?> getBreakpoints(Long labExerciseId) {
        List<CodeContent> codeContentList = codeContentDao.queryAllCodeContentByLabExerciseId(labExerciseId);
        List<BreakPointVo> breakPointVos = codeContentList.stream()
                .map(codeContent -> {
                    return new BreakPointVo(
                            codeContent.getPath(),
                            codeContent.getBreakPoint().split(COMMA)
                    );
                })
                .collect(Collectors.toList());
        return ResultDto.buildSuccessData(breakPointVos);
    }

    @Override
    public ResultDto<?> executeGetFollowVariate(String name) {
        return ResultDto.buildSuccessData(getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).getFollowVariate(name).getContent());
    }

    @Override
    public ResultDto<?> executeSetWatchPoint(WatchPointInfo watchPointInfo) {
        boolean isTeacher = watchPointInfo.isTeacher();
        if (!isTeacher) {
            Long labExerciseId = watchPointInfo.getLabExerciseId();
            LabExercise labExercise = labExerciseService.getExercise(labExerciseId);
            String watchPoints = labExercise.getWatchPoints();
            String addedWatchPoints = watchPointInfo.getAddPoints().trim();
            String deletedWatchPoints = watchPointInfo.getDelPoints().trim();

            labExercise.setWatchPoints(JSON.toJSONString(changeWatchPoint(watchPoints,addedWatchPoints,deletedWatchPoints)));
            labExerciseService.saveWatchPoint(labExercise);
        }
        return ResultDto.buildSuccessData(getHandlerByIdNotNull(createCodeHandlerIdOfCurrentUser()).setWatchPointLab(watchPointInfo).getContent());
    }

    private void saveBreakPoints(BreakPointInfo breakPointInfo){
        List<CodeContent> codeContentList = codeContentDao.queryAllCodeContentByLabExerciseId(breakPointInfo.getLabExerciseId());
            // 修改代码的逻辑
            for (PointChangeInfo info : breakPointInfo.getPointInfo()) {
                for(CodeContent content : codeContentList){
                    content.setLabExerciseId(breakPointInfo.getLabExerciseId());
                    if(content.getPath().equals(info.getPath())){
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
                        break;
                    }
                    codeContentDao.update(content);
                }
            }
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
}
