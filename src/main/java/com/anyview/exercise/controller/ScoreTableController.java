package com.anyview.exercise.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.ResultDto;
import com.anyview.dto.StuScore;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.exercise.service.*;
import com.anyview.exercise.util.ExcelUtil;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hssf.usermodel.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.exercise.util.ExerciseHelper.*;

/**
 * @author xql
 * @description 综合评分
 */
@Slf4j
@RestController
@RequestMapping("/scoreTable")
public class ScoreTableController {

    @Autowired
    private ScoreTableService scoreTableService;

    @Autowired
    private ExerciseService exerciseService;

    /**
     * 编程分自动评分类型选择
     */
    private static final String AUTO_TYPE_AUTO = "auto";

    private static final String AUTO_TYPE_ALL = "all";

    public static final Map<String, Integer> process = new HashMap<>();

    /**
     * @param seed 唯一键 想要查询进度的键
     * @return
     * @description 一键计算进度查询
     */
    @GetMapping("/countProcess")
    public ResultDto<?> countProcess(String seed) {
        return ResultDto.buildSuccessData(process.get(seed));
    }

    // 选择项分散在Course、Scheme、Class控制层

    /**
     * 指定学期、课程、作业表、班级的学生成绩表
     *
     * @param token
     * @param term             学期
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param classId          班级id
     * @param search           模糊查询：班级、学号、姓名
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/list/student-data")
    public ResultDto<?> studentDataListOfScheme(@RequestHeader("token") String token,
                                                @RequestParam String term,
                                                @RequestParam Long courseId,
                                                @RequestParam Long schemeId,
                                                @RequestParam Long classId,
                                                String search,
                                                String sortPropertyName,
                                                String sortRule,
                                                Integer pageNumber,
                                                Integer pageSize
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return ResultDto.buildSuccessData(scoreTableService.studentDataListOfScheme(currentUser.getId(), term, courseId, schemeId, classId, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 一键计算编程分
     * 自动
     * 全部（覆盖）
     *
     * @param token
     * @param term     学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId  班级id
     * @return
     */
    @PostMapping("/count/programScore/{type}")
    public ResultDto<?> programScoreCount(@RequestHeader("token") String token,
                                          @RequestParam String term,
                                          @RequestParam Long courseId,
                                          @RequestParam Long schemeId,
                                          @RequestParam Long classId,
                                          @PathVariable("type") String type
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        if (AUTO_TYPE_ALL.equals(type)) {
            exerciseService.setToAuto(schemeId, classId);
            scoreTableService.setProgramToAuto(schemeId, classId);
        }
        return scoreTableService.programScoreCount(currentUser.getId(), term, courseId, schemeId, classId)
                ? ResultDto.buildSuccessMessage("计算完成")
                : ResultDto.buildSimpleErrorMessage("计算失败");
    }

    /**
     * 一键计算练习分
     *
     * @param token
     * @param term     学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId  班级id
     * @return
     */
    @PostMapping("/count/practiceScore/{type}")
    public ResultDto<?> practiceScoreCount(@RequestHeader("token") String token,
                                           @RequestParam String term,
                                           @RequestParam Long courseId,
                                           @RequestParam Long schemeId,
                                           @RequestParam Long classId,
                                           @PathVariable("type") String type
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        if (AUTO_TYPE_ALL.equals(type)) {
            scoreTableService.setPracticeToAuto(schemeId, classId);
        }
        return scoreTableService.practiceScoreCount(currentUser.getId(), term, courseId, schemeId, classId)
                ? ResultDto.buildSuccessMessage("计算完成")
                : ResultDto.buildSimpleErrorMessage("计算失败");
    }

    /**
     * 一键计算综合分
     *
     * @param token
     * @param term     学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId  班级id
     * @return
     */
    @PostMapping("/count/score")
    public ResultDto<?> scoreCount(@RequestHeader("token") String token,
                                   @RequestParam String term,
                                   @RequestParam Long courseId,
                                   @RequestParam Long schemeId,
                                   @RequestParam Long classId
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return scoreTableService.scoreCount(currentUser.getId(), term, courseId, schemeId, classId)
                ? ResultDto.buildSuccessMessage("计算完成")
                : ResultDto.buildSimpleErrorMessage("计算失败");
    }

    /**
     * 清空分数表的自动评分，并设置为手动评分
     *
     * @param token
     * @param term     学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId  班级id
     * @return
     */
    @PostMapping("/clear/autoScore")
    public ResultDto<?> clearAutoScore(@RequestHeader("token") String token,
                                       @RequestParam String term,
                                       @RequestParam Long courseId,
                                       @RequestParam Long schemeId,
                                       @RequestParam Long classId
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return scoreTableService.clearAutoScore(currentUser.getId(), term, courseId, schemeId, classId)
                ? ResultDto.buildSuccessMessage("清空完成")
                : ResultDto.buildSimpleErrorMessage("清空失败");
    }

