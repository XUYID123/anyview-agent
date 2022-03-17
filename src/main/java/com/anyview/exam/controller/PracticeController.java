package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.*;
import com.anyview.entity.Practice;
import com.anyview.exam.service.PracticeService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Makonike
 * @date 2021-11-18 21:00
 **/
@RestController
@RequestMapping("/practice")
public class PracticeController {

    @Resource
    private PracticeService practiceService;

    /**
     * 分页查询练习列表
     * @param pageable 分页参数
     * @param selectName 模糊查询名称 可能是练习名称/课程名称/班级名称
     * @param sortPropertyName 排序字段名
     * @param sortRule 排序规则
     * @return 分页查询的练习列表
     */
    @GetMapping("/list")
    public ResultDto<AnyviewPageInfo<Practice>> list(AnyviewPageable pageable,
                                                     @RequestParam(value = "selectName", required = false) String selectName,
                                                     @RequestParam(value = "term", required = false, defaultValue = "false") String term,
                                                     @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                                     @RequestParam(value = "sortRule", required = false) String sortRule,
                                                     @RequestParam(value = "showCourse", required = false) Long courseId,
                                                     @RequestParam(value = "showClass", required = false) List<Long> classId,
                                                     @RequestParam(value = "showStatus", required = false) Integer status){
        // 参数map
        Map<String, Object> map = new HashMap<>(6);
        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("showCourse", courseId);
        map.put("showClass", classId);
        map.put("showStatus", status);
        map.put("selectName", selectName);
        // 查看当前学期
        if(term == null || "".equals(term)){
            map.put("term", AnyviewSystemUtil.getThisTerm());
        } else {
            map.put("term", term);
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();

        //教师只能看自己的，管理员能看本校的
        if(EnumConstants.authorityEnum.teacher.getValue().equals(user.getRoleId())) {
            map.put("createPersonRoleId", user.getRoleId());
            map.put("createPersonId", user.getId());
        }
        map.put("schoolId", user.getSchoolId());
        pageable.setParams(map);
        return ResultDto.buildSuccessData(new AnyviewPageInfo<>(practiceService.findByPage(pageable).getList()));
    }

    /**
     * 不忽视状态删除练习(已进行的练习不可被删除)
     * @param id 需要删除的练习id
     */
    @DeleteMapping("/operate/{id}")
    public ResultDto<?> delete(@PathVariable("id") Long id) {
        return practiceService.deletePractice(id, false);
    }

    /**
     * 忽略状态删除练习
     * @param id 需要删除的练习id
     */
    @DeleteMapping("/operate/nocheck/{id}")
    public ResultDto<?> deleteAndNoCheck(@PathVariable("id") Long id) {
        return practiceService.deletePractice(id, true);
    }

    /**
     * 添加练习
     * @param practice 练习实体
     */
    @PostMapping("/operate")
    public ResultDto<?> add(@RequestBody Practice practice){
        return practiceService.addPractice(practice);
    }

    /**
     * 更改练习
     * @param practice 练习
     */
    @PutMapping("/operate")
    public ResultDto<?> update(@RequestBody Practice practice){
        return practiceService.updatePractice(practice);
    }

    /**
     * 发布练习, 指定结束时间
     * @param practice 练习
     */
    @PutMapping("/publish")
    public ResultDto<?> publishPractice(@RequestBody Practice practice){
        return practiceService.publishPractice(practice);
    }


    /**
     * 手动结束练习
     * @param practiceId 练习id
     */
    @PutMapping("/stop/{practiceId}")
    public ResultDto<?> stopPractice(@PathVariable("practiceId") Long practiceId){
        return practiceService.finishPractice(practiceId);
    }

    /**
     * 延迟练习时长
     * @param practice 练习实体
     * @return resultDto
     */
    @PutMapping("/delay")
    public ResultDto<?> delayPractice(@RequestBody Practice practice){
        return practiceService.delayPractice(practice);
    }

    /**
     * 教师为单题赋分
     * @param practiceScoreDto 练习题分数dto
     * @return  resultDto
     */
    @PostMapping("/score")
    public ResultDto<?> updateScore(@RequestBody PracticeScoreDto practiceScoreDto){
        return practiceService.updatePracticeScore(practiceScoreDto);
    }

    /**
     * 返回批改数据列表
     * @param practiceId  练习id
     * @return resultDto
     */
    @GetMapping("/get/correct/{practiceId}")
    public ResultDto<?> practiceCorrect(@PathVariable("practiceId") Long practiceId,
                                        @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                        @RequestParam(value = "sortRule", required = false) String sortRule){
        return practiceService.getCorrectList(practiceId, sortPropertyName, sortRule);
    }

}
