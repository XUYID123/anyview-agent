package com.anyview.exam.controller;


import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.constants.OperateMessage;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.dao.ExamIPMapper;
import com.anyview.exam.dao.ExamStudentIPMapper;
import com.anyview.exam.dto.ExamStudentIp;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.*;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.exam.util.IpUtil;
import com.anyview.exam.websocket.WebsocketServer;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.utils.JwtUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;


@RestController
@RequestMapping("/exam")
@Slf4j
public class ExamPlanController {


    @Resource
    private ExamIPService examIPService;

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private WebsocketController websocketController;

    @Autowired
    private RedisService redisService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private ClassService classService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private ScoreTableService scoreTableService;

    @Autowired
    private CatalogService catalogService;

    private static final Map<Integer, ExamplanEnum.OperationEnum> OPERATE_MAP;

    static {
        OPERATE_MAP = new HashMap<>();
        Arrays.stream(ExamplanEnum.OperationEnum.values()).forEach(item-> OPERATE_MAP.put(item.getValue(), item));
    }

    /**
     * @param epId 测验id
     * @return 测验信息
     */
    @GetMapping("/list/{epId}")
    @ExamControllerLog(description = "根据测验id查询测验信息")
    public ResultDto<?> findById(@PathVariable("epId") Long epId) {
        ExamPlan examPlan = examPlanService.findDetailedExamByEpId(epId);
        Map<String, Object> res = new HashMap<>(4);
        //班级
        List<ClassEntity> classEntityList = classService.findByExamPlanId(epId);

        //课程
        Map<String, Object> course = new HashMap<>(2);
        course.put("id", examPlan.getCourseId());
        course.put("name", examPlan.getCourseName());

        //测验题目表
        Map<String, Object> scheme = new HashMap<>(2);
        scheme.put("id", examPlan.getVId());
        scheme.put("name", examPlan.getSchemeName());

        res.put("examPlan", examPlan);
        res.put("course", course);
        res.put("class",classEntityList);
        res.put("scheme", scheme);
        return ResultDto.buildSuccessData(res);
    }

    /**
     * @param pageable 分页数据
     * @return 测验信息
     */
    @GetMapping("/list")
    @ExamControllerLog(description = "分页查询测验信息")
    public ResultDto<AnyviewPageInfo<ExamPlan>> list(AnyviewPageable pageable,
                                                     @RequestParam(value ="epName", required = false) String epName,
                                                     @RequestHeader("token") String token,
                                                     @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                                     @RequestParam(value = "sortRule", required = false) String sortRule,
                                                     @RequestParam(value = "courseId", required = false) Integer courseId,
                                                     @RequestParam(value = "term", required = false) String term,
                                                     @RequestParam(value = "status", required = false) Integer status,
                                                     @RequestParam(value = "classIds", required = false) List<Integer> classIds) {
        Map<String, Object> map = new HashMap<>(9);
        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("epName", epName);
        map.put("courseId", courseId);
        if(term == null || "".equals(term)){
            map.put("term", AnyviewSystemUtil.getThisTerm());
        }

        if ("所有学期".equals(term)){
            map.put("term", null);
        } else {
            map.put("term", term);
        }
        map.put("status", status);
        map.put("classIds", classIds);
        UserInfo user = JwtUtil.getCurrentUser(token);
        //教师只能看自己的，管理员能看本校的
        if(EnumConstants.authorityEnum.teacher.getValue().equals(user.getRoleId())) {
            map.put("createPersonRoleId", user.getRoleId());
            map.put("createPersonId", user.getId());
        }
        map.put("schoolId", user.getSchoolId());
        pageable.setParams(map);
        AnyviewPageInfo<ExamPlan> examPlanAnyviewPageInfo = new AnyviewPageInfo<>(examPlanService.findByPage(pageable).getList());
        return ResultDto.buildSuccessData(examPlanAnyviewPageInfo);
    }



    /**
     * @param courseId 课程id
     * @param classId 班级id
     * @return 批改下拉框
     */
    @GetMapping("/selectList")
    @ExamControllerLog(description = "测验批改下拉框数据获取")
    public ResultDto<List<ExamPlan>> list(@RequestParam Long courseId, @RequestParam Long classId) {
        return ResultDto.buildSuccessData(examPlanService.findHistoryByClassIdAndCourseId(classId, courseId));
    }

