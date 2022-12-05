package com.anyview.exam.handler;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.EventEnum;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exam.annotation.ExamType;
import com.anyview.exam.constants.RedisConstants;
import com.anyview.exam.controller.WebsocketController;
import com.anyview.exam.dao.DelayEventDao;
import com.anyview.exam.dao.EventTimeCheckDao;
import com.anyview.exam.service.*;
import com.anyview.exam.util.RedisUtil;
import com.anyview.exam.websocket.WebsocketServer;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.lettuce.core.RedisException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author junfu
 * @date 2021/10/29 19:17
 */
@Transactional
@Component
@Slf4j
public class ExamWebSocketMessageHandler {

    @Resource
    private CatalogService catalogService;

    @Autowired
    private RedisService redisService;

    @Autowired
    private ScoreTableService scoreTableService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private WebsocketController websocketController;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private ManagerService managerService;

    @Resource
    private DelayEventDao delayEventDao;

    @Resource
    private EventTimeCheckDao eventTimeCheckDao;

    @ExamType(type = 117)
    public void heartBeat(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        websocketServer.
                sendObjectMessage(ExamSocketMsg.
                        getInstance(ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType(),
                                examSocketMsg.getTimestamp()));
    }

    @ExamType(type = 215)
    public void getHistoryExam(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        List<ExamPlan> examPlanList = examPlanService.getHistoryExamPlanBySid(websocketServer.getUserId());
        websocketServer.sendObjectMessage(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.getHistoryExamRes.getType(),
                        examPlanList, examSocketMsg.getTimestamp()));
    }

    @ExamType(type = 206)
    public void getExamPlan(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        List<ExamPlan> currentExamPlans = new ArrayList<>();
        //解决存在多班级情况
        studentService.findClassBySid(websocketServer.getUserId()).forEach(classId -> {
            ExamPlan examPlan = (ExamPlan) RedisUtil.get(ExamplanEnum.EXAMPLAN_REDIS_PRE + classId);
            if (examPlan != null) {
                //当前学生对应这场测验的班级id
                examPlan.setClassId(classId);
                currentExamPlans.add(examPlan);
            }
        });
        if (currentExamPlans.size() == 0) {
            websocketServer.sendObjectMessage(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.noUsedableExamRes.getType(), examSocketMsg.getTimestamp()));
        } else {
            Integer type = null;
            switch (currentExamPlans.get(0).getExamStatus()) {
                case 1:
                    type = ExamplanEnum.ExamSocketMsgType.prepareExam.getType();
                    break;
                //进行中
                case 0:
                    type = ExamplanEnum.ExamSocketMsgType.startExam.getType();
                    break;
                //已结束
                case 3:
                    type = ExamplanEnum.ExamSocketMsgType.endExam.getType();
                    break;
                default:
            }
            websocketServer.sendObjectMessage(ExamSocketMsg.getInstance(type, currentExamPlans, examSocketMsg.getTimestamp()));

        }
    }

    @ExamType(type = 207)
    public void getOneScheme(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        long startTime = System.currentTimeMillis();
        ExamReInfo examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
        Scheme scheme = schemeService.findAndCatalog(examReInfo.getVId(), websocketServer.getUserId(), examReInfo.getClassId());
        ScoreTable scoreTable = scoreTableService.findBySVC(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId());
        // 初次生成
        if (scoreTable == null) {
            scoreTableService.createScoreTable(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId());
            scoreTable = scoreTableService.findBySVC(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId());
            // 缺考 >> 进行中
            StudentExamStatus studentExamStatus = new StudentExamStatus(scoreTable.getSid(),
                    EnumConstants.authorityEnum.student.getValue(),
                    ExamplanEnum.ExamSocketMsgType.examStatusChange.getType(),
                    ExamplanEnum.StudentExamStatusEnum.starting.getValue());
            examPlanService.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(), studentExamStatus, null);
        }
        // 冗余
        if (scoreTable.getIsCommitted() == null) {
            scoreTable.setIsCommitted(0);
        }
        websocketServer.sendObjectMessage(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.getOneSchemeRes.getType(), scheme, examSocketMsg.getTimestamp()));
        log.info("总共花了{}毫秒初始化一个学生的信息", System.currentTimeMillis() - startTime);
    }

    @ExamType(type = 208)
    public void submitExam(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        ExamReInfo examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
        //判断当前测验状态是否可交卷
        ExamPlan examPlan = examPlanService.findByClassIdAndVID(examReInfo.getVId(), examReInfo.getClassId());
        if (examPlan.isNoStartStatus() || examPlan.isPrepareStatus()) {
            websocketServer.sendObjectMessage(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitFailRes.getType(), examSocketMsg.getTimestamp()));
            return;
        }
        // 没初始化分数表, 用于判断缺考状态不能直接>>提交
        ScoreTable scoreTable = scoreTableService.findBySVC(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId());
        if (scoreTable == null) {
            websocketServer.sendObjectMessage(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitFailRes.getType(), examSocketMsg.getTimestamp()));
            return;
        }
        // 将学生状态改为已交卷状态
        List<CatalogInfo> catalogInfos = catalogService.getCatalogs(examReInfo.getVId(), websocketServer.getUserId(), examReInfo.getClassId());
        if (catalogInfos.stream().noneMatch(catalogInfo -> ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(catalogInfo.getExerciseStatus()))) {
            // 全部完成，说明算是提前交卷
            scoreTable.setIsCommitted(1);
        } else {
            scoreTable.setIsCommitted(2);
        }
        if (scoreTableService.update(scoreTable) > 0) {
            // 发送给教师/管理员前端 学生状态-进行中>>已提交
            StudentExamStatus studentExamStatus = new StudentExamStatus(scoreTable.getSid(),
                    EnumConstants.authorityEnum.student.getValue(),
                    ExamplanEnum.ExamSocketMsgType.examStatusChange.getType(),
                    ExamplanEnum.StudentExamStatusEnum.submit.getValue());
            examPlanService.sendStudentExamStatus(examReInfo.getVId(), examReInfo.getClassId(), studentExamStatus, null);
            websocketServer.sendObjectMessage(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.submitSuccessRes.getType(), examSocketMsg.getTimestamp()));
        }
    }

    @ExamType(type = 217)
    public void ifSubmited(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        ExamReInfo examReInfo = JSONObject.parseObject(examSocketMsg.getContent().toString(), ExamReInfo.class);
        ScoreTable scoreTable = scoreTableService.findBySVC(websocketServer.getUserId(), examReInfo.getVId(), examReInfo.getClassId());
        // 直接缺考状态
        if (scoreTable == null) {
            websocketServer.sendObjectMessage(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), examSocketMsg.getTimestamp()));
            return;
        }
        // 未交卷
        if (scoreTable.getIsCommitted() == 0) {
            websocketServer.sendObjectMessage(ExamSocketMsg.
                    getInstance(ExamplanEnum.ExamSocketMsgType.unSubmitRes.getType(), examSocketMsg.getTimestamp()));
            return;
        }
        websocketServer.sendObjectMessage(ExamSocketMsg.
                getInstance(ExamplanEnum.ExamSocketMsgType.submitedRes.getType(), examSocketMsg.getTimestamp()));
    }

    /**
     * 返回学生状态
     *
     * @param examSocketMsg   测验socket信息
     * @param websocketServer websocketServer
     */
    @ExamType(type = 300)
    public void studentStatus(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        ExamRedisMsg<StudentStatus> examRedisMsg = new ExamRedisMsg<>();
        Set<Long> teacherIds = new HashSet<>();
        Set<Long> adminIds = new HashSet<>();
        StudentStatus studentStatus = new StudentStatus(websocketServer.getUserId(),
                websocketServer.getRoleId(), examSocketMsg.getType());
        examRedisMsg.setContent(studentStatus);

        checkOnLineTime(examSocketMsg, websocketServer);
        Student student = studentService.find(websocketServer.getUserId());
        // 修改数据库状态
        if (ExamplanEnum.ExamSocketMsgType.studentOnLine.getType().equals(examSocketMsg.getType())) {
            student.setLoginStatus(1);
            studentStatus.setOnLineIp(student.getLastLoginIp());
            studentStatus.setLastLoginDate(student.getLastLoginDate());
        } else if (ExamplanEnum.ExamSocketMsgType.studentOffLine.getType().equals(examSocketMsg.getType())) {
            student.setLoginStatus(0);
            studentStatus.setOnLineTime(student.getOnlineTime());
            checkQuestionTime(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.checkQuestionTime.getType()), websocketServer);
        }
        studentService.update(student);

        // 查找上级的教师和管理员
        studentService.findClassBySid(websocketServer.getUserId()).forEach(classId -> {
            teacherIds.addAll(teacherService.findByClassId(classId));
            adminIds.addAll(managerService.findByClassId(classId));
            List<ExamPlan> examPlans = examPlanService.findNowByClassId(classId);
            List<ExamPlan> examPlanList = examPlans.stream().filter(e -> e.getExamStatus().equals(0)).collect(Collectors.toList());
            // 判断是否是测验中
            // TODO: 只能保证一个学生当前只有一场测验的情况
            if (examPlanList.size() == 1) {
                ExamPlan examPlan = examPlanList.get(0);
                ScoreTable scoreTable = scoreTableService.findBySVC(student.getId(), examPlan.getVId(), classId);
                StudentExamStatus studentExamStatus = new StudentExamStatus(student.getId(),
                        EnumConstants.authorityEnum.student.getValue(),
                        ExamplanEnum.ExamSocketMsgType.examStatusChange.getType());
                // 学生测验状态改变: 离线 >> 缺考, 离线 >> 进行中
                if (ExamplanEnum.ExamSocketMsgType.studentOnLine.getType().equals(examSocketMsg.getType())) {
                    if (scoreTable == null) {
                        studentExamStatus.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.absent.getValue());
                        // 防止脏数据
                    } else if (scoreTable.getIsCommitted() == null) {
                        scoreTable.setIsCommitted(0);
                        studentExamStatus.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.starting.getValue());
                    } else if (scoreTable.getIsCommitted() == 0) {
                        studentExamStatus.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.starting.getValue());
                    }
                    if (EnumConstants.authorityEnum.teacher.getValue().equals(examPlan.getCreatePersonRoleId())) {
                        examPlanService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, examPlan.getCreatePersonId());
                    } else {
                        examPlanService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, null);
                    }
                } else if (ExamplanEnum.ExamSocketMsgType.studentOffLine.getType().equals(examSocketMsg.getType())) {
                    // 学生测验状态改变:进行中、缺考 >> 离线
                    if (scoreTable == null || scoreTable.getIsCommitted() == 0) {
                        studentExamStatus.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.offLine.getValue());
                        if (EnumConstants.authorityEnum.teacher.getValue().equals(examPlan.getCreatePersonRoleId())) {
                            examPlanService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, examPlan.getCreatePersonId());
                        } else {
                            examPlanService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, null);
                        }
                    }
                }
            }
        });
        Set<Long> superAdminIds = new HashSet<>(managerService.findAllSuperAdminIds());

        if (teacherIds.size() != 0) {
            // 向教师发信息
            teacherIds.forEach(e -> {
                examRedisMsg.setUserId(e);
                examRedisMsg.setRoleId(EnumConstants.authorityEnum.teacher.getValue());
                websocketController.sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
            });
        }

        if (adminIds.size() != 0) {
            // 向管理员发送消息
            adminIds.forEach(e -> {
                examRedisMsg.setUserId(e);
                examRedisMsg.setRoleId(EnumConstants.authorityEnum.schoolManager.getValue());
                websocketController.sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
            });
        }

        if (superAdminIds.size() != 0) {
            // 向超管发送消息
            superAdminIds.forEach(e -> {
                examRedisMsg.setUserId(e);
                examRedisMsg.setRoleId(EnumConstants.authorityEnum.superManager.getValue());
                websocketController.sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
            });
        }
    }

    /**
     * 在线时长计时、包括开始计时和结束计时
     * 计划使用redis存储登录时长的时间戳，在退出登陆时计时并累加，配合楼上300
     *
     * @param examSocketMsg   暂时无用
     * @param websocketServer 包含用户id roleId session
     */
    @ExamType(type = 400)
    public void checkOnLineTime(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        Student student = studentService.find(websocketServer.getUserId());
        String memberKey = websocketServer.getRoleId() + "-" + websocketServer.getUserId();
        // 上线计时
        if (ExamplanEnum.ExamSocketMsgType.studentOnLine.getType().equals(examSocketMsg.getType())) {
            student.setLastLoginDate(new Date());
            long now = System.currentTimeMillis();
            eventTimeCheckDao.insert(new EventTimeCheck(null
                    , memberKey, Long.valueOf(now).toString(), EventEnum.CheckEventEnum.online.getValue()));
            delayEventDao.insert(new DelayEvent(null
                    , now + RedisConstants.TOKEN_LIVE_TIME
                    , EventEnum.DelayEventEnum.onlineTimeCheck.getValue(), memberKey));
            try {
                RedisUtil.hset(RedisConstants.ONLINE_TIME_CHECK, memberKey, now);
                RedisUtil.zSet(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK, memberKey, now + RedisConstants.TOKEN_LIVE_TIME);
            } catch (RedisException e) {
                e.printStackTrace();
            }
        } else if (ExamplanEnum.ExamSocketMsgType.studentOffLine.getType().equals(examSocketMsg.getType())) {
            Object startTimeObj = null;
            // 开始时间
            try {
                startTimeObj = RedisUtil.hget(RedisConstants.ONLINE_TIME_CHECK, memberKey);
            } catch (RedisException e) {
                e.printStackTrace();
            }
            // 缓存失效
            if (startTimeObj == null) {
                EventTimeCheck eventTimeCheck = eventTimeCheckDao.selectOne(new QueryWrapper<EventTimeCheck>()
                        .eq("member", memberKey)
                        .eq("type", EventEnum.CheckEventEnum.online.getValue())
                        .last("limit 1"));
                if (eventTimeCheck != null) {
                    startTimeObj = eventTimeCheck.getEvent();
                }
            }
            if (startTimeObj != null) {
                Long startTime = (Long) startTimeObj;
                // 计时结束时间戳
                Long currentTime = System.currentTimeMillis();
                // 结束时间
                Long accuTime = (currentTime - startTime) / 1000;
                student.setOnlineTime(student.getOnlineTime() + accuTime.intValue());
                eventTimeCheckDao.delete(new QueryWrapper<EventTimeCheck>()
                        .eq("member", memberKey)
                        .eq("type", EventEnum.CheckEventEnum.online.getValue()));
                delayEventDao.delete(new QueryWrapper<DelayEvent>()
                        .eq("member", memberKey)
                        .eq("type", EventEnum.DelayEventEnum.onlineTimeCheck.getValue()));
                try {
                    RedisUtil.hdel(RedisConstants.ONLINE_TIME_CHECK, memberKey);
                    RedisUtil.zSetRemove(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK, memberKey);
                } catch (RedisException e) {
                    e.printStackTrace();
                }
                log.info("学生:{}下线，本次在线时长共计:{}s", websocketServer.getUserId(), accuTime);
            }
        }
        studentService.update(student);
    }

    /**
     * 在线时长计时、包括开始计时和结束计时
     * 计划每点击题目/切换题目发送一次，获取时间戳存入redis中
     * 二次点击（切换题目）或学生下线(配合楼上300)时（websocket断开）结束计时，并累加
     * 如果是切换题目，则再次开始计时，否则仅仅结束计时
     *
     * @param examSocketMsg   包含了题目id
     * @param websocketServer 包含用户id roleId session
     */
    @ExamType(type = 401)
    public void checkQuestionTime(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        String memberKey = websocketServer.getRoleId() + "-" + websocketServer.getUserId();
        // 防止请求发送过快
        // loop
        try {
            while (!redisService.setIfAbsent(RedisConstants.QUESTION_TIME_CHECK_LOCK_KEY + websocketServer.getUserId(),
                    RedisConstants.LOCK_KEY_VALUE, RedisConstants.LOCK_KEY_TIME)) {
            }
        } catch (RedisException e) {
            e.printStackTrace();
        }

        String value = "";
        // 结束当前计时并累加
        try {
            value = (String) RedisUtil.hget(RedisConstants.QUESTION_TIME_CHECK, memberKey);
        } catch (RedisException e) {
            e.printStackTrace();
        }
        if (!StringUtils.hasLength(value)) {
            EventTimeCheck member = eventTimeCheckDao.selectOne(new QueryWrapper<EventTimeCheck>()
                    .eq("member", memberKey)
                    .eq("type", EventEnum.CheckEventEnum.question.getValue())
                    .last("limit 1"));
            if (member != null) {
                value = member.getEvent();
            }
        }
        try {
            // 删除锁避免冗余
            redisService.delete(RedisConstants.QUESTION_TIME_CHECK_LOCK_KEY + websocketServer.getUserId());
        } catch (RedisException e) {
            e.printStackTrace();
        }

        if (StringUtils.hasLength(value)) {
            String[] split = StringUtils.split(value, "-");
            if (split != null && split.length == 2) {
                // 计时开始时间戳
                String startTimeString = split[0];
                // 学生答案id
                String exerciseId = split[1];
                Exercise exercise = exerciseService.findForChangeTime(Integer.valueOf(exerciseId).longValue());
                if (exercise != null) {
                    // 计时结束时间戳
                    Long currentTime = System.currentTimeMillis();
                    // 开始时间
                    Long startTime = Long.parseLong(startTimeString);
                    // 用时
                    Long accuTime = (currentTime - startTime) / 1000;
                    exercise.setAccumTime(exercise.getAccumTime() + accuTime);
                    exerciseService.updateExerciseTime(exercise);
                    log.info("用户:'{}'结束本次做题:'{}', 本次做题用时:'{}'秒"
                            , websocketServer.getUserId(), exerciseId, accuTime);
                }
                eventTimeCheckDao.delete(new QueryWrapper<EventTimeCheck>()
                        .eq("member", memberKey)
                        .eq("type", EventEnum.CheckEventEnum.question.getValue()));
                try {
                    RedisUtil.hdel(RedisConstants.QUESTION_TIME_CHECK, memberKey);
                } catch (RedisException e) {
                    e.printStackTrace();
                }
            }
        }
        // 再次计时 如果是已通过则不再计时
        if (examSocketMsg.getContent() != null) {
            // 改为使用后端获取时间戳
            // DONE: 已通过题目不再计时 & 题目通过时停止计时
            Integer content = (Integer) examSocketMsg.getContent();
            Long exerciseId = content.longValue();
            log.info("用户:'{}',做题:'{}',开始计时:'{}'", websocketServer.getUserId(), exerciseId, System.currentTimeMillis());
            Exercise exercise = exerciseService.find(exerciseId);
            // 已通过题目不再计时
            if (exercise != null &&
                    !ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue()
                            .equals(exercise.getExerciseStatus())) {
                String v = System.currentTimeMillis() + "-" + examSocketMsg.getContent();
                eventTimeCheckDao.insert(new EventTimeCheck(null
                        , memberKey, v, EventEnum.CheckEventEnum.question.getValue()));
                try {
                    RedisUtil.hset(RedisConstants.QUESTION_TIME_CHECK, memberKey, v);
                } catch (RedisException e) {
                    e.printStackTrace();
                }
                // 将题目未开始变成进行中
                if (ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue().equals(exercise.getExerciseStatus())) {
                    log.info("用户:'{}',开始做题:'{}',做题状态改变0 to 1", websocketServer.getUserId(), exerciseId);
                    exercise.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.starting.getValue());
                    exerciseService.update(exercise);
                    // 测验题目状态-未开始>>进行中
                    // 先判断是否是测验中
                    Long isExamPlanOrTeacherId = teacherService.findTeacherIdByvId(exercise.getVid(), exercise.getCid());
                    if (isExamPlanOrTeacherId != null) {
                        StudentExamStatus studentExamStatus = new StudentExamStatus(websocketServer.getUserId(),
                                websocketServer.getRoleId(),
                                ExamplanEnum.ExamSocketMsgType.examExerciseChange.getType(),
                                exerciseId,
                                ExamplanEnum.StudentExamExerciseStatusEnum.starting.getValue());
                        examPlanService.sendStudentExamStatus(exercise.getVid(), exercise.getCid(), studentExamStatus, isExamPlanOrTeacherId);
                    }
                }
            }
        }
    }

    @ExamType(type = 402)
    public void flushTokenLive(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        String memberKey = websocketServer.getRoleId() + "-" + websocketServer.getUserId();
        long now = System.currentTimeMillis();
        delayEventDao.insert(new DelayEvent(null
                , now + RedisConstants.TOKEN_LIVE_TIME
                , EventEnum.DelayEventEnum.onlineTimeCheck.getValue(), memberKey));
        try {
            RedisUtil.zSet(RedisConstants.Z_SET_KEY_FOR_ONLINE_TIME_CHECK, memberKey, now + RedisConstants.TOKEN_LIVE_TIME);
        } catch (RedisException e) {
            e.printStackTrace();
        }
    }

    @ExamType(type = 403)
    public void expTokenLive(ExamSocketMsg<?> examSocketMsg, WebsocketServer websocketServer) {
        checkQuestionTime(ExamSocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.checkQuestionTime.getType()), websocketServer);

        StudentStatus studentStatus = new StudentStatus(websocketServer.getUserId(),
                websocketServer.getRoleId(), ExamplanEnum.ExamSocketMsgType.expTokenLive.getType());

        ExamRedisMsg<StudentStatus> examRedisMsg = new ExamRedisMsg<>(studentStatus,
                websocketServer.getRoleId(), websocketServer.getUserId());
        websocketController.sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
    }

}
