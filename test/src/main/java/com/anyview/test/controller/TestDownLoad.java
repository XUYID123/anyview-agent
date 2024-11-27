package com.anyview.test.controller;

import com.anyview.dto.WorktableQuestion;
import com.anyview.test.dto.TestCorrectDto;
import com.anyview.test.dto.TestCorrectExcelDataDto;
import com.anyview.test.dto.TestDto;
import com.anyview.test.entity.Classtable;
import com.anyview.test.entity.Student;
import com.anyview.test.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author 郭程朗
 */
@RestController
@RequestMapping("/test")
public class TestDownLoad {

    @Autowired
    private ClassService classService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private TestService testService;

    @Autowired
    private ProblemService problemService;

    @Autowired
    private ExerciseService exerciseService;

    @GetMapping("/Atest")
    public void test() {
        classService.getById(456L);
        studentService.getById(234L);
        problemService.findByWorkingTableVid(23L);
        exerciseService.getById(2L);
    }


    private Map<String, Object> getCorrectData(Long testId, List<Classtable> classtableList,
                                               Map<Long, List<Student>> classStudentMap) {
        Map<String, Object> res = new HashMap<>(14);
        TestDto test = testService.getTestById(testId);
        res.put("courseName", test.getCourseName());
        res.put("testName", test.getName());
        res.put("durationTime", test.getDuration());
        res.put("startTime", test.getStartTime());
        res.put("vId", test.getVId());

        //题目名称/简介
        List<WorktableQuestion> questionList = problemService.findByWorkingTableVid(test.getVId());
        Map<Long, WorktableQuestion> worktableQuestionMap = questionList.stream().collect(Collectors.toMap(WorktableQuestion::getPId, WorktableQuestion -> WorktableQuestion));

        //总编译正确次数
        int cmpRightTotal = 0;
        //总编译错误次数
        int cmpErrorTotal = 0;
        //总运行正确次数
        int runRightTotal = 0;
        //总运行错误次数
        int runErrorTotal = 0;
        //总完成时间
        long accumTimeTotal = 0L;
        //表格数据
        List<TestCorrectDto> testCorrectDtoList = new ArrayList<>();
        //学生数据查询参数
        Map<String, Object> params = new HashMap<>(3);
        params.put("vid", test.getVId());

        int totalStudent = 0;
        for (Classtable classtable : classtableList) {
            totalStudent += classStudentMap.get(classtable.getCId()).size();
            params.put("cid", classtable.getCId());
            //一次查出一个班级的学生答案数据

        }

        return null;
    }

    @PostMapping("/download")
    public void download(@RequestBody List<TestCorrectExcelDataDto> testCorrectExcelDataDtoList,
                         HttpServletResponse response) {
        boolean flag = true;
        for (TestCorrectExcelDataDto data : testCorrectExcelDataDtoList) {
            List<Classtable> examClasses = classService.findByTestId(data.getTestId());
            List<Long> classIds = new ArrayList<>();

            examClasses.forEach(e -> classIds.add(e.getCId()));
            for (Long classId : data.getClassIds()) {
                if (!classIds.contains(classId)) {
                    flag = false;
                    break;
                }
            }
        }
        if (!flag) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        List<Map<String, Object>> testParamList = Collections.synchronizedList(new ArrayList<>());

        // 每个表
        testCorrectExcelDataDtoList.forEach(data -> {
            // 将一次测验的班级数据都分开来，后面再进行一个一个组表
            data.getClassIds().forEach(classId -> {
                List<Classtable> classList = new ArrayList<>(1);
                // 班级数据
                classList.add(classService.getById(classId));
                Map<Long, List<Student>> classStudentMap = new HashMap<>(1);
                // 班级学生数据
                classStudentMap.put(classId, studentService.findByClassId(classId));
                // 组表数据(单个表)
                //testParamList.add(getCorrectData());
            });
        });

    }
}