    /**
     * @param epIds 测验id数组
     * @return resultDto
     */
    @DeleteMapping("/operate")
    @ExamControllerLog(description = "根据id批量删除测验")
    public ResultDto<?> delete(@RequestParam("epIds") Long[] epIds) {
        return examPlanService.deleteAll(epIds) > 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * @param examPlan 测验
     * @param classIds 班级id数组
     * @param token    token
     * @return resultDto
     */
    @PutMapping("/operate")
    @ExamControllerLog(description = "修改测验信息")
    public ResultDto<?> update(ExamPlan examPlan, Long[] classIds, @RequestHeader("token") String token, Integer time) {

        UserInfo user = JwtUtil.getCurrentUser(token);
        Long result = 0L;
        if(examPlan.getOperation() == null) {
            //更新测验信息
            examPlan.setUpdatePersonId(user.getId());
            examPlan.setUpdatePersonRoleId(user.getRoleId());
            result = examPlanService.update(examPlan, classIds);
        } else {
            //更新测验状态
            ExamSocketMsg<List<ExamPlan>> examSocketMsg = null;
            List<ExamPlan> content = new ArrayList<>(1);
            Integer operation = examPlan.getOperation();
            examPlan = examPlanService.findDetailedExamByEpId(examPlan.getEpId());
            examPlan.setOperation(operation);
            examPlan.setUpdatePersonId(user.getId());
            examPlan.setUpdatePersonRoleId(user.getRoleId());
            content.add(examPlan);
            ExamplanEnum.OperationEnum operationEnum = OPERATE_MAP.get(operation);
            Long startTimeStamp;
            switch (operationEnum) {
                case prepared:
                    examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.prepare.getValue());
                    startTimeStamp = System.currentTimeMillis() + (time == null ? 0 : time) * 60 * 1000;
                    if(examPlanService.isConflicted(examPlan.getEpId(),startTimeStamp,
                            startTimeStamp+examPlan.getDuration()*60*1000,
                            classIds)){
                        return ResultDto.buildSimpleErrorMessage("有的班级在该测验所设定的时间已经存在测验，请重新设定测验准备时间时间");
                    }
                    examPlan.setStartTime(new Date(startTimeStamp));
                    examPlan.setPreparedStartTime(new Date());
                    examPlan.setDoneTime(0);
                    result = examPlanService.update(examPlan);
                    examSocketMsg = ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.prepareExam.getType(), content);
                    break;
                case start:
                    startTimeStamp = System.currentTimeMillis();
                    if(examPlanService.isConflicted(examPlan.getEpId(),startTimeStamp,
                            startTimeStamp+examPlan.getDuration()*60*1000,
                            classIds)){
                        return ResultDto.buildSimpleErrorMessage("有的班级在该时间已经存在测验，请在合适的时候开始测验");
                    }
                    examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.starting.getValue());
                    examPlan.setDoneTime(0);
                    examPlan.setStartTime(new Date(startTimeStamp));
                    result = examPlanService.update(examPlan);
                    examSocketMsg = ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.startExam.getType(), content);
                    break;
                case delayed:
                    Integer duration=examPlan.getDuration() + (time == null ? 0 : time);
                    startTimeStamp=examPlan.getStartTime().getTime();
                    if(examPlanService.isConflicted(examPlan.getEpId(),startTimeStamp,
                            startTimeStamp+duration*60*1000,
                            classIds)){
                        return ResultDto.buildSimpleErrorMessage("有的班级在该测验所设定延时的时间已经存在测验，请重新设定测验的延时时间并保存");
                    }
                    examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.starting.getValue());
                    examPlan.setDuration(duration);
                    result = examPlanService.update(examPlan);
                    examSocketMsg = ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.delayExam.getType(), content);
                    break;
                case end:
                    examPlan.setExamStatus(ExamplanEnum.ExamStatusEnum.end.getValue());
                    result = examPlanService.update(examPlan);
                    examSocketMsg = ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.endExam.getType(), content);
                    // DONE: 解决缺考者无scoreTable的问题
                    scoreTableService.afterExamAddScoreTable(examPlan);
                    break;
                default:
                    //……
            }
            if (result > 0) {
                //更新redis
                redisService.setExamPlan(examSocketMsg.getContent().get(0), examPlanService.findClassIdsByEpId(examPlan.getEpId()));
                //推送给学生
                websocketController.sendExamMsgToStudent(examSocketMsg);
            }
        }
        return result > 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }


    /**
     * @param examPlan 测验
     * @return resultDto
     */
    @PostMapping("/operate")
    @ExamControllerLog(description = "添加测验编排")
    public ResultDto<?> insert(ExamPlan examPlan, Long[] classIds, @RequestHeader("token") String token) {
        if(examPlan.isAutoStart()
                && examPlanService.isConflicted(0L, examPlan.getStartTime().getTime(),
                examPlan.getStartTime().getTime()+examPlan.getDuration()*60*1000,
                classIds)){
            return ResultDto.buildSimpleErrorMessage("有的班级在该测验所设定的时间已经存在测验，请重新设定测验时间并添加测验");
        }

        UserInfo user = JwtUtil.getCurrentUser(token);
        Date currentTime = new Date();

        examPlan.setUpdateDate(currentTime);
        examPlan.setUpdatePersonId(user.getId());
        examPlan.setUpdatePersonRoleId(user.getRoleId());
        examPlan.setCreateDate(currentTime);
        examPlan.setCreatePersonId(user.getId());
        examPlan.setCreatePersonRoleId(user.getRoleId());

        return examPlanService.insert(examPlan, classIds) > 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }


    /**
     * @param epName 测验编排名
     * @param epId   测验id
     * @param token  token
     * @return 是否存在
     */
    @GetMapping(value = "/checkExamName")
    @ExamControllerLog(description = "检查考试名称是否存在")
    public ResultDto<Boolean> checkExamName(@RequestParam String epName, Long epId, @RequestHeader("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Map<String, Object> params = new HashMap<>();
        params.put("epName",epName);
        params.put("createPersonRoleId", currentUser.getRoleId());
        params.put("createPersonId",currentUser.getId());
        ExamPlan examPlan = examPlanService.find(params);
        return ResultDto.buildSuccessData(examPlan != null && !Objects.equals(examPlan.getEpId(), epId));
    }


    /**
     * @param epId 测验id
     * @return resultDto
     */
    @GetMapping("/examStatus/{epId}")
    @ExamControllerLog(description = "查看测验状态")
    public ResultDto<?> examStatus(@PathVariable("epId") Long epId) {
        Map<String,Object> map = new HashMap<>();
        ExamPlan examPlan = examPlanService.find(epId);

        List<WorktableQuestion> questionList = questionService.findByWorkingTableVid(examPlan.getVId());
        Map<Long, WorktableQuestion> worktableQuestionMap = questionList.stream().collect(Collectors.toMap(WorktableQuestion::getPId, WorktableQuestion -> WorktableQuestion));

        int questionNum = questionList.size();
        //对应题目完成的学生数
        int[] completedStudentNum = new int[questionNum];
        List<Long> classIdsByEpId = examPlanService.findClassIdsByEpId(epId);

        //参数集，用于查出学生做题数据
        Map<String, Object> params = new HashMap<>(1);
        params.put("vid", examPlan.getVId());

        //一次性查出当前测验题目表所有班级的所有学生答案，减少sql次数
        List<Exercise> exerciseList = exerciseService.findList(params);
        //按学生分组
        Map<Long, List<Exercise>> classExerciseMap = exerciseList.stream().collect(Collectors.groupingBy(Exercise::getSid));

        //存储测验相关所有学生
        List<StudentExercise> studentExerciseList = new ArrayList<>();
        //按班级为单位遍历





        classIdsByEpId.forEach(classId->{
            List<StudentExercise> studentExercisesByClassId = studentService.findStudentExercisesByClassId(classId, examPlan.getVId());
            List<Long> sidList = studentExercisesByClassId.stream().map(StudentExercise::getId).collect(Collectors.toList());

            List<ExamIP> examIPS = examIPService.selectInSids(sidList);

            for(int index = 0; index < questionNum; index++) {
                for (StudentExercise student: studentExercisesByClassId) {


                    //String ipAddress = studentService.getIpAddressById(student.getId());
                    //student.setIpAddress(ipAddress);
                    Optional<ExamIP> first = examIPS.stream().filter(exam -> exam.getSid().equals(student.getId()) &&
                            exam.getExamId().equals(epId)).findFirst();

                    student.setIpAddress( first.isPresent()?first.get().getExamIP():null);

                    if (student.getExerciseStatus() == null) {
                        student.setExerciseStatus(new Integer[questionNum]);
                        student.setExerciseId(new Long[questionNum]);
                    }
                    List<Exercise> exercises = classExerciseMap.getOrDefault(student.getId(), Collections.emptyList());
                    if(exercises == null || exercises.size() == 0){
                        student.getExerciseId()[index] = questionList.get(index).getPId();
                        student.getExerciseStatus()[index] = ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue();
                    } else {
                        for(Exercise exercise: exercises) {
                            if(questionList.get(index).getPId().equals(exercise.getPid())) {
                                student.getExerciseId()[index] = exercise.getEid();
                                student.getExerciseStatus()[index] = exercise.getExerciseStatus();
                                if(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(exercise.getExerciseStatus())) {
                                    // 对应题目的学生完成数加一
                                    completedStudentNum[index]++;
                                    student.setCompletedNum(1+student.getCompletedNum());
                                    // 增加该学生获得分数
                                    student.setTotalScore(student.getTotalScore()+
                                            (exercise.getScore()>0?exercise.getScore():questionList.get(index).getScore()));
                                }
                                // 统计每道题目的做题情况
                                questionList.get(index).countData(exercise);
                            }
                        }
                    }

                }
            }
            studentExerciseList.addAll(studentExercisesByClassId);
        });
        map.put("examPlan", examPlan);
        //计算平均值
        questionList.forEach(e -> {
            e.countAvg(studentExerciseList.size());
            // 保留两位小数
            e.setCmpRightAvg(BigDecimal.valueOf(e.getCmpRightAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
            e.setCmpErrorAvg(BigDecimal.valueOf(e.getCmpErrorAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
            e.setRunRightAvg(BigDecimal.valueOf(e.getRunRightAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
            e.setRunErrorAvg(BigDecimal.valueOf(e.getRunErrorAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
        });
        map.put("questionList",questionList);
        map.put("completedStudentNum", completedStudentNum);
        map.put("studentExerciseList", studentExerciseList);
        //服务器当前时间，用户教师页面倒计时显示计算
        map.put("currentTime",new Date());
        return ResultDto.buildSuccessData(map);
    }

    @GetMapping("/getHistoryExam")
    @ExamControllerLog(description = "获取历史测验")
    public ResultDto<?> getHistoryExam(String timestamp){
        List<ExamPlan> examPlanList = examPlanService.getHistoryExamPlanBySid(ExamApplicationHelper.getCurrentUserInfo().getId());
        return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.getHistoryExamRes.getType(),examPlanList,timestamp));
    }

    @GetMapping("/getExamPlan")
    @ExamControllerLog(description = "获取当前测验数据")
    public ResultDto<?> getExamPlan(String timestamp){
        List<ExamPlan> currentExamPlans = new ArrayList<>();
        //解决存在多班级情况
        studentService.findClassBySid(ExamApplicationHelper.getCurrentUserInfo().getId()).forEach(classId -> {
            ExamPlan examPlan = redisService.getExamPlan(classId);
            if (examPlan != null) {
                //当前学生对应这场测验的班级id
                examPlan.setClassId(classId);
                currentExamPlans.add(examPlan);
            }
        });
        if (currentExamPlans.size()==0){
            return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.noUsedableExamRes.getType(),timestamp));
        }
        return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(examPlanService.getCurrentExamStatus(currentExamPlans.get(0).getExamStatus()),currentExamPlans,timestamp));
    }

    @PostMapping("/getOneScheme")
    @ExamControllerLog(description = "获取一个测验作业表")
    public ResultDto<?> getOneScheme(String examReInfoJsonStr,String timestamp){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        ExamReInfo examReInfo = JSONObject.parseObject(examReInfoJsonStr, ExamReInfo.class);
        Scheme scheme = schemeService.findAndCatalog(examReInfo.getVId(), user.getId(), examReInfo.getClassId());
        ScoreTable scoreTable = scoreTableService.findBySVC(user.getId(), examReInfo.getVId(), examReInfo.getClassId());
        // 初次生成
        if(scoreTable == null){
            scoreTableService.createScoreTable(user.getId(), examReInfo.getVId(), examReInfo.getClassId());
            scoreTable = scoreTableService.findBySVC(user.getId(), examReInfo.getVId(), examReInfo.getClassId());
            // 缺考 >> 进行中
            StudentExamStatus studentExamStatus = new StudentExamStatus(scoreTable.getSid(),
                    EnumConstants.authorityEnum.student.getValue(),
                    ExamplanEnum.ExamSocketMsgType.examStatusChange.getType(),
                    ExamplanEnum.StudentExamStatusEnum.starting.getValue());
            examPlanService.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(), studentExamStatus, null);
        }
        // 冗余
        if(scoreTable.getIsCommitted() == null){
            scoreTable.setIsCommitted(0);
        }
        return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.getOneSchemeRes.getType(),scheme,timestamp));
    }

    @PostMapping("/submitExam")
    @ExamControllerLog(description = "提交测验")
    public ResultDto<?> submitExam(String examReInfoJsonStr,String timestamp){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        ExamReInfo examReInfo = JSONObject.parseObject(examReInfoJsonStr, ExamReInfo.class);
        //判断当前测验状态是否可交卷
        ExamPlan examPlan = examPlanService.findByClassIdAndVID(examReInfo.getVId(), examReInfo.getClassId());
        if(examPlan.isNoStartStatus() || examPlan.isPrepareStatus()) {
            return ResultDto.buildSimpleErrorMessage("当前测验未开始，不可以交卷");
        }
        //保存成绩表
        ScoreTable scoreTable = scoreTableService.findBySVC(user.getId(), examReInfo.getVId(), examPlan.getClassId());
        scoreTable.setIsCommitted(1);
        if(scoreTableService.update(scoreTable) > 0) {
            return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.submitSuccessRes.getType(), timestamp));
        }
        return ResultDto.buildSimpleErrorMessage("交卷失败，请联系管理员或者教师");
    }

    @PostMapping("/checkIfSubmited")
    @ExamControllerLog(description = "检查测验是否已提交")
    public ResultDto<?> checkIfSubmited(String examReInfoJsonStr,String timestamp){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        ExamReInfo examReInfo = JSONObject.parseObject(examReInfoJsonStr, ExamReInfo.class);
        ScoreTable scoreTable = scoreTableService.findBySVC(user.getId(), examReInfo.getVId(), examReInfo.getClassId());
        // 未交卷
        if(scoreTable == null){
            return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), timestamp));
        }
        // 冗余
        if(scoreTable.getIsCommitted() == null){
            scoreTable.setIsCommitted(0);
        }
        if (scoreTable.getIsCommitted() == 0) {
            return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), timestamp));
        } else {
            return ResultDto.buildSuccessData(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.submitedRes.getType(), timestamp));
        }
    }

    /**
     * @param schemeId 题目表id
     * @param classId  班级id
     * @param token    token
     * @return resultDto
     */
    @GetMapping("/isAllPassed")
    @ExamControllerLog(description = "检查学生题目是否都已经完成")
    public ResultDto<?> isAllPassed(Long schemeId, Long classId, @RequestHeader("token") String token) {
        Long sId = JwtUtil.getCurrentUser(token).getId();
        List<CatalogInfo> catalogInfos = catalogService.getCatalogs(schemeId, sId, classId);
        return ResultDto.buildSuccessData(catalogInfos.stream().noneMatch(catalogInfo -> catalogInfo.getExerciseStatus() != 2));
    }

    /**
     * @return resultDto
     */
    @GetMapping("/getTime")
    @ExamControllerLog(description = "获取服务器时间")
    public ResultDto<?> getBackendTime(){
        return ResultDto.buildSuccessData(new Date());
    }

    @GetMapping("/count/student")
    public ResultDto<?> countStudent() {
        return ResultDto.buildSuccessData(WebsocketServer.countUser(EnumConstants.authorityEnum.student.getValue()));
    }

    @GetMapping("/count")
    public ResultDto<?> count() {
        return ResultDto.buildSuccessData(WebsocketServer.count());
    }


    @Resource
    private ExamStudentIPService examStudentIPService;

    @PostMapping("/saveExamStudentIP")
    @ExamControllerLog(description = "保存学生测验时期的ip地址")
    public ResultDto saveExamStudentIP(@RequestParam("examId")long epId,HttpServletRequest request ){
        UserInfo userInfo = CurrentUserInfo.get();
        if (userInfo.isStudent()) {
            String ipAddress = IpUtil.getIpAddress(request);
            Long id = userInfo.getId();
            ExamStudentIp examStudentIp = new ExamStudentIp(null,id,epId,ipAddress);

            if (redisService.get(epId+"_"+id)!=null){
                return ResultDto.buildSuccessData("ip地址已保存");
            }
            boolean exists = examStudentIPService.exists(examStudentIp);
            if (exists) examStudentIPService.update(examStudentIp);
            else {
                 examStudentIPService.insert(examStudentIp);
                 redisService.setIfAbsent(epId+"_"+id,examStudentIp,60*20); //20分钟
            }
            return ResultDto.buildSuccessData("保存成功");
        }else {
            return ResultDto.buildSimpleErrorMessage("该用户不是学生");
        }
    }


    @GetMapping("/getExamStudentIP")
    @ExamControllerLog(description = "获取对应测验的学生ip")
    public ResultDto getExamStudentIP(@RequestParam("examId") Long epId){
        return ResultDto.buildSuccessData(examStudentIPService.getExamStudentIPByEpId(epId));
    }



    @PostMapping("/saveExamIP")
    public ResultDto saveExamIP(@RequestBody ExamIP examIP, HttpServletRequest request ){
        examIP.setExamIP(IpUtil.getIpAddress(request));
        return ResultDto.buildSuccessData(examIPService.saveOrUpdate(examIP)) ;
    }




}
