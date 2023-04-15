package com.anyview.websocket.handler;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.EventEnum;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.MqMsg;
import com.anyview.dto.SocketMsg;
import com.anyview.dto.StudentExamStatus;
import com.anyview.dto.StudentStatus;
import com.anyview.entity.*;
import com.anyview.websocket.annotation.MessageType;
import com.anyview.websocket.constants.RedisConstants;
import com.anyview.websocket.dao.DelayEventDao;
import com.anyview.websocket.dao.EventTimeCheckDao;
import com.anyview.websocket.server.WebSocketServer;
import com.anyview.websocket.service.*;
import com.anyview.websocket.util.RedisUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.lettuce.core.RedisException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author linjz
 * 本类的type值具体的参见basic模块的com.anyview.constants.ExamplanEnum
 */
@Transactional
@Component
@Slf4j
public class WebSocketMessageHandler {


    @Resource
    private ExamFeignService examFeignService;


    @Resource
    StudentService studentService;

    @Resource
    DelayEventDao delayEventDao;


    @Resource
    EventTimeCheckDao eventTimeCheckDao;

    @Resource
    RedisService redisService;

    @Resource
    ExerciseService exerciseService;

    @Resource
    TeacherService teacherService;


    @Resource
    ManagerService managerService;

    @Resource
    ExamPlanService examPlanService;

    @Resource
    ScoreTableService scoreTableService;

    @Resource
    MqMessageService mqMessageService;

    /**
     * 学生状态修改
     * @param socketMsg   ws的socket信息，主要包含该消息的类型
     * @param websocketServer websocketServer，主要包含roleId和userId
     */
    @MessageType(type = 300)
    public void studentStatus(SocketMsg<?> socketMsg, WebSocketServer websocketServer) {
        MqMsg<StudentStatus> mqMsg = new MqMsg<>();
        // 用于记录与该生有关的老师和管理员id
        Set<Long> teacherIds = new HashSet<>();
        Set<Long> adminIds = new HashSet<>();

        StudentStatus studentStatus = new StudentStatus(websocketServer.getUserId(),
                websocketServer.getRoleId(), socketMsg.getType());
        mqMsg.setContent(studentStatus);

        // 如果是上线就开始计时，如果是下线就停止计时并修改数据库数据
        checkOnLineTime(socketMsg, websocketServer);

        Student student = studentService.find(websocketServer.getUserId());

        if (ExamplanEnum.ExamSocketMsgType.studentOnLine.getType().equals(socketMsg.getType())) {
            studentStatus.setOnLineIp(student.getLastLoginIp());
            studentStatus.setLastLoginDate(student.getLastLoginDate());
        } else if (ExamplanEnum.ExamSocketMsgType.studentOffLine.getType().equals(socketMsg.getType())) {
            studentStatus.setOnLineTime(student.getOnlineTime());
            // 下线结束题目计时并修改数据库数据
            checkQuestionTime(SocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.checkQuestionTime.getType()), websocketServer);
        }

