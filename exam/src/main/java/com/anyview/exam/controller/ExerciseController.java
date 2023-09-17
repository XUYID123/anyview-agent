package com.anyview.exam.controller;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamCorrectDto;
import com.anyview.dto.ExamCorrectExcelDataDto;
import com.anyview.dto.ResultDto;
import com.anyview.dto.WorktableQuestion;
import com.anyview.entity.*;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.*;
import com.anyview.exam.util.ExcelUtils;
import com.anyview.exam.util.IpUtil;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.resource.HttpResource;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author CZM
 * @date 2020/11/12
 */
@RestController
@RequestMapping("/exercise")
public class ExerciseController {

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private ExamPlanService examPlanService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private ClassService classService;

    @Autowired
    private ScoreTableService scoreTableService;

    @Autowired
    private QuestionService questionService;


    /***
     * @param exerciseId exerciseId
     * @return resultDto
     */
    @GetMapping("/getAnswer/{exerciseId}")
    @ExamControllerLog(description = "获取学生答案")
    public ResultDto<Map<String, String>> getAnswer(@PathVariable("exerciseId") Long exerciseId) {
        return ResultDto.buildSuccessData(exerciseService.getAnswerByExerciseId(exerciseId));
    }

    /**
     * @param epId 测验id
     * @return resultDto
     */
    @GetMapping("/correct")
    @ExamControllerLog(description = "测验批改")
    public ResultDto<Map<String, Object>> examCorrect(@RequestParam Long epId, Long classId) {
        List<ClassEntity> classList = null;
        Map<Long, List<Student>> classStudentMap = new HashMap<>(2);
        if (classId != null) {
            //按班级批改
            classList = new ArrayList<>(1);
            classList.add(classService.find(classId));
            classStudentMap.put(classId, studentService.findByClassId(classId));
        } else {
            //单场测验批改
            classList = classService.findByExamPlanId(epId);
            classList.forEach(classEntity -> classStudentMap.put(classEntity.getId(), studentService.findByClassId(classEntity.getId())));
        }
        return ResultDto.buildSuccessData(getCorrectData(epId, classList, classStudentMap));
    }


