package com.anyview.gdb.controller;

import com.alibaba.fastjson.JSON;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.gdb.GdbApplication;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.gdb.service.*;
import com.anyview.gdb.service.impl.CodeServiceImpl;
import com.anyview.gdb.utils.GdbApplicationHelper;
import com.anyview.gdb.utils.MapUtil;
import com.anyview.gdb.utils.XMLUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.dom4j.DocumentException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.io.File;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author junfu
 * @description
 * @date 2021/9/8
 * @Modified By: ShallCanyon
 * @Modified at: 2021-11-4 16:08
 * */
@Slf4j
@RestController
@RequestMapping("/debug")
public class DebugController {

    @Resource
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private StudentService studentService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private DebugService debugService;

    @Autowired
    private RedisTemplate<String,Object> redisTemplate;
/*
    @Autowired
    private VisualRelationshipService visualRelationshipService;

    @Autowired
    private VisualTypeService visualTypeService;

    private List<VisualType> visualTypes;

    private List<VisualRelationship> visualRelationships;
*/
    @Autowired
    private VisualService visualService;

    private List<Visualization> visualizations;

    public static final Map<String,CodeServiceWithCache> SID_CODESERVICE_WITH_CACHE = new ConcurrentHashMap<>();

    public static final Map<String,Long> SID_DX = new ConcurrentHashMap<>();

    @PostConstruct
    public void init(){
        //todo 需修改获取方式不该直接读入
        /*visualTypes = visualTypeService.getAll();
        visualRelationships = visualRelationshipService.getAll();*/
        //visualizations = visualizationService.findByParams(new HashMap<String, Object>());
        visualizations = visualService.getAll();
    }

    @PutMapping("/initDebug")
    public ResultDto<?> initDebug(){
        Long userId = GdbApplicationHelper.getCurrentUserInfo().getId();
        String studentIdInMd5Hex = DigestUtils.md5Hex(userId.toString());
        log.info("http-gdb-[{}]：初始化学生信息",studentIdInMd5Hex);

        if(SID_CODESERVICE_WITH_CACHE.containsKey(studentIdInMd5Hex)) {
            log.info("http-gdb-[{}]：找到该学生原先gdb相关数据,准备清除",studentIdInMd5Hex);
            ReleaseSource.cleanFileAndCodeService(studentIdInMd5Hex);
        }
        SID_CODESERVICE_WITH_CACHE.put(studentIdInMd5Hex,
                new CodeServiceWithCache(new CodeServiceImpl(studentIdInMd5Hex)
                        ,System.currentTimeMillis()));
        studentService.setLogin(userId);

        return ResultDto.buildSuccessResult();
    }

    @PostMapping("/release")
    public ResultDto<?> releaseCodeService(){
        String studentIdInMd5Hex = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());