        // 查找上级的教师和管理员，如果学生上下线，正好处于测验状态，需要进行相应的处理
        studentService.findCurrentClassBySid(websocketServer.getUserId()).forEach(classId -> {
            teacherIds.addAll(teacherService.findByClassId(classId));
            adminIds.addAll(managerService.findByClassId(classId));
            List<ExamPlan> examPlanList = examPlanService.findNowByClassId(classId);
            // 判断是否是测验中
            // TODO: 只能保证一个学生当前只有一场测验的情况
            if (examPlanList.size() == 1) {
                ExamPlan examPlan = examPlanList.get(0);
                ScoreTable scoreTable = scoreTableService.findBySVC(student.getId(), examPlan.getVId(), classId);
                StudentExamStatus studentExamStatus = new StudentExamStatus(student.getId(),
                        EnumConstants.authorityEnum.student.getValue(),
                        ExamplanEnum.ExamSocketMsgType.examStatusChange.getType());
                // 学生测验状态改变: 离线 >> 缺考, 离线 >> 进行中
                if (ExamplanEnum.ExamSocketMsgType.studentOnLine.getType().equals(socketMsg.getType())) {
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
                        examFeignService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, examPlan.getCreatePersonId());
                    } else {
                        examFeignService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, null);
                    }
                } else if (ExamplanEnum.ExamSocketMsgType.studentOffLine.getType().equals(socketMsg.getType())) {
                    // 学生测验状态改变:进行中、缺考 >> 离线
                    if (scoreTable == null || scoreTable.getIsCommitted() == 0) {
                        studentExamStatus.setStudentExamStatus(ExamplanEnum.StudentExamStatusEnum.offLine.getValue());
                        if (EnumConstants.authorityEnum.teacher.getValue().equals(examPlan.getCreatePersonRoleId())) {
                            examFeignService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, examPlan.getCreatePersonId());
                        } else {
                            examFeignService.sendStudentExamStatus(examPlan.getVId(), classId, studentExamStatus, null);
                        }
                    }
                }
            }
        });

        Set<Long> superAdminIds = new HashSet<>(managerService.findAllSuperAdminIds());

        if (teacherIds.size() != 0) {
            // 向教师发信息
            teacherIds.forEach(e -> {
                mqMsg.setUserId(e);
                mqMsg.setRoleId(EnumConstants.authorityEnum.teacher.getValue());
                mqMessageService.sendFanoutMessage(JSON.toJSONString(mqMsg, SerializerFeature.WriteMapNullValue));
            });
        }

        if (adminIds.size() != 0) {
            // 向管理员发送消息
            adminIds.forEach(e -> {
                mqMsg.setUserId(e);
                mqMsg.setRoleId(EnumConstants.authorityEnum.schoolManager.getValue());
                mqMessageService.sendFanoutMessage(JSON.toJSONString(mqMsg, SerializerFeature.WriteMapNullValue));
            });
        }

        if (superAdminIds.size() != 0) {
            // 向超管发送消息
            superAdminIds.forEach(e -> {
                mqMsg.setUserId(e);
                mqMsg.setRoleId(EnumConstants.authorityEnum.superManager.getValue());
                mqMessageService.sendFanoutMessage(JSON.toJSONString(mqMsg, SerializerFeature.WriteMapNullValue));
            });
        }
    }

    /**
     * 在线时长计时、包括开始计时和结束计时
     * 使用redis存储登录时长的时间戳，在退出登陆时计时并累加，配合楼上300（学生状态改变）
     * @param socketMsg   判断是学生上线开始计时还是下线结束计时
     * @param websocketServer 包含用户id roleId session
     */
    @MessageType(type = 400)
    public void checkOnLineTime(SocketMsg<?> socketMsg, WebSocketServer websocketServer) {
        Student student = studentService.find(websocketServer.getUserId());
        String memberKey = websocketServer.getRoleId() + "-" + websocketServer.getUserId();
        // 上线计时
        if (ExamplanEnum.ExamSocketMsgType.studentOnLine.getType().equals(socketMsg.getType())) {
            student.setLoginStatus(1);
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
        } else if (ExamplanEnum.ExamSocketMsgType.studentOffLine.getType().equals(socketMsg.getType())) {
            student.setLoginStatus(0);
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
     * 题目时长计时、包括开始计时和结束计时
     * 计划每点击题目/切换题目发送一次，获取时间戳存入redis中
     * 二次点击（切换题目）或学生下线(配合楼上300)时（websocket断开）结束计时，并累加
     * 如果是切换题目，则再次开始计时，否则仅仅结束计时
     *
     * @param socketMsg   包含了题目id
     * @param websocketServer 包含用户id roleId session
     */
    @MessageType(type = 401)
    public void checkQuestionTime(SocketMsg<?> socketMsg, WebSocketServer websocketServer) {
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
                // 学生作业答案ID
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
        // 再次计时 如果是学生下线则不再计时，学生下线的examSocketMsg.getContent()是为null的
        if (socketMsg.getContent() != null) {
            // 改为使用后端获取时间戳
            // DONE: 已通过题目不再计时 & 题目通过时停止计时
            Integer content = (Integer) socketMsg.getContent();
            Long exerciseId = content.longValue();
            log.info("用户:'{}',做题:'{}',开始计时:'{}'", websocketServer.getUserId(), exerciseId, System.currentTimeMillis());
            Exercise exercise = exerciseService.find(exerciseId);
            // 已通过题目不再计时
            if (exercise != null &&
                    !ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue()
                            .equals(exercise.getExerciseStatus())) {
                String v = System.currentTimeMillis() + "-" + socketMsg.getContent();
                eventTimeCheckDao.insert(new EventTimeCheck(null
                        , memberKey, v, EventEnum.CheckEventEnum.question.getValue()));
                try {
                    RedisUtil.hset(RedisConstants.QUESTION_TIME_CHECK, memberKey, v);
                } catch (RedisException e) {
                    e.printStackTrace();
                }
                // 将题目状态从未开始变成进行中
                if (ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue().equals(exercise.getExerciseStatus())) {
                    log.info("用户:'{}',开始做题:'{}',做题状态改变 未开始>>进行中", websocketServer.getUserId(), exerciseId);
                    exercise.setExerciseStatus(ExamplanEnum.StudentExamExerciseStatusEnum.starting.getValue());
                    exerciseService.update(exercise);
                    // 若该题是正在进行的测验的题目，则还需要改变一下测验的题目状态-未开始>>进行中
                    // 先判断一下该题是否是在测验中
                    Long isExamPlanOrTeacherId = teacherService.findTeacherIdByvId(exercise.getVid(), exercise.getCid());
                    if (isExamPlanOrTeacherId != null) {
                        StudentExamStatus studentExamStatus = new StudentExamStatus(websocketServer.getUserId(),
                                websocketServer.getRoleId(),
                                ExamplanEnum.ExamSocketMsgType.examExerciseChange.getType(),
                                exerciseId,
                                ExamplanEnum.StudentExamExerciseStatusEnum.starting.getValue());
                        examFeignService.sendStudentExamStatus(exercise.getVid(), exercise.getCid(), studentExamStatus, isExamPlanOrTeacherId);
                    }
                }
            }
        }
    }


    /**
     * 客户端发来的心跳包请求，服务端给客户端心跳响应
     * @param socketMsg
     * @param websocketServer
     */
    @MessageType(type = 117)
    public void heartBeat(SocketMsg<?> socketMsg, WebSocketServer websocketServer) {
        websocketServer.
                sendObjectMessage(SocketMsg.
                        getInstance(ExamplanEnum.ExamSocketMsgType.heartBeatReq.getType(),
                                socketMsg.getTimestamp()));
    }

    /**
     * 将token过期延迟事件写入数据库和缓存，避免心跳包一直刷新token过期时间
     * @param socketMsg
     * @param websocketServer
     */
    @MessageType(type = 402)
    public void flushTokenLive(SocketMsg<?> socketMsg, WebSocketServer websocketServer) {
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


    /**
     * 滞留页面超时
     * @param socketMsg
     * @param websocketServer
     */
    @MessageType(type = 403)
    public void expTokenLive(SocketMsg<?> socketMsg, WebSocketServer websocketServer) {
        checkQuestionTime(SocketMsg.getInstance(ExamplanEnum.ExamSocketMsgType.checkQuestionTime.getType()), websocketServer);

        StudentStatus studentStatus = new StudentStatus(websocketServer.getUserId(),
                websocketServer.getRoleId(), ExamplanEnum.ExamSocketMsgType.expTokenLive.getType());

        MqMsg<StudentStatus> mqMsg = new MqMsg<>(studentStatus,
                websocketServer.getRoleId(), websocketServer.getUserId());
        // 学生页面超时，发送消息提醒学生
        mqMessageService.sendFanoutMessage(JSON.toJSONString(mqMsg, SerializerFeature.WriteMapNullValue));
    }




}
