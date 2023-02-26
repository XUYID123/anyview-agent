package com.anyview.exercise.service.impl;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.Course;
import com.anyview.entity.Exercise;
import com.anyview.entity.Student;
import com.anyview.exercise.service.constant.HomeworkExportWayConstant;
import com.anyview.exercise.dto.ExerciseDetailDto;
import com.anyview.exercise.dto.HomeworkExcelDataDto;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.*;
import com.anyview.exercise.util.ExcelUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author linjz
 */
@Service
@Slf4j
public class ExerciseCorrectServiceImpl implements ExerciseCorrectService {


    @Autowired
    private ClassService classService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private CourseService courseService;

    @Autowired
    private ExerciseService exerciseService;


    /**
     * * 作业表数据导出功能
     *
     * @param homeworkExcelDataDto 数据表导出需要的参数
     * @param response             导出excel需要
     * @throws IOException
     */
    @Override
    public void exportHomeworkExcel(HomeworkExcelDataDto homeworkExcelDataDto, HttpServletResponse response) throws IOException {
        log.info("导出所需参数：" + homeworkExcelDataDto);
        List<Map<String, Object>> homeworkParamList = Collections.synchronizedList(new ArrayList<>());
        // 将每个班级数据都分开来，后面再进行一个一个组表
        homeworkExcelDataDto.getClassIds().forEach(classId -> {
            // 班级数据
            ClassEntity classEntity = classService.find(classId);
            // 班级学生数据
            List<Student> studentList = studentService.findListByClassId(classId);
            // 组表数据(单个表)
            homeworkParamList.add(getHomeworkData(homeworkExcelDataDto, classEntity, studentList));
        });

        // 获取教师姓名，拼接文件名使用
        UserInfo currentUser = CurrentUserInfo.get();
        String teacherName = currentUser.getName();

        // 获取导出的方式，拼接文件名需要
        String exportWay;
        switch (homeworkExcelDataDto.getWay()) {
            case HomeworkExportWayConstant.EXPORT_BY_DATE:
                exportWay = "按日导出";
                break;
            case HomeworkExportWayConstant.EXPORT_BY_WEEK:
                exportWay = "按周导出";
                break;
            case HomeworkExportWayConstant.EXPORT_BY_MONTH:
                exportWay = "按月导出";
                break;
            case HomeworkExportWayConstant.EXPORT_BY_DIY:
                exportWay = "按自定义导出(每" + homeworkExcelDataDto.getDays() + "天)";
                break;
            default:
                throw new DataSimpleException("选择导出方式的参数出错");
        }

        // 获取课程的名称，拼接文件名需要
        Course course = courseService.find(homeworkExcelDataDto.getCourseId());
        log.info("根据课程id查询课程表：" + course);
        String courseName = course.getName();

        // 拼接文件名
        String fileName = teacherName + "-" + courseName + "-" + exportWay + ".xlsx";
        log.info("拼接后的文件名：" + fileName);

        response.setContentType("application/octet-stream");
        response.setHeader("Access-Control-Expose-Headers","Content-Disposition");
        response.setHeader("Content-disposition", "attachment;filename=" + java.net.URLEncoder.encode(fileName, "UTF-8"));
        response.flushBuffer();
        ServletOutputStream outputStream = response.getOutputStream();
        //导出excel
        Workbook workbook = ExcelUtil.exportToExcel(homeworkParamList, 0);
        workbook.write(outputStream);
        outputStream.flush();
        outputStream.close();
        ExcelUtil.close(workbook);
    }


    /**
     * 获取作业数据
     */
    private Map<String, Object> getHomeworkData(HomeworkExcelDataDto homeworkExcelDataDto, ClassEntity classEntity,
                                                List<Student> studentList) {
        Map<String, Object> res = new HashMap<>(2);
        //表格数据
        List<ExerciseDetailDto> exerciseDetailDtoList = new ArrayList<>();

        //学生数据查询参数
        Map<String, Object> params = new HashMap<>(2);
        params.put("vid", homeworkExcelDataDto.getVId());
        params.put("cid", classEntity.getId());
        //一次查出一个班级的学生答案数据
        List<Exercise> serviceList = exerciseService.findList(params);
        //根据学生id把这些学生做题数据分开
        Map<Long, List<Exercise>> exerciseMap = serviceList.stream().collect(Collectors.groupingBy(Exercise::getSid));
        //获取学生数据并关联
        for (Student student : studentList) {

            ExerciseDetailDto exerciseDetailDto = new ExerciseDetailDto();
            //学生信息
            exerciseDetailDto.setStudentId(student.getId());
            exerciseDetailDto.setUsername(student.getUsername());
            exerciseDetailDto.setName(student.getName());
            //班级信息
            exerciseDetailDto.setClassName(classEntity.getName());

            // 学生作业表完成题数信息
            List<Exercise> exerciseslist = exerciseMap.getOrDefault(student.getId(), Collections.emptyList());
            exerciseDetailDto.setQuestionsNum(getQuestionsNum(homeworkExcelDataDto, exerciseslist));
            exerciseDetailDtoList.add(exerciseDetailDto);
        }
        // 导出excel表的相关数据
        res.put("data", exerciseDetailDtoList);
        // 导出方式
        res.put("way", homeworkExcelDataDto.getWay());
        return res;
    }

