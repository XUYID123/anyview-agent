package com.anyview.gdb.controller;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamReInfo;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.entity.*;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.gdb.enums.SocketMsgEnum;
import com.anyview.gdb.service.*;
import com.anyview.gdb.service.impl.CodeServiceImpl;
import com.anyview.gdb.utils.SpringUtil;
import com.anyview.gdb.utils.XMLUtil;
import com.anyview.gdb.utils.MapUtil;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.websocket.Session;
import javax.xml.transform.TransformerConfigurationException;
import java.io.File;
import java.util.*;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-19 22:28
 * @Modified By: ShallCanyon
 * @Modified time: 2021-11-4 16:08
 */
@Slf4j
public class CodeController {
    private final String ID;

    private ExerciseService exerciseService = (ExerciseService) SpringUtil.getBean("exerciseServiceImpl");

    private StudentService studentService= (StudentService) SpringUtil.getBean("studentServiceImpl");

    private QuestionService questionService = (QuestionService) SpringUtil.getBean("questionServiceImpl");

    //private VisualRelationshipService visualRelationshipService = (VisualRelationshipService) SpringUtil.getBean("visualRelationshipServiceImpl");

    //private VisualTypeService visualTypeService = (VisualTypeService) SpringUtil.getBean("visualTypeServiceImpl");

    private VisualService visualService = (VisualService) SpringUtil.getBean("visualServiceImpl");

    private CodeService codeService;//(CodeService) SpringUtil.getBean("codeServiceImpl");

    private RedisTemplate redisTemplate = (RedisTemplate) SpringUtil.getBean("redisTemplate");

    private XMLUtil xmlUtil = new XMLUtil();

    //private List<VisualType> visualTypes;

    //private List<VisualRelationship> visualRelationships;

    private List<Visualization> visualizations;

    private Map errorOrder;


    public CodeController(String ID) {
        this.ID = ID;
        this.codeService = new CodeServiceImpl(ID);
        //visualRelationships = visualRelationshipService.getAll();
        //visualTypes = visualTypeService.getAll();
        //visualizations = visualService.findByParams(new HashMap<String, Object>());
        visualizations = visualService.getAll();
    }

    /**
     * 编译题目
     * @param compileFormat 编译题目需要的题目信息
     * @return socket信息
     * @throws TransformerConfigurationException
     */
    public SocketMsg compileCode(CompileFormat compileFormat) throws TransformerConfigurationException {
        SocketMsg socketMsg = new SocketMsg<>(SocketMsgEnum.CompileRes.getType());
        Integer EID = compileFormat.getEID();
        //获取用户做题记录对象
        Exercise exercise = exerciseService.getExercise(EID);
        Student student= studentService.getStudentById(exercise.getSid());
        QuestionRes questionRes = compileFormat.getQuestionRes();
        Question question = questionService.getById(exercise.getPid());
        String fullName = questionRes.getQuestionFullName();
        //用户题目文件夹在服务器上的路径
        String path = "/var/my_anyview1/linux_any/" + ID + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        String answerCode = compileFormat.getStuCode();
        String cmpResult;
        boolean isTeacher = compileFormat.getIsTeacher();
        File filePath = new File(path);
        //判断题目文件是否已经存在，若存在则说明当前用户已经编译过本题
        if (filePath.exists()) {
            //比较题库文件更新时间与用户的编译文件时间，以确定是否需要更新用户的编译文件
            Date folderLastModified = new Date(filePath.lastModified());
            log.info("eid为{}的用户关于题目{}的编译文件最新时间为: {}", EID, fullName, folderLastModified);
            Date questionLastUpdated = question.getUpdatedDate();
            log.info("题目{}的文件最新时间为: {}", fullName, questionLastUpdated);
            if(questionLastUpdated.before(folderLastModified)){
                //用户之前已经编译过，执行此函数
                cmpResult = codeService.compile(compileFormat,student.getUsername());
            }else{  //题库最新版本比学生编译历史要新，重新生成学生编译的文件
                cmpResult = codeService.compile(compileFormat, question.getContent(),student.getUsername());
            }
        } else {
            if (exercise == null) {
                socketMsg.setContent("ERROR: can not fetch exercise where EID=" + EID);
                return socketMsg;
            }
            //用户之前没编译过，执行此函数
            cmpResult = codeService.compile(compileFormat, question.getContent(),student.getUsername());
        }

        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, "cmprightcount", "cmperrorcount");
        //设置当前题目的状态，有编译失败，有编译成功，有通过题目三种状态，具体分别是什么忘记了。
        exercise.setExerciseStatus(1);
        if (cmpResult.contains("编译中断")) {
            dtoMap.put("result", "编译中断!<br>");
            socketMsg.setContent(dtoMap);
            return socketMsg;
        }
        if (!isTeacher) {
            if (!isEndedExam(exercise)) {
                if (cmpResult.contains("编译成功")) {
                    exercise.setCmpRightCount(exercise.getCmpRightCount() + 1);
                } else {
                    exercise.setCmpErrorCount(exercise.getCmpErrorCount() + 1);
                }
            }

            xmlUtil = new XMLUtil();
            String xml = xmlUtil.stringToXML_String(answerCode);
            //保存用户的答案
            exercise.setContent(xml);
            exercise.setCmpCount(exercise.getCmpRightCount() + exercise.getCmpErrorCount());
            //更新数据库的用户做题记录
            exerciseService.updateExercise(exercise);
        }

