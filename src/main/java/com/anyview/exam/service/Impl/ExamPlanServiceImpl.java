package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.ExamPlanDao;
import com.anyview.dao.ManagerDao;
import com.anyview.dao.TeacherDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ExamRedisMsg;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Manager;
import com.anyview.entity.Teacher;
import com.anyview.exam.controller.WebsocketController;
import com.anyview.exam.service.*;
import com.anyview.exam.util.TimeUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageInfo;
import com.mysql.cj.log.Log;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import sun.util.calendar.ZoneInfo;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @Author CZM
 * @create 2020/11/6
 */
@Service
public class ExamPlanServiceImpl extends BaseServiceImpl<Long, ExamPlan> implements ExamPlanService {

    @Autowired
    private ExamPlanDao examPlanDao;

    @Autowired
    private ClassService classService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private ManagerService managerService;

    @Autowired
    private WebsocketController websocketController;


    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = examPlanDao;
    }


    @Override
    public PageInfo<ExamPlan> findByPage(AnyviewPageable pageable) {
        PageInfo<ExamPlan> examPlanPage = super.findByPage(pageable);
        HashMap<String, String> map = new HashMap<>();
        examPlanPage.getList().forEach(e->{
            if(EnumConstants.authorityEnum.teacher.getValue().equals(e.getUpdatePersonRoleId())) {
                e.setUpdatePerson(map.computeIfAbsent(e.getUpdatePersonRoleId()+"_"+e.getUpdatePersonId(), name->{
                    Teacher teacher = teacherService.find(e.getUpdatePersonId());
                    return teacher == null ? "" : teacher.getName();
                }));
            } else {
                e.setUpdatePerson(map.computeIfAbsent(e.getUpdatePersonRoleId()+"_"+e.getUpdatePersonId(), name->{
                    Manager manager = managerService.find(e.getUpdatePersonId());
                    return manager == null ? "" : manager.getName();
                }));
            }
        });
        return examPlanPage;
    }

    @Override
    public Long update(ExamPlan entity) {
        entity.setUpdateDate(new Date());
        return super.update(entity);
    }


    @Override
    @Transactional
    public Long insert(ExamPlan entity, Long[] classIds) {
        Long result = baseDao.insert(entity);
        examPlanDao.insertExamPlanClass(entity.getEpId(), classIds);
        return result;
    }

    @Override
    @Transactional
    public Long update(ExamPlan entity, Long[] classIds) {
        entity.setUpdateDate(new Date());
        Long update = baseDao.update(entity);
        if (update < 1L) {
            return update;
        }
        Long epId = entity.getEpId();

        //获取旧的关联班级
        List<Long> oldClassIds = examPlanDao.findClassIdsByEpId(epId);

        //新增班级
        List<Long> newClassIds = Arrays.asList(classIds);

        //删除失效关联
        oldClassIds.stream().filter(item -> !newClassIds.contains(item)).forEach(item -> examPlanDao.deleteExamPlanClass(epId, item));

        //新增关联
        List<Long> addClassIds = newClassIds.stream().filter(item -> !oldClassIds.contains(item)).collect(Collectors.toList());
        if (addClassIds.size() > 0) {
            examPlanDao.insertExamPlanClass(epId, addClassIds.toArray(new Long[addClassIds.size()]));
        }
        return update;
    }

    @Override
    public List<ExamPlan> taskFind() {
        return examPlanDao.taskFind();
    }

    @Override
    public List<Long> findClassIdsByEpId(Long epId) {
        return examPlanDao.findClassIdsByEpId(epId);
    }

    @Override
    public List<ExamPlan> getHistoryExamPlanBySid(Long sId) {
        List<ExamPlan> res = new ArrayList<>();
        List<ClassEntity> classList = classService.findByStudentId(sId);
        Date semesterStartTime = TimeUtil.getStartDate();
        HashMap<String, Object> params = new HashMap<>(2);
        params.put("status", ExamplanEnum.ExamStatusEnum.end.getValue());
        classList.forEach(classEntity -> {
            params.put("classId", classEntity.getId());
            res.addAll(examPlanDao.findByParams(params).stream().filter(
                    examPlan -> {
                        //筛选出本学期的
                        if (semesterStartTime.before(examPlan.getStartTime())) {
                            examPlan.setClassId(classEntity.getId());
                            return true;
                        } else {
                            return false;
                        }
                    }
            ).collect(Collectors.toList()));
        });
        return res;
    }


    @Override
    public ExamPlan findDetailedExamByEpId(Long epId) {
        Map<String, Object> param = new HashMap<>(1);
        param.put("epId", epId);
        List<ExamPlan> examPlanList = examPlanDao.findByParams(param);
        if (!CollectionUtils.isEmpty(examPlanList)) {
            return examPlanList.get(0);
        }
        return null;
    }

    @Override
    public List<ExamPlan> findHistroryByClassId(Long classId) {
        Map<String, Object> params = new HashMap<>(2);
        params.put("classId", classId);
        params.put("status", ExamplanEnum.ExamStatusEnum.end.getValue());
        Date semesterStartTime = TimeUtil.getStartDate();
        List<ExamPlan> res = findList(params).stream().filter(examPlan -> semesterStartTime.before(examPlan.getStartTime()))
                .sorted((a,b)-> Long.compare(b.getStartTime().getTime(), a.getStartTime().getTime())).collect(Collectors.toList());
        return res;
    }

    @Override
    public List<ExamPlan> findNowByClassId(Long classId) {
        Map<String, Object> params = new HashMap<>(2);
        params.put("classId", classId);
        params.put("status", ExamplanEnum.ExamStatusEnum.starting.getValue());
        Date semesterStartTime = TimeUtil.getStartDate();
        return findList(params).stream().filter(examPlan -> semesterStartTime.before(examPlan.getStartTime()))
                .collect(Collectors.toList());
    }

    @Override
    public List<ExamPlan> findHistroryByClassIdAndCourseId(Long classId, Long courseId) {
        Map<String, Object> params = new HashMap<>(2);
        params.put("courseId", courseId);
        params.put("classId", classId);
        params.put("status", ExamplanEnum.ExamStatusEnum.end.getValue());
        Date semesterStartTime = TimeUtil.getStartDate();
        List<ExamPlan> res = findList(params).stream().filter(examPlan -> semesterStartTime.before(examPlan.getStartTime()))
                .sorted((a,b)-> Long.compare(b.getStartTime().getTime(), a.getStartTime().getTime())).collect(Collectors.toList());
        return res;
    }

    @Override
    public Integer getCurrentExamStatus(Integer status){
        switch (status) {
            //准备中
            case 1 : return ExamplanEnum.ExamSocketMsgType.prepareExam.getType();
            //进行中
            case 0 : return  ExamplanEnum.ExamSocketMsgType.startExam.getType();
            //已结束
            case 3 : return ExamplanEnum.ExamSocketMsgType.endExam.getType();
        }
        return null;
    }

    @Override
    public Boolean isConficted(Long EPID, Long examPlanStartTime, Long examPlanEndTime, Long[] classIds){
        //留下测验id不同的，且开始时间不是空的，且时间有冲突的
        return examPlanDao.findByClassesAndKind(ExamplanEnum.ExamStatusEnum.end.getValue(), classIds)
                .stream().anyMatch(examPlan ->
                        //留下测验id不同的，且开始时间不是空的，且时间有冲突的
                        EPID.compareTo(examPlan.getEpId()) != 0 && examPlan.getStartTime() != null &&

                                ((examPlanStartTime >= examPlan.getStartTime().getTime() &&
                                        examPlanStartTime <= examPlan.getStartTime().getTime()
                                                + examPlan.getDuration() * 60 * 1000) ||
                                        (examPlanEndTime >= examPlan.getStartTime().getTime() &&
                                                examPlanEndTime <= examPlan.getStartTime().getTime()
                                                        + examPlan.getDuration() * 60 * 1000)));
    }

    @Override
    public ExamPlan findByClassIdAndVID(Long vId, Long classId) {
        return examPlanDao.findByClassIdAndVID(vId,classId);
    }


    @Override
    public <T> void sendStudentExamStatus(Long vId, Long classId, T t, Long createExamUserId){
        ExamRedisMsg<T> examRedisMsg = new ExamRedisMsg<>();
        examRedisMsg.setContent(t);
        if(createExamUserId == null){
            createExamUserId = teacherService.findTeacherIdByvId(vId, classId);
        }
        if(createExamUserId == null){
            return ;
        }
        // 向教师发送
        if(createExamUserId != -1L){
            examRedisMsg.setUserId(createExamUserId);
            examRedisMsg.setRoleId(EnumConstants.authorityEnum.teacher.getValue());
            websocketController.sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
        }
        Set<Long> adminIds = new HashSet<>(managerService.findByClassId(classId));
        // 向管理员发送消息
        if(adminIds.size() != 0){
            adminIds.forEach(e -> {
                examRedisMsg.setUserId(e);
                examRedisMsg.setRoleId(EnumConstants.authorityEnum.schoolManager.getValue());
                websocketController.sendExamRedisMsgToManagerOrTeacher(examRedisMsg);
            });
        }
    }
}
