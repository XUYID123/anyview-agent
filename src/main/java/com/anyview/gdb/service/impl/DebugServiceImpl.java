package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.entity.Exercise;
import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.ChangeBpOrWpFormat;
import com.anyview.gdb.dto.CodeServiceWithCache;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Slf4j
public class DebugServiceImpl implements DebugService {


    @Autowired
    private ExerciseService exerciseService;

    public void getRandom(Exercise exercise) {
        long randomSeed = exercise.getRandom();
        Map<String, String> errorOrder = new HashMap<>();
        if (exercise.getErrorOrder() != null)
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        log.info("seed:{}", randomSeed);
        log.info("errorOrder:{}", errorOrder);
        log.info("SCWC:{}", DebugController.SID_CODESERVICE_WITH_CACHE);
        for (Map.Entry<String, CodeServiceWithCache> key : DebugController.SID_CODESERVICE_WITH_CACHE.entrySet()) {
            log.info("key:{},value:{}", key.getKey(), key.getValue());
        }
        DebugController.SID_CODESERVICE_WITH_CACHE.
                get(DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString()))
                .getCodeService().setRandom(randomSeed,errorOrder);
    }


    public void setRandom(Data data, Exercise exercise) {

        Map<String,String> errorOrderMap=data.getErrorOrder();
        if(data.getException().isEmpty()&&data.getError_num()==0&&errorOrderMap.size()>0&&!(data.getStatus()=="quitDebug")){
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
            if (errorOrder.get(order).charAt(0) == '1')
                errorOrder.remove(order);
            else if (errorOrder.get(order).charAt(0) == '2')
                errorOrder.replace(order, "0" + errorOrder.get(order).substring(1));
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
        if (!data.getException().isEmpty())
            exercise.setExceptionCount(exercise.getExceptionCount() + 1);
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
        if (debug) {
            dtoMap.put("backtrace", data.getBackTrace());
            dtoMap.put("lineNum", data.getLineNum());
            dtoMap.put("variables", data.getVariables());
            dtoMap.put("watchPoint", data.getWatchPoint());
        }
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
                    data.getException().equals("")) {
                if (exercise.getFirstPastTime() == null)
                    exercise.setFirstPastTime(getDate());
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
                if(exercise.getExerciseStatus()!=2){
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

    public void saveBp(ChangeBpOrWpFormat changeBpOrWpFormat) {
        Integer eID = changeBpOrWpFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);
        String[] add_bps = changeBpOrWpFormat.getAddPoints().trim().split(",");
        String[] del_bps = changeBpOrWpFormat.getDelPoints().trim().split(",");
        List<String> breakpoints = new ArrayList<>();
        String bpStr = exercise.getBreakpoints();
        if (bpStr != null) {
            breakpoints = JSON.toJavaObject(JSON.parseArray(bpStr), List.class);
        }
        for (String bp : add_bps) {
            bp = bp.trim();
            if (!bp.equals("") && !breakpoints.contains(bp)) breakpoints.add(bp);
        }
        breakpoints.removeAll(Arrays.asList(del_bps));

        exercise.setBreakpoints(JSON.toJSONString(breakpoints));
        exerciseService.savePoints(exercise);
    }
}