        dtoMap.put("result", cmpResult);
        socketMsg.setContent(dtoMap);

        return socketMsg;
    }

    /**
     * 中止编译
     * @param eID 当前学生对此题的做题记录的ID
     * @return socket信息
     */
    public SocketMsg interruptCompile(int eID) {
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.InterruptCompRes.getType());
        codeService.interruptCompile();
        return socketMsg;
    }

    /**
     * 保存本次运行的数据到数据库中
     * @param data
     * @param isTeacher
     * @param exercise
     * @param errorOrder
     * @param endedExam
     */
    private void saveRunResult(Data data, boolean isTeacher, Exercise exercise, Map errorOrder, boolean endedExam) {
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
            }

            if (!endedExam) {
                exercise.setRightDataCount(exercise.getRightDataCount() + data.getRight_num());
                exercise.setErrorDataCount(exercise.getErrorDataCount() + data.getError_num());
            }

            exercise.setLastPastTime(getDate());
            exerciseService.updateExercise(exercise);
        }

    }

    /**
     * 题目运行
     * @param runFormat 运行题目需要的题目信息
     * @return socket信息
     */
    public SocketMsg runGroup(RunFormat runFormat) {
        SocketMsg socketMsg = new SocketMsg<>(SocketMsgEnum.RunGroupRes.getType());
        Integer eId = runFormat.getEID();
        //获取
        Exercise exercise = exerciseService.getExercise(eId);
        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        Date questionUpdateTime = question.getUpdatedDate();
        boolean isTeacher = runFormat.getIsTeacher();
        errorOrder = new HashMap<>();
        //随机值更新时间为空说明之前用户没做过这道题目;随机值更新时间比题目更新时间早，说明这道题目的做题数据需要归零
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            exercise.setRandom(0);
            exercise.setErrorOrder("{}");
            exercise.setRandomUpdateTime(getDate());
            exerciseService.saveRandom(exercise);
        } else if (exercise.getErrorOrder() != null) {
            //如果这道题目有错误的做题数据，需要把错误数据变成Map类型
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        }
        //给随机值种子和做题错误数据赋值codeService，codeService利用这两个数据来调试和运行
        getRandom(exercise);

        Data data = codeService.runGroup(runFormat);

        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, "runerrcount", "runrightcount");
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0 && errorOrder.isEmpty();

        //是否通过题目的状态
        dtoMap.put("passed", passed);
        if (passed) {
            // redis channel publish msg of question pass
            exercise.setExerciseStatus(2);
            ExamReInfo examReInfo = new ExamReInfo(exercise.getVid(),
                                    exercise.getCid(), exercise.getEid());
            ExamRedisMsg<ExamReInfo> examRedisMsg = new ExamRedisMsg<>(examReInfo,
                    EnumConstants.authorityEnum.student.getValue(), exercise.getSid());
            redisTemplate.convertAndSend(ExamplanEnum.QUESTION_PASS_CHANNEL, examRedisMsg);
        }

        socketMsg.setContent(wrapData(false, dtoMap, data));

        //进行数据保存到数据库的操作
        boolean endedExam = isEndedExam(exercise);
        saveRunResult(data, isTeacher, exercise, errorOrder, endedExam);

        return socketMsg;
    }

    /**
     * 中止运行
     * @param eID 当前学生对此题的做题记录的ID
     * @return socket信息
     */
    public SocketMsg interruptRun(int eID) {
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.InterruptRunRes.getType());
        //Exercise exercise = exerciseService.getExercise(eID);
        codeService.interruptRun();
        return socketMsg;
    }

    /**
     * 启动调试
     * @param debugFormat 调试题目需要的题目信息
     * @return socket信息
     */
    public SocketMsg startDebug(DebugFormat debugFormat) {
        SocketMsg socketMsg = new SocketMsg<Data>(SocketMsgEnum.DebugRes.getType());
        Integer eId = debugFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eId);
        String wpStr = exercise.getWatchpoints();
        boolean isTeacher = debugFormat.getIsTeacher();
        List<String> wp_list = new ArrayList<>();

        if (wpStr != null && !isTeacher) {
            Map<String, String> watchpoints = JSON.toJavaObject(JSON.parseObject(wpStr), Map.class);
            for (int i = 1; i < watchpoints.size() + 1; i++) {
                wp_list.add(watchpoints.get(String.valueOf(i)));
            }
        }

        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        Date questionUpdateTime = question.getUpdatedDate();
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            exercise.setRandom(0);
            exercise.setErrorOrder("{}");
            exercise.setRandomUpdateTime(getDate());
            exerciseService.saveRandom(exercise);
        }

        getRandom(exercise);
        //Data data = codeService.startDebug(debugFormat, visualTypes, visualRelationships, wp_list);
        Data data = codeService.startDebug(debugFormat, visualizations, wp_list);
        if (!isTeacher) {
            //如果已经调试完
            if (data.isEnd()) {
                //这里主要往数据库保存exercise的随机值，随机值更新时间，错误数据(运行完肯定会更新错误数据)
                setRandom(data, exercise);
                //这里主要往数据库保存exercise的正确运行次数，错误运行次数，代码出错次数等等
                saveRecord(data, exercise);
            }
            //这里主要往数据库保存exercise的断点信息
            exercise.setBreakpoints(JSON.toJSONString(debugFormat.getBp().split(",")));
            exerciseService.savePoints(exercise);
        }

        Map<String, Object> dtoMap = new HashMap<>();
        socketMsg.setContent(wrapData(true, dtoMap, data));
        return socketMsg;
    }

    /**
     * 调试模式-下一步
     * @param nextStepFormat
     * @return socket信息
     */
    public SocketMsg nextStep(NextStepFormat nextStepFormat) {
        SocketMsg socketMsg = new SocketMsg<Data>(SocketMsgEnum.NextStepRes.getType());
        String cmd = nextStepFormat.getCmd();
        boolean isTeacher = nextStepFormat.getIsTeacher();
        Data data = codeService.nextStep(cmd);

        if (data.isEnd() && !isTeacher) {
            Exercise exercise = exerciseService.getExercise(nextStepFormat.getEID());
            setRandom(data, exercise);
            saveRecord(data, exercise);
        }
        Map<String, Object> dtoMap = new HashMap<>();
        socketMsg.setContent(wrapData(true, dtoMap, data));
        return socketMsg;
    }

    /**
     * 调试模式-退出调试
     * @param quitDebugFormat
     * @return socket信息
     */
    public SocketMsg quitDebug(QuitDebugFormat quitDebugFormat) {
        SocketMsg socketMsg = new SocketMsg<>(SocketMsgEnum.QuitDebugRes.getType());
        Integer eID = quitDebugFormat.getEID();
        boolean isTeacher = quitDebugFormat.getIsTeacher();
        Data data = codeService.quitDebug();
        if (!isTeacher) {
            codeService.setRandom(data);
            Exercise exercise = exerciseService.getExercise(eID);
            setRandom(data, exercise);
            saveRecord(data, exercise);
        }

        return socketMsg;
    }

    /**
     * 学生代码有需要输入时执行，使前端将学生的输入传递给gdb
     * @param exeInputFormat
     * @return socket信息
     */
    public SocketMsg exeInput(ExeInputFormat exeInputFormat) {
        SocketMsg socketMsg = new SocketMsg((SocketMsgEnum.ExeInputRes.getType()));
        Integer eID = exeInputFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);
        String inputStr = exeInputFormat.getInputStr();
        boolean isTeacher = exeInputFormat.getIsTeacher();

        Data data = codeService.exeInput(inputStr);
        if (data.isEnd() && !isTeacher) {
            setRandom(data, exercise);
            saveRecord(data, exercise);
        }
        Map<String, Object> dtoMap;
        if (data.getStatus().contains("Run")) {
            boolean endedExam = isEndedExam(exercise);
            saveRunResult(data, isTeacher, exercise, errorOrder, endedExam);
            dtoMap = MapUtil.obj2Map(exercise, "runerrcount", "runrightcount");
            boolean passed = exercise.getFirstPastCode() != null;
            dtoMap.put("passed", passed);
            socketMsg.setContent(wrapData(false, dtoMap, data));
        } else {
            if (data.isEnd() && !isTeacher) {
                setRandom(data, exercise);
                saveRecord(data, exercise);
            }
            dtoMap = new HashMap<>();
            socketMsg.setContent(wrapData(true, dtoMap, data));
        }
        return socketMsg;
    }

    /**
     *
     * @param eID
     * @return socket信息
     */
    public SocketMsg interruptInput(int eID) {
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.InterruptInputRes.getType());
        //Exercise exercise = exerciseService.getExercise(eID);
        codeService.interruptInput();
        return socketMsg;
    }

    /**
     * 在学生进行一次调试后，保存这次调试的断点到数据库中，可以用作学生重新打开该题目时恢复断点状态
     * @param changeBpOrWpFormat
     */
    private void saveBp(ChangeBpOrWpFormat changeBpOrWpFormat) {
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

    /**
     * 修改断点
     * @param changeBpOrWpFormat
     * @return socket信息
     */
    public SocketMsg changeBp(ChangeBpOrWpFormat changeBpOrWpFormat) {
        boolean isTeacher = changeBpOrWpFormat.getIsTeacher();
        if (!isTeacher) saveBp(changeBpOrWpFormat);
        return codeService.changeBp(changeBpOrWpFormat);
    }

    /**
     * 设定监视点
     * @param changeBpOrWpFormat
     * @return socket信息
     */
    public SocketMsg<Map<String, Object>> setWatchPoint(ChangeBpOrWpFormat changeBpOrWpFormat) {
        Integer eID = changeBpOrWpFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);
        String add_wp = changeBpOrWpFormat.getAddPoints().trim();
        String del_wp = changeBpOrWpFormat.getDelPoints().trim();
        Map<String, String> watchpoints = new HashMap<>();

        String wpStr = exercise.getWatchpoints();
        if (wpStr != null) {
            watchpoints = JSON.toJavaObject(JSON.parseObject(wpStr), Map.class);
        }
        if (watchpoints.containsValue(add_wp)) {
            add_wp = "";
        }
        if (!del_wp.equals("") && !watchpoints.containsValue(del_wp)) {
            del_wp = "";
        }
        if (!add_wp.equals("") && !del_wp.equals("")) {
            for (int i = 1; i < watchpoints.size() + 1; i++) {
                if (watchpoints.get(String.valueOf(i)).equals(del_wp)) {
                    watchpoints.replace(String.valueOf(i), add_wp);
                    break;
                }
            }
        } else if (!del_wp.equals("")) {
            int count = 0;
            for (int i = 1; i < watchpoints.size() + 1; i++) {
                if (watchpoints.get(String.valueOf(i)).equals(del_wp)) {
                    for (int j = i; j < watchpoints.size(); j++) {
                        watchpoints.replace(String.valueOf(j), watchpoints.get(String.valueOf(j + 1)));
                    }
                    count++;
                }
            }
            for (int i = 0; i < count; i++)
                watchpoints.remove(String.valueOf(watchpoints.size()));
        } else if (!add_wp.equals("")) {
            watchpoints.put(String.valueOf(watchpoints.size() + 1), add_wp);
        }

        boolean isTeacher = changeBpOrWpFormat.getIsTeacher();
        if (!isTeacher) {
            exercise.setWatchpoints(JSON.toJSONString(watchpoints));
            exerciseService.savePoints(exercise);
        }
        return codeService.setWatchPoint(changeBpOrWpFormat);
    }

    /**
     *
     * @param name
     * @return socket信息
     */
    public SocketMsg getFollowVariate(String name) {
        return codeService.getFollowVariate(name);
    }

    /**
     *
     * @param order
     * @param action
     * @param eID 当前学生对此题的做题记录的ID
     * @return socket信息
     */
    public SocketMsg<String> handleErrorOrder(String order, String action, Integer eID) {
        SocketMsg<String> socketMsg = new SocketMsg(SocketMsgEnum.HandleOrderRes.getType());
        Exercise exercise = exerciseService.getExercise(eID);
        Map<String, String> errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);

        int count = 0;
        for (String od : errorOrder.keySet()) {
            if (errorOrder.get(od).charAt(1) == '1') count++;
        }
        if (count == errorOrder.size() - 1 && action.equals("disable") && exercise.getExerciseStatus() != 2) {
            socketMsg.setContent("failed");
            return socketMsg;
        }

        if (action.equals("remove") && exercise.getExerciseStatus() != 2) {
            socketMsg.setContent("failed");
            return socketMsg;
        }
        errorOrder = codeService.handleErrorOrder(order, action, errorOrder);
        if (errorOrder.isEmpty()) exercise.setRandom(0);
        exercise.setErrorOrder(JSON.toJSONString(errorOrder));

        exerciseService.saveRandom(exercise);
        socketMsg.setContent("success");

        return socketMsg;

    }


    @GetMapping(value = "getLastCache")
    public String getLastCache(@RequestParam("StudentId") int studentId) {
        String key = "StudentID_Question_" + studentId;
        ValueOperations<String, String> operations = redisTemplate.opsForValue();
        String code = "";
        boolean hasKey = redisTemplate.hasKey(key);
        if (hasKey) {
            code = operations.get(key);
            log.info("从缓存中拿code");
        } else {
            operations.set(key, code);
        }
        return code;
    }

    /**
     * 保存学生代码
     * @param eID 当前学生对此题的做题记录的ID
     * @param studentCode 学生代码字符串
     * @return socket信息--保存成功或失败
     * @throws TransformerConfigurationException
     */
    public SocketMsg saveStudentCode(Integer eID, String studentCode) throws TransformerConfigurationException {
        xmlUtil = new XMLUtil();
        Exercise exercise = exerciseService.getExercise(eID);
        exercise.setContent(xmlUtil.stringToXML_String(studentCode));
        SocketMsg socketRes;
        if (exerciseService.updateExercise(exercise) == 1) {
            socketRes = new SocketMsg(89, "保存成功");
        } else {
            socketRes = new SocketMsg(89, "保存失败");
        }
        return socketRes;
    }

    /**
     *
     * @param eID 当前学生对此题的做题记录的ID
     * @return socket信息
     */
    public SocketMsg getErrorOrder(Integer eID) {
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.GetErrorOrderRes.getType());
        Exercise exercise = exerciseService.getExercise(eID);

        Map<String, String> errorOrder = new LinkedHashMap<>();
        if (exercise.getErrorOrder() != null)
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        socketMsg.setContent(errorOrder);

        return socketMsg;
    }

    /**
     * 获取过往记录的代码
     * type为0时，获取首次通过的代码；type为1时，获取上一次通过的代码
     * @param eID 当前学生对此题的做题记录的ID
     * @param type 指定的获取方式
     * @return socket信息
     */
    public SocketMsg getPastCode(Integer eID, Integer type) {//0-首次通过的代码，1-上一次通过的代码
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.GetPastCodeRes.getType());
        Exercise exercise = exerciseService.getExercise(eID);

        String code = type == 0 ? exercise.getFirstPastCode() : exercise.getLastPastCode();
        if (code != null) {
            try {
                code = XMLUtil.exerciseContent(code);
            } catch (DocumentException e) {
                e.printStackTrace();
            }
        }
        socketMsg.setContent(code);

        return socketMsg;
    }

    /**
     * 给随机值种子和做题错误数据赋值codeService，codeService利用这两个数据来调试和运行
     * @param exercise
     */
    private void getRandom(Exercise exercise) {
        long randomSeed = exercise.getRandom();
        Map<String, String> errorOrder = new HashMap<>();
        if (exercise.getErrorOrder() != null)
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        codeService.setRandom(randomSeed, errorOrder);
    }

    /**
     * 这里主要往数据库保存exercise的随机值，随机值更新时间，错误数据(运行完肯定会更新错误数据)
     * @param data
     * @param exercise
     */
    private void setRandom(Data data, Exercise exercise) {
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

    /**
     * 这里主要往数据库保存exercise的正确运行次数，错误运行次数，代码出错次数等等
     * @param data
     * @param exercise
     */
    private void saveRecord(Data data, Exercise exercise) {
        exercise.setRightDataCount(exercise.getRightDataCount() + data.getRight_num());
        exercise.setErrorDataCount(exercise.getErrorDataCount() + data.getError_num());
        if (!data.getException().isEmpty())
            exercise.setExceptionCount(exercise.getExceptionCount() + 1);
        exerciseService.updateExercise(exercise);
    }

    /**
     *
     * @param saveBPFormat
     * @return socket信息
     */
    public SocketMsg saveBreakpoints(SaveBPFormat saveBPFormat) {
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.SaveBreakpointsRes.getType());
        Integer eID = saveBPFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);
        String[] bps = saveBPFormat.getBp().trim().split(",");
        List<String> breakpoints = new ArrayList<>();
        for (String bp : bps) {
            if (!bp.trim().equals("")) breakpoints.add(bp);
        }

        exercise.setBreakpoints(JSON.toJSONString(breakpoints));
        exerciseService.savePoints(exercise);
        return socketMsg;
    }

    /**
     *
     * @param saveWPFormat
     * @return socket信息
     */
    public SocketMsg saveWatchpoints(SaveWPFormat saveWPFormat) {
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.SaveWatchpointsRes.getType());
        Integer eID = saveWPFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);

        exercise.setWatchpoints(saveWPFormat.getWp());
        exerciseService.savePoints(exercise);
        return socketMsg;
    }

    /**
     *
     * @param eID
     * @return socket信息
     */
    public SocketMsg getBreakpoints(Integer eID) {
        SocketMsg socketMsg = new SocketMsg(SocketMsgEnum.GetBreakpointsRes.getType());
        Exercise exercise = exerciseService.getExercise(eID);
        if (exercise.getBreakpoints() != null)
            socketMsg.setContent(JSON.parseArray(exercise.getBreakpoints()));
        return socketMsg;
    }

    /**
     *
     * @param debug
     * @param dtoMap
     * @param data
     * @return
     */
    private Map<String, Object> wrapData(boolean debug, Map<String, Object> dtoMap, Data data) {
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

    /**
     *
     * @param exercise
     * @return
     */
    private boolean isEndedExam(Exercise exercise) {
        return exercise.getKind() != null && exercise.getKind() == 1 && exercise.getExerciseStatus() == 2;
    }

    /**
     * 获取当前时间
     * @return 当前时间
     */
    private Date getDate() {
        Calendar calendar = Calendar.getInstance();
        // calendar.add(Calendar.HOUR, 8);
        return calendar.getTime();
    }
}