    /**
     * 获取测验批改的信息
     */
    private Map<String, Object> getCorrectData(Long epId, List<ClassEntity> classList,
                                              Map<Long, List<Student>> classStudentMap) {
        Map<String, Object> res = new HashMap<>(14);
        ExamPlan examPlan = examPlanService.find(epId);
        //拼接必要数据
        res.put("courseName", examPlan.getCourseName());
        res.put("examName", examPlan.getEpName());
        res.put("durationTime", examPlan.getDuration());
        res.put("startTime", examPlan.getStartTime());
        res.put("vId", examPlan.getVId());

        //题目名称/简介
        List<WorktableQuestion> questionList = questionService.findByWorkingTableVid(examPlan.getVId());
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
        List<ExamCorrectDto> examCorrectDtoList = new ArrayList<>();
        //学生数据查询参数
        Map<String, Object> params = new HashMap<>(3);
        params.put("vid", examPlan.getVId());

        int totalStudent = 0;
        for (ClassEntity classEntity : classList) {
            totalStudent += classStudentMap.get(classEntity.getId()).size();
            params.put("cid", classEntity.getId());
            //一次查出一个班级的学生答案数据
            List<Exercise> serviceList = exerciseService.findList(params);
            Map<Long, List<Exercise>> exerciseMap = serviceList.stream().collect(Collectors.groupingBy(Exercise::getSid));
            List<ScoreTable> scoreTableList = scoreTableService.findList(params);
            Map<Long, ScoreTable> studentScore = scoreTableList.stream().collect(Collectors.toMap(ScoreTable::getSid, ScoreTable -> ScoreTable));
            //获取学生数据并关联
//            studentService.findByClassId(classEntity.getId())
//           将student查询提出，减少查询
            for (Student student : classStudentMap.get(classEntity.getId())) {
                ExamCorrectDto examCorrectDto = new ExamCorrectDto();
                //学生信息
//                BeanUtils.copyProperties(student, examCorrectDto);
                examCorrectDto.setId(student.getId());
                examCorrectDto.setUsername(student.getUsername());
                examCorrectDto.setSex(student.getSex());
                examCorrectDto.setName(student.getName());
                HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
                String ipAddress = IpUtil.getIpAddress(request);
                examCorrectDto.setIpAddress(ipAddress);
                //班级信息
                examCorrectDto.setClassId(classEntity.getId());
                examCorrectDto.setClassName(classEntity.getName());
                List<Exercise> exerciseslist = exerciseMap.getOrDefault(student.getId(), Collections.emptyList());
                ExamCorrectDto.AnswerStatus[] answerStatus = new ExamCorrectDto.AnswerStatus[questionList.size()];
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
                for (int index = 0; index < questionList.size(); index++) {
                    if(exerciseslist == null || exerciseslist.size() == 0){
                        answerStatus[index] = new ExamCorrectDto.AnswerStatus(questionList.get(index).getPId(), null, ExamplanEnum.StudentExamExerciseStatusEnum.notStarted.getValue(), 0L);
                        cmpRightCount += 0;
                        cmpErrorCount += 0;
                        runRightCount += 0;
                        runErrorCount += 0;
                        accumTimeCount += 0L;
                    } else {
                        Exercise exercise = exerciseslist.get(index);
                        answerStatus[index] = new ExamCorrectDto.AnswerStatus(questionList.get(index).getPId(), exercise.getEid(), exercise.getExerciseStatus(), exercise.getAccumTime());
                        cmpRightCount += exercise.getCmpRightCount();
                        cmpErrorCount += exercise.getCmpErrorCount();
                        runRightCount += exercise.getRunRightCount();
                        runErrorCount += exercise.getRunErrCount();
                        accumTimeCount += exercise.getAccumTime() != null ? exercise.getAccumTime() : 0;
                        /*
                         *  统计每道题的做题情况，
                         *  注：此时张存总数，最后再求平均
                         */
                        WorktableQuestion worktableQuestion = worktableQuestionMap.get(exercise.getPid());
                        if (null != worktableQuestion) {
                            worktableQuestion.countData(exercise);
                        }
                    }
                }
                //增加总次数
                cmpRightTotal += cmpRightCount;
                cmpErrorTotal += cmpErrorCount;
                runRightTotal += runRightCount;
                runErrorTotal += runErrorCount;
                accumTimeTotal += accumTimeCount;

                //关联数据
                examCorrectDto.setAnswerStatuses(answerStatus);
                examCorrectDto.setCmpRightCount(cmpRightCount);
                examCorrectDto.setCmpErrorCount(cmpErrorCount);
                examCorrectDto.setRunRightCount(runRightCount);
                examCorrectDto.setRunErrorCount(runErrorCount);
                examCorrectDtoList.add(examCorrectDto);
                ScoreTable scoreTable = studentScore.get(student.getId());
                if (scoreTable != null) {
                    examCorrectDto.setScore(scoreTable.getScore());
                    examCorrectDto.setCompletedNum(scoreTable.getPassNum());
                    examCorrectDto.setIsSubmitAhead(scoreTable.getIsCommitted() == 1);
                } else {
                    examCorrectDto.setScore(0f);
                    examCorrectDto.setCompletedNum(0);
                    examCorrectDto.setIsSubmitAhead(false);
                }

            }

        }
        res.put("data", examCorrectDtoList);
        res.put("cmpRightavg", ExcelUtils.reservedTwoDigits(cmpRightTotal * 1.0 / examCorrectDtoList.size()));
        res.put("cmpErroravg", ExcelUtils.reservedTwoDigits(cmpErrorTotal * 1.0 / examCorrectDtoList.size()));
        res.put("runRightavg", ExcelUtils.reservedTwoDigits(runRightTotal * 1.0 / examCorrectDtoList.size()));
        res.put("runErroravg", ExcelUtils.reservedTwoDigits(runErrorTotal * 1.0 / examCorrectDtoList.size()));
        res.put("accumTimeavg", ExcelUtils.reservedTwoDigits(accumTimeTotal * 1.0 / examCorrectDtoList.size()));

        //计算平均值
        if(totalStudent != 0) {
            for (WorktableQuestion worktableQuestion : questionList) {
                worktableQuestion.countAvg(totalStudent);
                // 保留两位小数
                worktableQuestion.setCmpRightAvg(BigDecimal.valueOf(worktableQuestion.getCmpRightAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
                worktableQuestion.setCmpErrorAvg(BigDecimal.valueOf(worktableQuestion.getCmpErrorAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
                worktableQuestion.setRunRightAvg(BigDecimal.valueOf(worktableQuestion.getRunRightAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
                worktableQuestion.setRunErrorAvg(BigDecimal.valueOf(worktableQuestion.getRunErrorAvg()).setScale(2, RoundingMode.HALF_UP).floatValue());
            }
        }

        res.put("questionList", questionList);
        res.put("questionNum", questionList.size());
        res.put("totalScore", questionList.stream().mapToDouble(WorktableQuestion::getScore).sum());

        return res;
    }


    /***
     * @param examCorrectExcelDataDtoList   需要导出表格数据的
     * @param response  当前http响应
     * @throws IOException IOException
     */
    @PostMapping("/download")
    @ExamControllerLog(description = "导出测验信息")
    public void download(@RequestBody List<ExamCorrectExcelDataDto> examCorrectExcelDataDtoList,
                                      HttpServletResponse response) throws IOException {
        // 校验测验与班级的对应关系
        boolean flag = true;
        for (ExamCorrectExcelDataDto data : examCorrectExcelDataDtoList) {
            List<ClassEntity> examClasses = classService.findByExamPlanId(data.getEpId());
            List<Long> classIds = new ArrayList<>();

            examClasses.forEach(e -> classIds.add(e.getId()));
            for (Long classId : data.getClassIds()) {
                if (!classIds.contains(classId)) {
                    flag = false;
                    break;
                }
            }
        }
        if(!flag){
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return ;
        }

        List<Map<String, Object>> examParamList = Collections.synchronizedList(new ArrayList<>());
        // 每个表
        examCorrectExcelDataDtoList.forEach(data -> {
            // 将一次测验的班级数据都分开来，后面再进行一个一个组表
            data.getClassIds().forEach(classId -> {
                List<ClassEntity> classList = new ArrayList<>(1);
                // 班级数据
                classList.add(classService.find(classId));
                Map<Long, List<Student>> classStudentMap = new HashMap<>(1);
                // 班级学生数据
                classStudentMap.put(classId, studentService.findByClassId(classId));
                // 组表数据(单个表)
                examParamList.add(getCorrectData(data.getEpId(), classList, classStudentMap));
            });
        });

        response.setContentType("application/octet-stream");
        response.setHeader("Content-disposition", "attachment;filename=examSituation.xlsx");
        response.flushBuffer();
        ServletOutputStream outputStream = response.getOutputStream();
        //导出excel
        Workbook workbook = ExcelUtils.exportToExcel(examParamList, 0);
        workbook.write(outputStream);
        outputStream.flush();
        outputStream.close();
        ExcelUtils.close(workbook);
    }

}
