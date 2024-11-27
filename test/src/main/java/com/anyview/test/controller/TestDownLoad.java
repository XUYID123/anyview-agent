package com.anyview.test.controller;

import com.anyview.dto.WorktableQuestion;
import com.anyview.test.constants.TestEnum;
import com.anyview.test.dto.TestCorrectDto;
import com.anyview.test.dto.TestCorrectExcelDataDto;
import com.anyview.test.dto.TestDto;
import com.anyview.test.entity.Classtable;
import com.anyview.test.entity.Exercise;
import com.anyview.test.entity.Student;
import com.anyview.test.entity.TestScore;
import com.anyview.test.service.*;
import com.anyview.test.utils.ExcelUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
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

    @Autowired
    private TestScoreService testScoreService;

    @GetMapping("/Atest")
    public void test() {
        List<Classtable>   classtableList = new ArrayList<>();
        classtableList.add(classService.getById(64L));
        Map<Long, List<Student>> classStudentMap = new HashMap<>(1);
        // 班级学生数据
        classStudentMap.put(64L, studentService.findByClassId(64L));
        this.getCorrectData(63L,classtableList,classStudentMap);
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
            List<Exercise> serviceList = exerciseService.list(new LambdaQueryWrapper<Exercise>().eq(Exercise::getCId, classtable.getCId())
                    .eq(Exercise::getVId, test.getVId()));
            Map<Long, List<Exercise>> exerciseMap = serviceList.stream().collect(Collectors.groupingBy(Exercise::getSId));
            for (Student student : classStudentMap.get(classtable.getCId())) {
                TestCorrectDto testCorrectDto = new TestCorrectDto();
                testCorrectDto.setId(student.getSId());
                testCorrectDto.setUsername(student.getSno());
                testCorrectDto.setSex(student.getSex());
                testCorrectDto.setName(student.getStudentName());
                //班级信息
                testCorrectDto.setClassId(classtable.getCId());
                testCorrectDto.setClassName(classtable.getClassName());
                List<Exercise> exerciseList = exerciseMap.getOrDefault(student.getSId(), Collections.emptyList());
                TestCorrectDto.AnswerStatus[] answerStatus = new TestCorrectDto.AnswerStatus[questionList.size()];
                //编译正确次数
                int cmpRightCount = 0;
                //编译错误次数
                int cmpErrorCount = 0;
                //运行正确次数
                int runRightCount = 0;
                //运行错误次数
                int runErrorCount = 0;
                //完成做题时长
                long accumTimeCount = 0L;
                for (int i = 0; i < questionList.size(); i++) {
                    if (exerciseList == null || exerciseList.isEmpty()) {
                        answerStatus[i] = new TestCorrectDto.AnswerStatus(questionList.get(i).getPId(), null, TestEnum.StudentTestExerciseStatusEnum.notStarted.getValue(), 0L);
                        cmpRightCount += 0;
                        cmpErrorCount += 0;
                        runRightCount += 0;
                        runErrorCount += 0;
                        accumTimeCount += 0L;
                    } else {
                        Exercise exercise = exerciseList.get(i);
                        answerStatus[i] = new TestCorrectDto.AnswerStatus(questionList.get(i).getPId(), exercise.getEId(), exercise.getExerciseStatus(), exercise.getAccumTime());
                        cmpRightCount += exercise.getCmpRightCount();
                        cmpErrorCount += exercise.getCmpErrorCount();
                        runRightCount += exercise.getRunRightCount();
                        runErrorCount += exercise.getRunErrCount();
                        accumTimeCount += exercise.getAccumTime() != null ? exercise.getAccumTime() : 0;

                    }
                }
                //增加总次数
                cmpRightTotal += cmpRightCount;
                cmpErrorTotal += cmpErrorCount;
                runRightTotal += runRightCount;
                runErrorTotal += runErrorCount;
                accumTimeTotal += accumTimeCount;

                //关联数据
                testCorrectDto.setAnswerStatuses(answerStatus);
                testCorrectDto.setCmpRightCount(cmpRightCount);
                testCorrectDto.setCmpErrorCount(cmpErrorCount);
                testCorrectDto.setRunRightCount(runRightCount);
                testCorrectDto.setRunErrorCount(runErrorCount);
                testCorrectDtoList.add(testCorrectDto);
                //总分

                testCorrectDto.setScore(testScoreService.studentScore(student.getSId(), classtable.getCId(), testId));
                //完成的题目数量

                List<TestScore> list = testScoreService.list(new LambdaQueryWrapper<TestScore>().eq(TestScore::getSId, student.getSId()).
                        eq(TestScore::getTestId, testId).
                        eq(TestScore::getCId, classtable.getCId()).
                        eq(TestScore::getPassed, 1));
                if (list.isEmpty()) {
                    testCorrectDto.setCompletedNum(0);
                }else {
                    testCorrectDto.setCompletedNum(list.size());
                }

            }
        }
        res.put("data",testCorrectDtoList);
        res.put("cmpRightavg", ExcelUtils.reservedTwoDigits(cmpRightTotal * 1.0 / testCorrectDtoList.size()));
        res.put("cmpErroravg",ExcelUtils.reservedTwoDigits(cmpErrorTotal * 1.0 / testCorrectDtoList.size()));
        res.put("runRightavg",ExcelUtils.reservedTwoDigits(runRightTotal * 1.0 / testCorrectDtoList.size()));
        res.put("runErroravg",ExcelUtils.reservedTwoDigits(runErrorTotal * 1.0 / testCorrectDtoList.size()));
        res.put("accumTimeavg",ExcelUtils.reservedTwoDigits(accumTimeTotal * 1.0 / testCorrectDtoList.size()));

        res.put("questionList",questionList);
        res.put("questionNum",questionList.size());

        return res;
    }

    @PostMapping("/download")
    public void download(@RequestBody List<TestCorrectExcelDataDto> testCorrectExcelDataDtoList,
                         HttpServletResponse response) throws IOException {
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
                testParamList.add(getCorrectData(data.getTestId(), classList, classStudentMap));
            });
        });
        response.setContentType("application/octet-stream");
        response.setHeader("Content-disposition", "attachment;filename=examSituation.xlsx");
        response.flushBuffer();
        ServletOutputStream outputStream = response.getOutputStream();

    }
}
