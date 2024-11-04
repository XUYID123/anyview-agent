package com.anyview.test.controller;

import cn.hutool.core.bean.BeanUtil;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.test.dto.TestDto;
import com.anyview.test.entity.Test;
import com.anyview.test.service.TestService;
import com.anyview.test.utils.TestApplicationHelper;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author suyiiyii
 */
@RestController
@RequestMapping("/test")
public class TestController {

    @Autowired
    private TestService testService;

    @GetMapping("/test")
    public ResultDto<List<TestDto>> test() {
        List<Test> tests = testService.list();
        return ResultDto.buildSuccessData(BeanUtil.copyToList(tests, TestDto.class));
    }

    @PostMapping("/test")
    public ResultDto<?> creatTest(@RequestBody TestCreateForm testDto) {
        Test test = new Test();
        BeanUtil.copyProperties(testDto, test);
        test.setId(null);
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        test.setCreatePersonRoleId(userInfo.getRoleId());
        test.setCreatePersonId(userInfo.getId());
        test.setUpdateTime(System.currentTimeMillis());
        testService.createTest(test, testDto.getClassesId());
        return ResultDto.buildSuccessMessage("添加成功");
    }


    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class TestCreateForm {
        // 考试名称
        private String name;

        // 课程ID
        private Long courseId;

        // 测验题目表id（作业表ID）
        private Long vId;

        // 考试持续时间
        private Integer duration;

        // 考试开始时间（时间戳）
        private Long startTime;

        // 考试开始准备时间（时间戳）
        private Long prepareTime;

        // 类型 0手动 1自动
        private Integer kind;

        // 更新时间
        private Long updateTime;

        // 班级id
        private List<Long> classesId;
    }

}