    /**
     * 获取学生作业表完成题数信息
     */
    private Map<Object, Object> getQuestionsNum(HomeworkExcelDataDto homeworkExcelDataDto, List<Exercise> exerciseslist) {
        Map<Object, Object> questionsNum = new HashMap<>(10);
        // 当前已完成题数总数
        int finishedQuestionsNum = 0;
        // 记录当天，当周，当月，或自定义时段的已完成的题数
        int tempQuestionsNum;

        Date startTime = homeworkExcelDataDto.getStartTime();
        Date tempEndTime = homeworkExcelDataDto.getEndTime();
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(tempEndTime);
        // 把日期往后增加一天,正数往后推,负数往前移动
        calendar.add(Calendar.DATE, 1);
        // 因为要算上最后一天，所以需要把最后一天往后推一天
        Date endTime = calendar.getTime();

        // date1用来记录每一个小时间段的开始时间，date2用来记录每一个小时间段的结束时间
        Date date1 = startTime;
        Date date2;

        int way = homeworkExcelDataDto.getWay();

        // 记录一共有多少天，多少周，多少月，多少个自定义周期
        int nums = 0;
        // 按照什么周期，日，周，月,默认是天
        int cycle = Calendar.DATE;
        // 每多少周期递增,默认为1，只有自定义的时候才会改变
        int cycleNum = 1;
        // year，month，date用来记录时间段的年，月，日，拼接excel数据表头使用
        int year;
        int month;
        int date;

        switch (way) {
            case HomeworkExportWayConstant.EXPORT_BY_DATE:
                // 按天导出
                break;
            case HomeworkExportWayConstant.EXPORT_BY_WEEK:
                // 按周导出
                cycle = Calendar.WEEK_OF_MONTH;
                // 如果是按周导出的话，我们先将开始时间提前至该周的周一，为的是获取下一周周一的时间
                calendar.setTime(date1);
                // 如果开始时间在周日的话，就需要提前一周，因为这里是把周日当成一周第一天，而我们习惯是周一是一周第一天
                if (calendar.get(Calendar.DAY_OF_WEEK) == 1) {
                    calendar.add(Calendar.WEEK_OF_MONTH, -1);
                }
                calendar.set(Calendar.DAY_OF_WEEK, 2);
                date1 = calendar.getTime();
                break;
            case HomeworkExportWayConstant.EXPORT_BY_MONTH:
                // 按月导出
                cycle = Calendar.MONTH;
                // 如果是按月导出的话，我们先将开始时间提前至该月的1号，为的是获取下一月1号的时间
                calendar.setTime(date1);
                calendar.set(Calendar.DAY_OF_MONTH, 1);
                date1 = calendar.getTime();
                break;
            case HomeworkExportWayConstant.EXPORT_BY_DIY:
                // 自定义导出
                cycleNum = homeworkExcelDataDto.getDays();
                break;
            default:
                // 出错了
                throw new DataSimpleException("选择导出方式的参数出错");
        }

        // 如果是按周开始或者按月开始，那么date2就需要做一些特殊处理
        do {
            calendar.setTime(date1);
            year = calendar.get(Calendar.YEAR);
            month = calendar.get(Calendar.MONTH) + 1;
            date = calendar.get(Calendar.DATE);
            calendar.add(cycle, cycleNum);
            date2 = calendar.getTime();
            tempQuestionsNum = 0;

            // 第一周，第一月可能不是完整的一个周，月
            if (date1.before(startTime)) {
                date1 = startTime;
            }

            // 最后周，最后月可能不是完整的一个周，月
            if (date2.after(endTime)) {
                date2 = endTime;
            }
            for (Exercise exercise : exerciseslist) {
                Date firstPastTime = exercise.getFirstPastTime();
                if (null == firstPastTime || firstPastTime.before(date1) || firstPastTime.after(date2)) {
                    continue;
                }
                tempQuestionsNum++;
            }
            date1 = date2;
            nums++;
            questionsNum.put(nums, tempQuestionsNum);
            questionsNum.put("year" + nums, year);
            questionsNum.put("month" + nums, month);
            questionsNum.put("date" + nums, date);
            if (way == HomeworkExportWayConstant.EXPORT_BY_DIY || way == HomeworkExportWayConstant.EXPORT_BY_WEEK) {
                calendar.setTime(date1);
                calendar.add(Calendar.DATE,-1);
                year = calendar.get(Calendar.YEAR);
                month = calendar.get(Calendar.MONTH) + 1;
                date = calendar.get(Calendar.DATE);
                questionsNum.put("endYear" + nums, year);
                questionsNum.put("endMonth" + nums, month);
                questionsNum.put("endDate" + nums, date);
            }
            finishedQuestionsNum += tempQuestionsNum;
        } while (date2.before(endTime));
        questionsNum.put("nums", nums);
        questionsNum.put("finishedQuestionsNum", finishedQuestionsNum);
        return questionsNum;
    }

    /**
     * 根据当前时间判断是春季学期还是秋季学期
     * @return 返回对应的最早时间
     */
    @Override
    public Date getEarliestTime(){
        // 获取当前时间
        Date date = new Date();
        // 根据当前时间判断是春季学期还是秋季学期，如果是春季学期，即时间在2月1日到7月31日，则为春季学期，返回2月1日，如果是8月1日到下一年的1月31日，则为秋季学期，返回8月1日
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(date);
        int month = calendar.get(Calendar.MONTH);
        int year = calendar.get(Calendar.YEAR);
        if(month >= Calendar.FEBRUARY && month <= Calendar.JULY){
            // 当前处于春季学期，返回2月1日
            calendar.set(year,Calendar.FEBRUARY,1);
        }else {
            // 当前处于春季学期，返回8月1日
            if(month == Calendar.JANUARY){
                // 当前处于秋季学期的1月份，返回上一年的8月1日
                year--;
            }
            calendar.set(year,Calendar.AUGUST,1);
        }
        date = calendar.getTime();
        return date;
    }
}