    /**
     * 清空分数表和做题数据的全部分数，并设置为手动评分
     *
     * @param token
     * @param term     学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId  班级id
     * @return
     */
    @PostMapping("/clear/allScore")
    public ResultDto<?> clearAllScore(@RequestHeader("token") String token,
                                      @RequestParam String term,
                                      @RequestParam Long courseId,
                                      @RequestParam Long schemeId,
                                      @RequestParam Long classId
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return scoreTableService.clearAllScore(currentUser.getId(), term, courseId, schemeId, classId)
                ? ResultDto.buildSuccessMessage("清空完成")
                : ResultDto.buildSimpleErrorMessage("清空失败");
    }

    /**
     * 更新编程分
     *
     * @param token
     * @param scoreId
     * @param score
     * @return
     */
    @PostMapping("/update/programScore")
    public ResultDto<?> updateProgramScore(@RequestHeader("token") String token, @RequestParam Long scoreId, @RequestParam Float score) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return scoreTableService.updateProgramScore(scoreId, score)
                ? ResultDto.buildSuccessMessage("更新成功")
                : ResultDto.buildSimpleErrorMessage("更新失败");
    }

    /**
     * 更新练习分
     *
     * @param token
     * @param scoreId
     * @param score
     * @return
     */
    @PostMapping("/update/PracticeScore")
    public ResultDto<?> updatePracticeScore(@RequestHeader("token") String token, @RequestParam Long scoreId, @RequestParam Float score) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return scoreTableService.updatePracticeScore(scoreId, score)
                ? ResultDto.buildSuccessMessage("更新成功")
                : ResultDto.buildSimpleErrorMessage("更新失败");
    }

    /**
     * 获取练习分占比
     *
     * @param schemeId
     * @param classId
     * @return
     */
    @GetMapping("/practice-proportion/get")
    public ResultDto<Integer> getPracticeProportion(Long schemeId, Long classId) {
        return ResultDto.buildSuccessData(scoreTableService.getPracticeProportion(schemeId, classId));
    }

    /**
     * 获取过程分占比
     *
     * @param schemeId
     * @param classId
     * @return
     */
    @GetMapping("/process-proportion/get")
    public ResultDto<Integer> getProcessProportion(Long schemeId, Long classId) {
        return ResultDto.buildSuccessData(scoreTableService.getProcessProportion(schemeId, classId));
    }

    /**
     * 更新练习分比重
     *
     * @param token
     * @param schemeId
     * @param classId
     * @param proportion
     * @return
     */
    @PostMapping("/update/practice-proportion")
    public ResultDto<?> updatePracticeProportion(@RequestHeader("token") String token,
                                                 @RequestParam Long schemeId,
                                                 @RequestParam Long classId,
                                                 @RequestParam Integer proportion
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return scoreTableService.updatePracticeProportion(schemeId, classId, proportion)
                ? ResultDto.buildSuccessMessage("更新成功")
                : ResultDto.buildSimpleErrorMessage("更新失败");
    }

    /**
     * 更新过程分比重
     *
     * @param token
     * @param schemeId
     * @param classId
     * @param proportion
     * @return
     */
    @PostMapping("/update/process-proportion")
    public ResultDto<?> updateProcessProportion(@RequestHeader("token") String token,
                                                @RequestParam Long schemeId,
                                                @RequestParam Long classId,
                                                @RequestParam Integer proportion
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return scoreTableService.updateProcessProportion(schemeId, classId, proportion)
                ? ResultDto.buildSuccessMessage("更新成功")
                : ResultDto.buildSimpleErrorMessage("更新失败");
    }

    /**
     * 导出excel
     *
     * @param token
     * @param term
     * @param courseId
     * @param schemeId
     * @param classId
     * @param response
     */
    @GetMapping("/excel")
    public void exportToExcel(@RequestHeader("token") String token,
                              @RequestParam String term,
                              @RequestParam Long courseId,
                              @RequestParam Long schemeId,
                              @RequestParam Long classId,
                              HttpServletResponse response
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            throw new RuntimeException("不是教师");
        }
        XSSFWorkbook workbook = scoreTableService.exportToExcel(currentUser.getId(), term, courseId, schemeId, classId);
        String fileName = ExcelUtil.createXlsxFileName();
//        response.setContentType("application/octet-stream");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=utf-8");
        response.setHeader("Content-disposition", "attachment;filename=" + fileName);
        response.setCharacterEncoding("utf-8");
        try {
            response.flushBuffer();
            ServletOutputStream outputStream = response.getOutputStream();
            workbook.write(outputStream);
            outputStream.flush();
            outputStream.close();
            workbook.close();
        } catch (IOException e) {
            log.error("成绩Excel导出异常: {}", e.getMessage());
            throw new RuntimeException("成绩Excel导出异常");
        }
    }

    /**
     * @param vid
     * @param cid
     * @return
     * @description 生成班级成绩正态分布图
     */
    @GetMapping("/visualChart")
    public ResultDto<Map<String, Object>> visualChart(@RequestHeader("token") String token, Long vid, Long cid) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            throw new RuntimeException("不是教师");
        }
        return ResultDto.buildSuccessData(scoreTableService.visualChart(vid, cid));
    }

    // 自动生成文件名，后缀为：.xls
    public synchronized String createFileName() {
        java.util.Date dt = new java.util.Date(System.currentTimeMillis());
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String fileName = fmt.format(dt);
        fileName = fileName + ".xls";
        return fileName;
    }

}
