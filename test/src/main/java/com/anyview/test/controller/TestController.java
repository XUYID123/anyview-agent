package com.anyview.test.controller;

import cn.hutool.core.bean.BeanUtil;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.test.dto.TestCourseDto;
import com.anyview.test.dto.TestDto;
import com.anyview.test.dto.TestStatusDto;
import com.anyview.test.dto.TestStudentStatusDto;
import com.anyview.test.entity.Test;
import com.anyview.test.mapper.TestMapper;
import com.anyview.test.service.ExerciseService;
import com.anyview.test.service.TestScoreService;
import com.anyview.test.service.TestService;
import com.anyview.test.util.TestApplicationHelper;
import com.anyview.test.vo.StuTestResultVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author suyiiyii
 */
@RestController
@RequestMapping("/test")
public class TestController {

    @Autowired
    private TestService testService;
    @Autowired
    private TestMapper testMapper;
    @Autowired
    private ExerciseService exerciseService;

    @GetMapping("/test")
    public ResultDto<?> test(@RequestParam(value = "size", defaultValue = "10") int size,
                             @RequestParam(value = "page", defaultValue = "1") int page,
                             @RequestParam(value = "keyword", required = false) String keyword) {
        IPage<TestDto> page1 = new Page<>(page, size);
        IPage<TestDto> tests;
        Long roleId = TestApplicationHelper.getCurrentUserInfo().getRoleId();
        if (roleId == 3) {
            return ResultDto.buildImportantErrorMessage("学生无法查看考试列表");
        }
        Long userId = TestApplicationHelper.getCurrentUserInfo().getId();
        tests = testMapper.getTestByTeacherId(page1, userId.intValue(), keyword);
        List<TestDto> testDtos = tests.getRecords();
        testDtos.forEach(test -> test.setClasses(testMapper.getClasses(test.getId())));
        tests.setRecords(testDtos);
        return ResultDto.buildSuccessData(page1);
    }

    @GetMapping("/test/{id}")
    public ResultDto<TestDto> getTest(@PathVariable("id") Long id) {
        TestDto testDto = testService.getTestById(id);
        return ResultDto.buildSuccessData(testDto);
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

    @PutMapping("/test/{id}")
    public ResultDto<?> updateTest(@PathVariable("id") Long id, @RequestBody TestCreateForm testDto) {
        Test test = new Test();
        BeanUtil.copyProperties(testDto, test);
        test.setId(id);
        Test testInDb = testService.getById(id);
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        if (!userInfo.getId().equals(testInDb.getCreatePersonId())) {
            return ResultDto.buildImportantErrorMessage("只有考试的创建者才可以更新考试");
        }
        testService.updateTest(test, testDto.getClassesId());
        return ResultDto.buildSuccessMessage("更新成功");
    }

    @DeleteMapping("/test/{id}")
    public ResultDto<?> deleteTest(@PathVariable("id") Long id) {
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        Test test = testService.getById(id);
        if (!userInfo.getId().equals(test.getCreatePersonId())) {
            return ResultDto.buildImportantErrorMessage("只有考试的创建者才可以删除考试");
        }
        testService.removeById(id);
        return ResultDto.buildSuccessMessage("删除成功");
    }

    @GetMapping("/myTest")
    public ResultDto<List<TestCourseDto>> getMyTest() {
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        List<TestCourseDto> testByStudentId = testMapper.getTestByStudentId(userInfo.getId());
        return ResultDto.buildSuccessData(testByStudentId);
    }

    @GetMapping("/myTest/{id}")
    public ResultDto<TestCourseDto> getMyTestDetail(@PathVariable("id") Long testId) {
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        List<TestCourseDto> testByStudentId = testMapper.getTestByStudentId(userInfo.getId());
        testByStudentId = testByStudentId.stream().filter(testCourseDto -> testCourseDto.getId().equals(testId)).collect(Collectors.toList());
        TestCourseDto testCourseDto = testByStudentId.get(0);
        testCourseDto.setTestProblemList(testMapper.getTestProblemByTestId(testId));
        return ResultDto.buildSuccessData(testCourseDto);
    }

    //@GetMapping("/TestStatus/{id}")
    public ResultDto<List<StuTestResultVo>> getStuTestResult(@PathVariable("id") Long id) {
        UserInfo userInfo = TestApplicationHelper.getCurrentUserInfo();
        Test test = testService.getById(id);
        if (!userInfo.getId().equals(test.getCreatePersonId())) {
            return ResultDto.buildImportantErrorMessage("只有考试的创建者才可监考");
        }
        List<StuTestResultVo> stuTestResultVos = testService.getStuTestResult(id);
        return ResultDto.buildSuccessData(stuTestResultVos);
    }

    @GetMapping("/TestAllInfo/{id}")
    public ResultDto<TestStatusDto> getAllTestInfo(@PathVariable("id") Long testId) {
        return ResultDto.buildSuccessData(testService.getTestStatus(testId));
    }

    @GetMapping("/TestStatus/{id}")
    public ResultDto<List<TestStudentStatusDto>> getTestStatus(@PathVariable("id") Long testId){
        return ResultDto.buildSuccessData(exerciseService.testStatus(testId));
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
