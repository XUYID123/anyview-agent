package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.constants.OperateMessage;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Practice;
import com.anyview.exam.service.PracticeService;
import com.anyview.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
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
     * @param token 用户token
     * @param sortPropertyName 排序字段名
     * @param sortRule 排序规则
     * @return 分页查询的练习列表
     */
    @GetMapping("/list")
    public ResultDto<AnyviewPageInfo<Practice>> list(AnyviewPageable pageable, @RequestParam(required = false) String selectName,
                                                            @RequestHeader("token") String token,
                                                            String sortPropertyName, String sortRule){
        // 参数map
        Map<String, Object> map = new HashMap<>(6);
        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("selectName", selectName);
        UserInfo user = JwtUtil.getCurrentUser(token);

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
     * 删除
     * @param id 需要删除的练习id
     */
    @DeleteMapping("/operate")
    public ResultDto<?> delete(@RequestParam("id") Long id) {
        return practiceService.deletePractice(id) > 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    /**
     * 添加练习
     * @param practice 练习实体
     */
    @PostMapping("/operate")
    public ResultDto<?> add(@RequestBody Practice practice, @RequestHeader("token") String token){

        UserInfo user = JwtUtil.getCurrentUser(token);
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

        return practiceService.addPractice(practice)> 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }

    @PutMapping("/operate")
    public ResultDto<?> update(@RequestBody Practice practice, @RequestHeader("token") String token){

        UserInfo user = JwtUtil.getCurrentUser(token);
        Date currentTime = new Date();

        practice.setUpdatedDate(currentTime);
        practice.setIdOfUpdatedBy(user.getId());
        practice.setRoleIdOfUpdatedBy(user.getRoleId());

        return practiceService.updatePractice(practice)> 0 ? ResultDto.buildSuccessMessage(OperateMessage.OPERATE_SUCCESS) : ResultDto.buildSimpleErrorMessage(OperateMessage.OPERATE_FALSE);
    }





}
