package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.QuestionEnum;
import com.anyview.constants.SchemeEnum;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ExamPlan;
import com.anyview.entity.Scheme;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.ExamPlanService;
import com.anyview.exam.service.SchemeContentService;
import com.anyview.exam.service.SchemeService;
import com.anyview.utils.AnyviewSystemUtil;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author CZM
 * @date 2020/11/9
 */
@RestController
@RequestMapping("/scheme")
public class SchemeController {

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private SchemeContentService schemeContentService;

    @GetMapping("/list")
    @ExamControllerLog(description = "根据课程和班级获取可用的作业表")
    public ResultDto<List<Scheme>> getSchemeFromCourseId(@RequestParam("courseId") Long courseId,
                                                         @RequestParam("classIds") Long[] classIds,
                                                         @RequestHeader("token") String token) {

        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        // 通过课程id获取相应的作业表
        Map<String, Object> params = new HashMap<>(4);
        params.put("type", SchemeEnum.typeEnum.EXAM.getValue());
        params.put("courseId", courseId);
        params.put("status", 1);
        params.put("startTime", AnyviewSystemUtil.getStartCurrentTermTime());
        params.put("endTime",new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));

        List<Scheme> schemeListAll = schemeService.findList(params);
        //筛选出当前用户可用的测验表
        List<Scheme> schemeList = schemeListAll.stream().filter(scheme ->
                // 某个作业表的创建者完全公开
                EnumConstants.publiclevelEnum.openAll.getValue() == scheme.getPublicLevel()
                        // 当前登录的角色自己创建的作业表
                        || (currentUser.getRoleId().equals(scheme.getCreatePersonRoleId()) && currentUser.getId().equals(scheme.getCreatePersonId()))
                        //本校公开的作业表
                        || (scheme.getPublicLevel() == EnumConstants.publiclevelEnum.schoolOpen.getValue() && currentUser.getSchoolId().equals(scheme.getSchoolId()))
        ).collect(Collectors.toList());
        // 课程，班级，作业表三者不能一模一样
        Map<String, Object> examParams = new HashMap<>(2);
        examParams.put("courseId", courseId);
        List<ExamPlan> examPlanList = new ArrayList<>();
        for (Long classId : classIds) {
            examParams.put("classId", classId);
            examPlanList.addAll(examPlanService.findList(examParams));
        }
        //已有测验安排，则过滤掉
        if (examPlanList.size() > 0) {
            Set<Long> set = examPlanList.stream().map(examPlan -> examPlan.getVId()).collect(Collectors.toSet());
            List<Scheme> collect = schemeList.stream().filter(scheme -> !set.contains(scheme.getId())).collect(Collectors.toList());
            return ResultDto.buildSuccessData(collect);
        }

        return ResultDto.buildSuccessData(schemeList);
    }

    @GetMapping("/list/{vId}")
    @ExamControllerLog(description = "根据id获取作业表")
    public ResultDto<Scheme> get(@PathVariable("vId") Long vId, @RequestHeader("token") String token) {
        Scheme scheme = schemeService.find(vId);
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if(scheme != null) {
            scheme.setManageable(Objects.equals(scheme.getCreatePersonId(), currentUser.getId()));
        }
        return ResultDto.buildSuccessData(scheme);
    }

    /**
     * @param scheme        作业表
     * @param questionIds   题目id
     * @param quesionScores 分数
     */
    @PostMapping("/operate")
    @ExamControllerLog(description = "添加测验题目表")
    public ResultDto<Scheme> addScheme(Scheme scheme, Long[] questionIds, Float[] quesionScores,
                                       @RequestHeader("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        scheme.setType(SchemeEnum.typeEnum.EXAM.getValue());
        //测验表为编程题
        scheme.setQuestionType(QuestionEnum.questionKind.CODE_QUESTION.getValue());
        scheme.setCreatePersonRoleId(currentUser.getRoleId());
        scheme.setUpdatePersonRoleId(currentUser.getRoleId());
        scheme.setCreatePersonId(currentUser.getId());
        scheme.setUpdatePersonId(currentUser.getId());
        Date date = new Date();
        scheme.setCreatedDate(date);
        scheme.setUpdatedDate(date);
        scheme.setEnabled(true);
        schemeService.insert(scheme);
        // 关联测验题目表题目
        schemeContentService.insert(scheme.getId(), questionIds, quesionScores);
        return ResultDto.buildSuccessData(scheme);
    }

    @PutMapping("/operate")
    @ExamControllerLog(description = "更新测验作业表")
    public ResultDto<Boolean> updateScheme(Scheme scheme, Long[] questionIds, Float[] quesionScores,
                                           @RequestHeader("token") String token) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        scheme.setUpdatePersonId(currentUser.getId());
        scheme.setUpdatePersonRoleId(currentUser.getRoleId());
        scheme.setUpdatedDate(new Date());
        Long res = schemeService.update(scheme);
        // 关联测验题目表题目
        schemeContentService.update(scheme.getId(), questionIds, quesionScores);
        return ResultDto.buildSuccessData(res > 0);
    }

    @GetMapping("/check")
    @ExamControllerLog(description = "检查作业表名是否已存在")
    public ResultDto<Boolean> checkName(@RequestParam("name") String name, @RequestParam("courseId") Long courseId,
                                        @RequestHeader("token") String token, Long id) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Map<String, Object> params = new HashMap<>(5);
        params.put("user", currentUser);
        params.put("name", name);
        params.put("type", SchemeEnum.typeEnum.EXAM.getValue());
        params.put("courseId", courseId);
        params.put("status", 1);
        Scheme scheme = schemeService.find(params);
        return ResultDto.buildSuccessData(scheme != null && !Objects.equals(scheme.getId(), id));
    }
}
