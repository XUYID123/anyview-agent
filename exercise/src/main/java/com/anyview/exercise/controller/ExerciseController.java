package com.anyview.exercise.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.AnyviewRole;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exercise.bo.CommentBo;
import com.anyview.exercise.service.ExerciseService;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * @Author hwy
 * @Date 2021/4/10
 */
@RestController
@RequestMapping("/exercise")
public class ExerciseController {

    @Resource
    private ExerciseService exerciseService;

    /**
     * 教师添加批注
     *
     * @param commentBo eId-答案id、comment-教师批注
     * @return 没有数据返回
     */
    @PostMapping("/saveComment")
    public ResultDto<?> saveComment(@RequestBody CommentBo commentBo) {
        return exerciseService.saveComment(commentBo);
    }

    /**
     * 修改某条答案的教师批注状态为已读
     *
     * @param eId 作业答案id
     * @return 返回修改结果
     */
    @RequestMapping("/updateCommentStatus")
    public ResultDto<?> updateCommentStatus(@RequestParam("eId") Long eId) {
        return exerciseService.updateCommentStatus(eId);
    }

    /**
     * 获取单道题答案或获取单道题首次通过时的答案
     *
     * @param pId 题目id
     * @param vId 作业表id
     * @param sId 学生id
     * @return ResultDto<JSONObject>
     */
    @GetMapping("/getAnswer")
    public ResultDto<JSONObject> getAnswer(@RequestParam("pId") Long pId,
                                           @RequestParam("vId") Long vId,
                                           @RequestParam("sId") Long sId) throws DocumentException {
        String fpc = exerciseService.getExercise(pId, vId, sId).getFirstPastCode();
        if (fpc==null || fpc.isEmpty()){
            //没有首次通过的答案
            fpc = "";
        }else {
            //获取答案后解析XML字符串
            fpc = DocumentHelper.parseText(fpc).getRootElement().getText();
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("answer", fpc);
        return ResultDto.buildSuccessData(jsonObject);
    }

    /**
     * 学生
     * 获取作业表做题数据
     *
     * @param schemeId         作业表id
     * @param classId          班级id
     * @param search           模糊查询：章节、题目编号、题目简介
     * @param sortPropertyName sortPropertyName
     * @param sortRule         sortRule
     * @param pageNumber       pageNumber
     * @param pageSize         pageSize
     * @return ResultDto<?>
     */
    @GetMapping("/stu/pro/list/{schemeId}")
    public ResultDto<?> proExeListByStu(@PathVariable("schemeId") Long schemeId,
                                        @RequestParam Long classId,
                                        String search,
                                        String sortPropertyName,
                                        String sortRule,
                                        Integer pageNumber,
                                        Integer pageSize
    ) {
        UserInfo userInfo = CurrentUserInfo.get();
        if (!AnyviewRole.as(userInfo.getRoleId()).isStudent()) {
            throw new RuntimeException("不是学生");
        }
        return ResultDto.buildSuccessData(exerciseService.proExeListByStu(userInfo.getId(), classId, schemeId, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 指定班级、作业表下，指定题目的全班/通过的学生的平均统计
     * 包括：平均编译正确/错误次数，平均运行正确/错误次数，平均做题时长
     *
     * @param classId  cid
     * @param schemeId schemeId
     * @param proId    题目id
     * @return ResultDto<?>
     */
    @GetMapping("/pro/avg")
    public ResultDto<?> proExerciseAvg(@RequestParam Long classId, @RequestParam Long schemeId, @RequestParam Long proId) {
        return ResultDto.buildSuccessData(exerciseService.proExerciseAvg(classId, schemeId, proId));
    }

    /**
     *  指定班级，作业表学生近期热点
     * @param classId 班级id
     * @param schemeId 作业表id
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @GetMapping("/visualChart/stu/recentDetail")
    public ResultDto<?> stuRecentDetail(Long[] classId,
                                        @RequestParam Long courseId,
                                        @RequestParam Long schemeId,
                                        @RequestParam Long startTime,
                                        @RequestParam Long endTime) {
        UserInfo user = CurrentUserInfo.get();
        if (user.isTeacher()||user.isManager()) {
            return ResultDto.buildSuccessData(exerciseService.stuRecentDetail(user.getId(), classId==null? Collections.emptyList() : Arrays.asList(classId), courseId,schemeId,startTime,endTime));
        }else {
            return ResultDto.getErrorMessageByEnum(ResultCodeEnum.NOT_PERMISSION);
        }
    }

    /**
     *  指定班级，作业表题目近期热点
     * @param classId 班级id
     * @param schemeId 作业表id
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return
     */
    @GetMapping("/visualChart/question/recentDetail")
    public ResultDto<?> queRecentDetail(Long[] classId,
                                        @RequestParam Long courseId,
                                        @RequestParam Long schemeId,
                                        @RequestParam Long startTime,
                                        @RequestParam Long endTime) {
        UserInfo user = CurrentUserInfo.get();
        if (user.isTeacher()||user.isManager()) {
            return ResultDto.buildSuccessData(exerciseService.queRecentDetail(user.getId(), classId==null? Collections.emptyList() : Arrays.asList(classId), courseId,schemeId,startTime,endTime));
        }else {
            return ResultDto.getErrorMessageByEnum(ResultCodeEnum.NOT_PERMISSION);
        }
    }
}
