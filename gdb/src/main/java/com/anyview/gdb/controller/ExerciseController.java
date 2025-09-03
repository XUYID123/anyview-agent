package com.anyview.gdb.controller;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.dto.ExerciseCodeFormat;
import com.anyview.gdb.exception.webAopLog.aspectAnnotation.XdbControllerLog;
import com.anyview.gdb.service.ExerciseService;
import com.anyview.gdb.utils.DecodeUtil;
import com.anyview.gdb.utils.GdbApplicationHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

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
     * @param exerciseCodeFormat eID和学生代码
     * @return ResultDto<JSONObject>
     * @throws TransformerConfigurationException TransformerConfigurationException
     * @throws UnsupportedEncodingException UnsupportedEncodingException
     */
    @PostMapping("/saveStudentCode")
    @XdbControllerLog(description = "用户请求保存代码操作")
    public ResultDto<?> saveStudentCode(@RequestBody ExerciseCodeFormat exerciseCodeFormat) throws Exception {
        exerciseCodeFormat.setStudentCode(DecodeUtil.decode(exerciseCodeFormat.getStudentCode()));
        return exerciseService.saveStudentCode(exerciseCodeFormat.getEID(),
                exerciseCodeFormat.getStudentCode(),
                GdbApplicationHelper.getCurrentUserInfo().isTeacher(), exerciseCodeFormat.getAutoSave());
    }

    /**
     * 获取练习通过的代码
     * @param eID 练习id
     * @param type 0-首次通过的代码，1-上一次通过的代码
     * @return ResultDto
     */
    @GetMapping("/pastCode")
    @XdbControllerLog(description = "用户请求获取已通过代码操作")
    public ResultDto<?> getPastCode(Integer eID, Integer type) {
        return exerciseService.getPastCode(eID, type);
    }

    /**
     * 获取练习未通过测试的数据集
     * @param eID 练习id
     * @return ResultDto
     */
    @GetMapping("/errorOrder")
    @XdbControllerLog(description = "用户请求获取做题信息中未通过的测试数据集操作")
    public ResultDto<?> getErrorOrder(Integer eID) {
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
    @XdbControllerLog(description = "用户请求启用或禁用练习未通过的测试数据集操作")
    public ResultDto<?> handleErrorOrder(String order, String action, Integer eID) {
        return exerciseService.handleErrorOrder(order, action, eID);
    }
}
