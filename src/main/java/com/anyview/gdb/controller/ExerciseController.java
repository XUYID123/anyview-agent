package com.anyview.gdb.controller;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.service.ExerciseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.xml.transform.TransformerConfigurationException;
import java.io.UnsupportedEncodingException;

/**
 * @author 欧家骏
 * @date 2022/3/24
 */
@Slf4j
@RestController
@RequestMapping("/exercise")
public class ExerciseController {

    @Resource
    private ExerciseService exerciseService;

    /**
     * 学生练习保存代码
     * @param eID 做题练习id
     * @param studentCode 代码
     * @return ResultDto<JSONObject>
     * @throws TransformerConfigurationException TransformerConfigurationException
     * @throws UnsupportedEncodingException UnsupportedEncodingException
     */
    @PostMapping("/saveStudentCode")
    public ResultDto<?> saveStudentCode(Integer eID, String studentCode) throws TransformerConfigurationException, UnsupportedEncodingException {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        return exerciseService.saveStudentCode(eID, studentCode);
    }

    /**
     * 获取练习通过的代码
     * @param eID 练习id
     * @param type 0-首次通过的代码，1-上一次通过的代码
     * @return ResultDto
     */
    @GetMapping("/pastCode")
    public ResultDto<?> getPastCode(Integer eID, Integer type) {
        return exerciseService.getPastCode(eID, type);
    }

    /**
     * 获取练习未通过测试的数据集
     * @param eID 练习id
     * @return ResultDto
     */
    @GetMapping("/errorOrder")
    public ResultDto<?> getErrorOrder(Integer eID) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("getErrorOrder|START,用户({})",userInfoLogString);
        return exerciseService.getErrorOrder(eID);
    }

    /**
     * 启用或禁用练习未通过测试的数据集
     * @param order 数据组次
     * @param action "disable"：禁用；"enable"：启用；"remove"：移除
     * @param eID 做题练习id
     * @return ResultDto
     */
    @PostMapping("/handleErrorOrder")
    public ResultDto<?> handleErrorOrder(String order, String action, Integer eID) {
        UserInfo currentUser = CurrentUserInfo.get();
        String userInfoLogString = "ID:" + currentUser.getId() + ",姓名:" + currentUser.getName() + ",RoleId:" + currentUser.getRoleId();
        log.info("handleErrorOrder|START,用户({})",userInfoLogString);
        return exerciseService.handleErrorOrder(order, action, eID);
    }
}