        if (SID_CODESERVICE_WITH_CACHE.containsKey(studentIdInMd5Hex)) {
            ReleaseSource.cleanFileAndCodeService(studentIdInMd5Hex);
            SID_DX.remove(studentIdInMd5Hex);
            log.info("http-gdb-[{}]：释放学生的codeService",studentIdInMd5Hex);
        } else {
            log.info("http-gdb-[{}]：该学生的codeService数据在已被清除",studentIdInMd5Hex);
        }
        return ResultDto.buildSuccessResult();
    }

    @PostMapping("/start")
    public ResultDto<?> start(DebugFormat debugFormat){
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        debugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        SID_DX.put(sId,System.currentTimeMillis());
        log.info("http-gdb-[{}]：开始调试",sId);
        Exercise exercise = exerciseService.getExercise(debugFormat.getEID());
        String wpStr = exercise.getWatchpoints();
        List<String> wp_list = new ArrayList<>();
        if (wpStr != null && !debugFormat.getIsTeacher()) {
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
            exercise.setRandomUpdateTime(debugService.getDate());
            exerciseService.saveRandom(exercise);
        }
        log.info("exercise:{}", exercise);
        debugService.getRandom(exercise);

        Data data = getCodeServiceFromCache(sId).startDebug(debugFormat, visualizations, wp_list);
        if (!debugFormat.getIsTeacher()) {
            if (data.isEnd()) {
                debugService.setRandom(data, exercise);
                debugService.saveRecord(data, exercise);
            }
            exercise.setBreakpoints(JSON.toJSONString(debugFormat.getBp().split(",")));
            exerciseService.savePoints(exercise);
        }

        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(debugService.wrapData(true, dtoMap, data));
    }

    @PostMapping("/nextStep")
    public ResultDto<?> nextStep(NextStepFormat nextStepFormat){
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        nextStepFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        log.info("http-gdb-[{}]：下一行",sId);
        String cmd = nextStepFormat.getCmd();

        Data data = getCodeServiceFromCache(sId).nextStep(cmd);

        UserInfo userInfo = GdbApplicationHelper.getCurrentUserInfo();
        if (data.isEnd() && !userInfo.isTeacher()) {
            Exercise exercise = exerciseService.getExercise(nextStepFormat.getEID());
            debugService.setRandom(data, exercise);
            debugService.saveRecord(data, exercise);
        }
        Map<String, Object> dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(debugService.wrapData(true, dtoMap, data));
    }

    @PostMapping("/quitDebug")
    public ResultDto<?> quitDebug(QuitDebugFormat quitDebugFormat){
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        quitDebugFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        log.info("http-gdb-[{}]：终止调试",sId);
        Integer eID = quitDebugFormat.getEID();
        boolean isTeacher = quitDebugFormat.getIsTeacher();

        if (SID_DX.containsKey(sId)) {
            Data data = getCodeServiceFromCache(sId).quitDebug();
            if (!isTeacher) {
                getCodeServiceFromCache(sId).setRandom(data);
                Exercise exercise = exerciseService.getExercise(eID);
                debugService.setRandom(data, exercise);
                debugService.saveRecord(data, exercise);
            }
        } else {
            return ResultDto.buildErrorMessage(ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getCode(),
                    ResultCodeEnum.XDB_DEBUG_DATA_OUTDATED.getMessage());
        }

        return ResultDto.buildSuccessResult();
    }

    @PostMapping("/compile")
    public ResultDto<?> compile(CompileFormat compileFormat) throws TransformerConfigurationException, UnsupportedEncodingException {
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        compileFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        // base64解码
        // 转码
        compileFormat.setStuCode(URLDecoder.decode(new String(Base64.getDecoder().decode(compileFormat.getStuCode())),"UTF-8"));
        log.info("http-gdb-[{}]：编译",sId);
        CodeService codeService = getCodeServiceFromCache(sId);
        Integer eID = compileFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);

        //信息校验
        UserInfo userInfo = GdbApplicationHelper.getCurrentUserInfo();
        if(userInfo.isStudent() && !exercise.getSid().equals(userInfo.getId())) {
            log.info("id为[{}]的用户[{}]编译他人代码,请特别留意",userInfo.getId(), userInfo.getName());
            return ResultDto.buildSuccessMessage("用户出现异常行为,该行为已被记录");
        }

        Student student= studentService.getStudentById(exercise.getSid());
        QuestionRes questionRes = compileFormat.getQuestionRes();
        Question question = questionService.getById(exercise.getPid());
        String fullName = questionRes.getQuestionFullName();
        String path = "/var/my_anyview1/linux_any/" + sId + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        String answerCode = compileFormat.getStuCode();
        String cmpResult;
        File filePath = new File(path);
        if (filePath.exists()) {
            //比较题库文件更新时间与用户的编译文件时间，以确定是否需要更新用户的编译文件
            Date folderLastModified = new Date(filePath.lastModified());
            log.info("eid为{}的用户关于题目{}的编译文件最新时间为: {}", eID, fullName, folderLastModified);
            Date questionLastUpdated = question.getUpdatedDate();
            log.info("题目{}的文件最新时间为: {}", fullName, questionLastUpdated);
            if(questionLastUpdated.before(folderLastModified)){ //用户之前已经编译过，执行此函数
                cmpResult = codeService.compile(compileFormat,student.getUsername());
            }else{  //题库最新版本比学生编译历史要新，重新生成学生编译的文件
                cmpResult = codeService.compile(compileFormat, question.getContent(),student.getUsername());
            }
        } else {
            if (exercise == null) {
                return ResultDto.buildSimpleErrorMessage("ERROR: can not fetch exercise where eID=" + eID);
            }
            //Question question = questionService.getById(exercise.getPid());
            cmpResult = codeService.compile(compileFormat, question.getContent(),student.getUsername());
        }

        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, "cmprightcount", "cmperrorcount");
        if (cmpResult.contains("编译中断")) {
            dtoMap.put("result", "编译中断!<br>");
            return ResultDto.buildSuccessData(dtoMap);
        }
        //不是老师则进行数据更新
        if (!userInfo.isTeacher()) {
            if (!debugService.isEndedExam(exercise)) {
                if (cmpResult.contains("编译成功")) {
                    exercise.setCmpRightCount(exercise.getCmpRightCount() + 1);
                } else {
                    exercise.setCmpErrorCount(exercise.getCmpErrorCount() + 1);
                }
            }
            XMLUtil xmlUtil=new XMLUtil();
            String xml = xmlUtil.stringToXML_String(answerCode);
            exercise.setContent(xml);
            log.info("----------------------------------------------------");
            exercise.setCmpCount(exercise.getCmpRightCount() + exercise.getCmpErrorCount());
            exerciseService.updateExercise(exercise);
        }

        dtoMap.put("result", cmpResult);
        log.info("http-gdb-[{}]：编译结束",sId);
        return ResultDto.buildSuccessData(dtoMap);
    }

    @PostMapping("/runGroup")
    public ResultDto<?> runGroup(RunFormat runFormat){
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        runFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        log.info("http-gdb-[{}]：成组运行",sId);
        Integer eID = runFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);

        //信息校验
        UserInfo userInfo = GdbApplicationHelper.getCurrentUserInfo();
        if(userInfo.isStudent() && !userInfo.getId().equals(exercise.getSid())) {
            log.info("id为[{}]的用户[{}]异常运行他人代码,请特别留意",userInfo.getId(), userInfo.getName());
            return ResultDto.buildSuccessMessage("用户出现异常行为,该行为已被记录");
        }

        Date randomUpdateTime = exercise.getRandomUpdateTime();
        Question question = questionService.getById(exercise.getPid());
        Date questionUpdateTime = question.getUpdatedDate();
        boolean isTeacher = runFormat.getIsTeacher();
        Map errorOrder = new HashMap<>();
        if (randomUpdateTime == null || randomUpdateTime.before(questionUpdateTime)) {
            exercise.setRandom(0);
            exercise.setErrorOrder("{}");
            exercise.setRandomUpdateTime(debugService.getDate());
            exerciseService.saveRandom(exercise);
        } else if (exercise.getErrorOrder() != null) {
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        }

        debugService.getRandom(exercise);
        Data data = getCodeServiceFromCache(sId).runGroup(runFormat);


        Map<String, Object> dtoMap = MapUtil.obj2Map(exercise, "runerrcount", "runrightcount");
        boolean passed = data.getRight_num() > 0 && data.getError_num() == 0 && errorOrder.isEmpty();
        dtoMap.put("passed", passed);
        if (passed) {
            // publish msg of question pass
            if(!ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(exercise.getExerciseStatus())){
                // publish if not passed
                ExamReInfo examReInfo = new ExamReInfo(exercise.getVid(),
                        exercise.getCid(), exercise.getEid());
                ExamRedisMsg<ExamReInfo> examRedisMsg = new ExamRedisMsg<>(examReInfo,
                        EnumConstants.authorityEnum.student.getValue(), exercise.getSid());
                rabbitTemplate.convertAndSend("direct.exchange", "direct.routing-key", examRedisMsg);
            }
            exercise.setExerciseStatus(2);
        }
        if(!passed&&exercise.getExerciseStatus()!=2) {
            exercise.setExerciseStatus(1);
        }
        boolean endedExam = debugService.isEndedExam(exercise);
        debugService.saveRunResult(data, isTeacher, exercise, errorOrder, endedExam);

        return ResultDto.buildSuccessData(debugService.wrapData(false, dtoMap, data));
    }

    @PostMapping("/changeBreakPoint")
    public ResultDto<?> changeBreakPoint(ChangeBpOrWpFormat changeBpOrWpFormat){
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        changeBpOrWpFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        log.info("http-gdb-[{}]：增删断点",sId);
        boolean isTeacher = changeBpOrWpFormat.getIsTeacher();
        if (!isTeacher) debugService.saveBp(changeBpOrWpFormat);
        return ResultDto.buildSuccessData(getCodeServiceFromCache(sId).changeBp(changeBpOrWpFormat).getContent());
    }

    @PostMapping("/getFollowVariate")
    public ResultDto<?> getFollowVariate(String name){
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        log.info("http-gdb-[{}]：继续展开变量信息",sId);
        return ResultDto.buildSuccessData(getCodeServiceFromCache(sId).getFollowVariate(name).getContent());
    }

    @PostMapping("/setWatchPoint")
    public ResultDto setWatchPoint(ChangeBpOrWpFormat changeBpOrWpFormat){
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        changeBpOrWpFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        log.info("http-gdb-[{}]：设置观察点",sId);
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
        return ResultDto.buildSuccessData(getCodeServiceFromCache(sId).setWatchPoint(changeBpOrWpFormat).getContent());
    }

    @PostMapping("/saveStudentCode")
    public ResultDto<?> saveStudentCode(Integer eID, String studentCode) throws TransformerConfigurationException, UnsupportedEncodingException {
        // base64解码
        studentCode = URLDecoder.decode(new String(Base64.getDecoder().decode(studentCode)),"UTF-8");
        log.info("http-gdb-[{}]：保存学生代码","eid:"+eID);
        Exercise exercise = exerciseService.getExercise(eID);

        UserInfo userInfo = GdbApplicationHelper.getCurrentUserInfo();
        if(userInfo.isStudent() && !userInfo.getId().equals(exercise.getSid())) {
            log.info("id为[{}]的用户[{}]异常保存他人代码,请特别留意",userInfo.getId(), userInfo.getName());
            return ResultDto.buildSuccessMessage("用户出现异常行为,该行为已被记录");
        }

        XMLUtil xmlUtil=new XMLUtil();
        exercise.setContent(xmlUtil.stringToXML_String(studentCode));
        if (exerciseService.updateExercise(exercise) == 1) {
            return ResultDto.buildSuccessMessage("保存成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("保存失败，请尝试重新保存");
        }

    }

    @PostMapping("/getErrorOrder")
    public ResultDto<?> getErrorOrder(Integer eID) {

        Exercise exercise = exerciseService.getExercise(eID);

        Map<String, String> errorOrder = new LinkedHashMap<>();
        if (exercise.getErrorOrder() != null)
            errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);
        return ResultDto.buildSuccessData(errorOrder);
    }

    @PostMapping("/handleErrorOrder")
    public ResultDto<?> handleErrorOrder(String order, String action, Integer eID) {
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        log.info("http-gdb-[{}]：启用或禁用错误数据组",sId);
        Exercise exercise = exerciseService.getExercise(eID);
        Map<String, String> errorOrder = JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class);

        int count = 0;
        for (String od : errorOrder.keySet()) {
            if (errorOrder.get(od).charAt(1) == '1') count++;
        }
        if (count == errorOrder.size() - 1 && action.equals("disable") && exercise.getExerciseStatus() != 2) {
            return ResultDto.buildSimpleErrorMessage("failed");
        }

        if (action.equals("remove") && exercise.getExerciseStatus() != 2) {
            return ResultDto.buildSimpleErrorMessage("failed");
        }
        errorOrder = getCodeServiceFromCache(sId).handleErrorOrder(order, action, errorOrder);
        if (errorOrder.isEmpty()) exercise.setRandom(0);
        exercise.setErrorOrder(JSON.toJSONString(errorOrder));

        exerciseService.saveRandom(exercise);
        return ResultDto.buildSuccessMessage("success");

    }

    @PostMapping("/getPastCode")
    public ResultDto<?> getPastCode(Integer eID, Integer type) {
        //0-首次通过的代码，1-上一次通过的代码
        Exercise exercise = exerciseService.getExercise(eID);

        UserInfo userInfo = GdbApplicationHelper.getCurrentUserInfo();
        if(userInfo.isStudent() && !userInfo.getId().equals(exercise.getSid())) {
            log.info("id为[{}]的用户[{}]异常获取他人代码,请特别留意",userInfo.getId(), userInfo.getName());
            return ResultDto.buildSuccessMessage("用户出现异常行为,该行为已被记录");
        }

        String code = type == 0 ? exercise.getFirstPastCode() : exercise.getLastPastCode();
        if (code != null) {
            try {
                code = XMLUtil.exerciseContent(code);
            } catch (DocumentException e) {
                e.printStackTrace();
            }
        }
        return ResultDto.buildSuccessData(code);
    }

    @PostMapping("/getBreakpoints")
    public ResultDto<?> getBreakpoints(Integer eID) {
        Exercise exercise = exerciseService.getExercise(eID);
        if (exercise.getBreakpoints() != null)
            return ResultDto.buildSuccessData(JSON.parseArray(exercise.getBreakpoints()));
        return ResultDto.buildSimpleErrorMessage("获取失败，请刷新页面");
    }

