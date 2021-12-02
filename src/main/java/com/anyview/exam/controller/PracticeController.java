package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.OperateMessage;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.exam.service.PracticeService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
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

    @Autowired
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
    public ResultDto<AnyviewPageInfo<Practice>> list(AnyviewPageable pageable, @RequestParam(value = "selectName", required = false) String selectName,
                                                     @RequestParam(value = "showThisTerm", required = false, defaultValue = "false") Boolean showThisTerm,
                                                     String sortPropertyName, String sortRule){
        // 参数map
        Map<String, Object> map = new HashMap<>(6);
        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("selectName", selectName);
        // 查看当前学期
        if(showThisTerm){
            map.put("term", AnyviewSystemUtil.getThisTerm());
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
     * 删除练习
     * @param id 需要删除的练习id
     */
    @DeleteMapping("/operate/{id}")
    public ResultDto<?> delete(@PathVariable("id") Long id) {
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Date currentTime = new Date();

        Map<String, Object> map = new HashMap<>(1);
        map.put("id", id);
        //教师只能删除自己的，管理员可以删除所有
        if(EnumConstants.authorityEnum.teacher.getValue().equals(user.getRoleId())) {
            map.put("createPersonRoleId", user.getRoleId());
            map.put("createPersonId", user.getId());
        }

        List<Practice> practices = practiceService.findByParams(map);
        if(practices == null || practices.size() == 0){
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        Practice practice = practices.get(0);
        if(practice.getStatus() == 0 || practice.getStatus() == 2){
            return ResultDto.buildSimpleErrorMessage("已进行的练习无法被删除！");
        }

        map.put("updatedDate", currentTime);
        map.put("idOfUpdatedBy", user.getId());
        map.put("roleIdOfUpdatedBy", user.getRoleId());
        return practiceService.deletePractice(map) > 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 添加练习
     * @param practice 练习实体
     */
    @PostMapping("/operate")
    public ResultDto<?> add(@RequestBody Practice practice){

        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();

        Date currentTime = new Date();

        practice.setUpdatedDate(currentTime);
        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());
        practice.setCreatedDate(currentTime);
        practice.setIdOfCreatedBy(user.getId());
        practice.setRoleIdOfCreatedBy(user.getRoleId());

        if (practiceService.checkNameIsSimilar(practice)) {
            return ResultDto.buildSimpleErrorMessage("该练习名已存在，请重新输入！");
        }

        return practiceService.addPractice(practice) != null ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 更改练习
     * @param practice 练习
     */
    @PutMapping("/operate")
    public ResultDto<?> update(@RequestBody Practice practice){

        Map<String, Object> map = new HashMap<>(1);
        map.put("id", practice.getId());
        List<Practice> practices = practiceService.findByParams(map);

        if(practices == null || practices.size() == 0){
            return ResultDto.buildSimpleErrorMessage("找不到该练习！");
        }
        Practice oldPractice = practices.get(0);

        if(oldPractice.getStatus() == 0 || oldPractice.getStatus() == 2){
            return ResultDto.buildSimpleErrorMessage("已进行的练习无法被更改！");
        }
        // 练习名查重
        if(!practice.getName().equals(oldPractice.getName())){
            if (practiceService.checkNameIsSimilar(practice)) {
                return ResultDto.buildSimpleErrorMessage("该练习名已存在，请重新输入！");
            }
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Date currentTime = new Date();

        practice.setUpdatedDate(currentTime);
        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());

        return practiceService.updatePractice(practice)> 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 发布练习
     * @param practiceId 练习id
     */
    @PutMapping("/publish/{practiceId}")
    public ResultDto<?> publishPractice(@PathVariable("practiceId") Long practiceId){
        return practiceService.publishPractice(practiceId) != null ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }


    /**
     * 手动结束练习
     * @param practiceId 练习id
     */
    @PutMapping("/stop/{practiceId}")
    public ResultDto<?> stopPractice(@PathVariable("practiceId") Long practiceId){
        return practiceService.finishPractice(practiceId) != null ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }


}
