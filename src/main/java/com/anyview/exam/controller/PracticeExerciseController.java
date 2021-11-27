package com.anyview.exam.controller;

import com.anyview.constants.OperateMessage;
import com.anyview.dto.*;
import com.anyview.entity.Practice;
import com.anyview.entity.PracticeQuestion;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生练习相关的controller
 * @author Makonike
 * @date 2021-11-21 12:19
 **/
@RestController
@RequestMapping("/practice/exercise")
public class PracticeExerciseController {

    @Autowired
    private PracticeExerciseService practiceExerciseService;

    /**
     * 学生查询自己的练习（可根据课程筛选）
     * @param pageable 分页包装数据
     * @param courseArrangeId 课程编排id
     * @param sortPropertyName 排序字段
     * @param sortRule 排序规则
     * @return 学生自己的练习
     */
    @GetMapping("/list")
    public ResultDto<AnyviewPageInfo<Practice>> list(AnyviewPageable pageable, @RequestParam(required = false) Integer courseArrangeId,
                                                     @RequestParam(value = "term", required = false) String term,
                                                     String sortPropertyName, String sortRule){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Map<String, Object> map = new HashMap<>(4);

        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("courseArrangeId", courseArrangeId);
        map.put("studentId", user.getId());
        if(term == null){
            map.put("term", AnyviewSystemUtil.getThisTerm());
        } else {
            map.put("term", term);
        }
        pageable.setParams(map);
        return ResultDto.buildSuccessData(new AnyviewPageInfo<>(practiceExerciseService.findByPage(pageable).getList()));
    }

    /**
     * 学生提交练习
     * @param practiceQuestionExerciseDto 练习答案dto
     */
    @PostMapping("/submit")
    public ResultDto<?> submit(@RequestBody PracticeQuestionExerciseDto practiceQuestionExerciseDto){
        Long studentId = ExamApplicationHelper.getCurrentUserInfo().getId();
        Long submit = practiceExerciseService.submit(practiceQuestionExerciseDto.getPracticeId(),
                                                     practiceQuestionExerciseDto.getPracticeQuestionExercises(),
                                                     studentId);
        return submit > 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 获取某个学生某个练习的答案
     * @param practiceId 练习id
     * @return 某个学生某个练习的答案 > 包括练习题关系
     */
    @GetMapping("/get/exercise/{practiceId}")
    public ResultDto<List<PracticeQuestionExercise>> getExerciseList(@PathVariable("practiceId") Long practiceId, @RequestHeader("token") String token){
        Long studentId = ExamApplicationHelper.getCurrentUserInfo().getId();
        return ResultDto.buildSuccessData(practiceExerciseService.getList(practiceId, studentId));
    }

    @GetMapping("/get/question/{practiceId}")
    public ResultDto<List<PracticeQuestion>> getPracticeQuestionList(@PathVariable("practiceId") Long practiceId){
        return ResultDto.buildSuccessData(practiceExerciseService.getById(practiceId));
    }


}