//    @PostMapping("/interruptCompile")
//    public ResultDto<?> interruptCompile() {
//        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
//        log.info("http-gdb-[{}]：终止编译",sId);
//        getCodeServiceFromCache(sId).interruptCompile();
//        return ResultDto.buildSuccessMessage("终止编译成功！");
//    }
//
//    @PostMapping("/interruptRun")
//    public ResultDto<?> interruptRun() {
//        Long userId = GdbApplicationHelper.getCurrentUserInfo().getId();
//        String sId = DigestUtils.md5Hex(userId.toString());
//        log.info("http-gdb-[{}]：终止运行",sId);
//        getCodeServiceFromCache(sId).interruptRun();
//        return ResultDto.buildSuccessMessage("终止运行成功！");
//    }

    @PostMapping("/exeInput")
    public ResultDto<?> exeInput(ExeInputFormat exeInputFormat) {
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        exeInputFormat.setIsTeacher(GdbApplicationHelper.getCurrentUserInfo().isTeacher());
        log.info("http-gdb-[{}]：程序输入",sId);
        Integer eID = exeInputFormat.getEID();
        Exercise exercise = exerciseService.getExercise(eID);
        String inputStr = exeInputFormat.getInputStr();
        boolean isTeacher = exeInputFormat.getIsTeacher();

        Data data = getCodeServiceFromCache(sId).exeInput(inputStr);
        if (data.isEnd() && !isTeacher) {
            debugService.setRandom(data, exercise);
            debugService.saveRecord(data, exercise);
        }
        Map<String, Object> dtoMap;
        if (data.getStatus().contains("Run")) {
            boolean endedExam = debugService.isEndedExam(exercise);
            debugService.saveRunResult(data, isTeacher, exercise, JSON.toJavaObject(JSON.parseObject(exercise.getErrorOrder()), Map.class), endedExam);
            dtoMap = MapUtil.obj2Map(exercise, "runerrcount", "runrightcount");
            boolean passed = exercise.getFirstPastCode() != null;
            dtoMap.put("passed", passed);
            return ResultDto.buildSuccessData(debugService.wrapData(false, dtoMap, data));
        }
        if (data.isEnd() && !isTeacher) {
            debugService.setRandom(data, exercise);
            debugService.saveRecord(data, exercise);
        }
        dtoMap = new HashMap<>();
        return ResultDto.buildSuccessData(debugService.wrapData(false, dtoMap, data));
    }

    @PostMapping("/interruptInput")
    public ResultDto<?> interruptInput() {
        String sId = DigestUtils.md5Hex(GdbApplicationHelper.getCurrentUserInfo().getId().toString());
        log.info("http-gdb-[{}]：终止程序输入",sId);
        getCodeServiceFromCache(sId).interruptInput();
        return ResultDto.buildSuccessMessage("终止程序输入成功！");
    }

    private CodeService getCodeServiceFromCache(String sId){
        CodeServiceWithCache codeServiceWithCache = SID_CODESERVICE_WITH_CACHE.get(sId);
        if(codeServiceWithCache == null) {
            codeServiceWithCache = new CodeServiceWithCache(new CodeServiceImpl(sId),System.currentTimeMillis());
            SID_CODESERVICE_WITH_CACHE.put(sId,codeServiceWithCache);
        }
        return codeServiceWithCache.getCodeService();
    }
}
