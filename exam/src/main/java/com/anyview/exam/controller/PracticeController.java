package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.*;
import com.anyview.exam.dto.QrCodeContent;
import com.anyview.entity.Practice;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.PracticeService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.exam.util.ExcelUtils;
import com.anyview.utils.AnyviewSystemUtil;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;

/**
 * @author Makonike
 * @date 2021-11-18 21:00
 **/
@RestController
@RequestMapping("/practice")
@Slf4j
public class PracticeController {

    @Resource
    private PracticeService practiceService;

    /**
     * @param pageable         分页参数
     * @param selectName       模糊查询名称 可能是练习名称/课程名称/班级名称
     * @param sortPropertyName 排序字段名
     * @param sortRule         排序规则
     * @return 分页查询的练习列表
     */
    @GetMapping("/list")
    @ExamControllerLog(description = "分页查询练习列表")
    public ResultDto<AnyviewPageInfo<Practice>> list(AnyviewPageable pageable,
                                                     @RequestParam(value = "selectName", required = false) String selectName,
                                                     @RequestParam(value = "term", required = false) String term,
                                                     @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                                     @RequestParam(value = "sortRule", required = false) String sortRule,
                                                     @RequestParam(value = "showCourse", required = false) Long courseId,
                                                     @RequestParam(value = "showClass", required = false) List<Long> classId,
                                                     @RequestParam(value = "showStatus", required = false) Integer status) {
        // 参数map 这里的map参数为什么是6啊  明明也是要扩容
        Map<String, Object> map = new HashMap<>(6);
        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("showCourse", courseId);
        map.put("showClass", classId);
        map.put("showStatus", status);
        map.put("selectName", selectName);
        // 查看当前学期
        if (term == null || "".equals(term)) {
            map.put("term", AnyviewSystemUtil.getThisTerm());
        }

        if ("所有学期".equals(term)) {
            map.put("term", null);
        } else {
            map.put("term", term);
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();

        //教师只能看自己的，管理员能看本校的
        if (EnumConstants.authorityEnum.teacher.getValue().equals(user.getRoleId())) {
            map.put("createPersonRoleId", user.getRoleId());
            map.put("createPersonId", user.getId());
        }
        map.put("schoolId", user.getSchoolId());
        pageable.setParams(map);
        PageInfo<Practice> byPage = practiceService.findByPage(pageable);
        return ResultDto.buildSuccessData(new AnyviewPageInfo<>(practiceService.findByPage(pageable).getList()));
    }

    /**
     * 获取单个练习信息
     *
     * @param id 需要获取的练习id
     */
    @GetMapping("/operate/{id}")
    @ExamControllerLog(description = "不忽视状态删除练习")
    public ResultDto<?> get(@PathVariable("id") Long id) {
        return practiceService.getOne(id);
    }

    /**
     * 已进行的练习不可被删除
     *
     * @param id 需要删除的练习id
     */
    @DeleteMapping("/operate/{id}")
    @ExamControllerLog(description = "不忽视状态删除练习")
    public ResultDto<?> delete(@PathVariable("id") Long id) {
        return practiceService.deletePractice(id, false);
    }

    /**
     * @param id 需要删除的练习id
     */
    @DeleteMapping("/operate/nocheck/{id}")
    @ExamControllerLog(description = "忽略状态删除练习")
    public ResultDto<?> deleteAndNoCheck(@PathVariable("id") Long id) {
        return practiceService.deletePractice(id, true);
    }

    /**
     * @param practice 练习实体
     */
    @PostMapping("/operate")
    @ExamControllerLog(description = "添加练习")
    public ResultDto<?> add(@RequestBody Practice practice) {
        return practiceService.addPractice(practice);
    }

    /**
     * @param practice 练习
     */
    @PutMapping("/operate")
    @ExamControllerLog(description = "更改练习")
    public ResultDto<?> update(@RequestBody Practice practice) {
        return practiceService.updatePractice(practice);
    }

    /**
     * @param practice 练习
     */
    @PutMapping("/publish")
    @ExamControllerLog(description = "发布练习, 指定结束时间")
    public ResultDto<?> publishPractice(@RequestBody Practice practice) {
        return practiceService.publishPractice(practice);
    }


    /**
     * @param practiceId 练习id
     */
    @PutMapping("/stop/{practiceId}")
    @ExamControllerLog(description = "手动结束练习")
    public ResultDto<?> stopPractice(@PathVariable("practiceId") Long practiceId) {
        return practiceService.finishPractice(practiceId);
    }

    /**
     * @param practice 练习实体
     * @return resultDto
     */
    @PutMapping("/delay")
    @ExamControllerLog(description = "延迟练习时长")
    public ResultDto<?> delayPractice(@RequestBody Practice practice) {
        return practiceService.delayPractice(practice);
    }

    /**
     * @param practiceScoreDto 练习题分数dto
     * @return resultDto
     */
    @PostMapping("/score")
    @ExamControllerLog(description = "教师为单题赋分")
    public ResultDto<?> updateScore(@RequestBody PracticeScoreDto practiceScoreDto) {
        return practiceService.updatePracticeScore(practiceScoreDto);
    }

    /**
     * @param practiceId 练习id
     * @return resultDto
     */
    @GetMapping("/get/correct/{practiceId}")
    @ExamControllerLog(description = "返回批改数据列表")
    public ResultDto<?> practiceCorrect(@PathVariable("practiceId") Long practiceId,
                                        @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                        @RequestParam(value = "sortRule", required = false) String sortRule) {
        return practiceService.getCorrectList(practiceId, sortPropertyName, sortRule);
    }

    /***
     * @param examCorrectExcelDataDtoList   需要导出表格数据的
     * @param flag   导出excel的内容,0为成绩,1为完成题目数
     * @param response  当前http响应
     * @throws IOException IOException
     */
    @PostMapping("/download")
    @ExamControllerLog(description = "导出练习信息")
    public void download(@RequestBody List<ExamCorrectExcelDataDto> examCorrectExcelDataDtoList,
                         @RequestParam(defaultValue = "0") int flag,
                         HttpServletResponse response) throws IOException {
        // 只需要 班级 || 学号 || 姓名 || xxx第1章作业(作业名) || xxx第二章作业(作业名) || 总成绩
        //                          >> 每人、每次作业总分
        // 本地map存储，筛选每个学生的信息，get后向里添加。一次练习得新添加一个格
        List<Map<String, Object>> mapList = practiceService.solveExcelData(examCorrectExcelDataDtoList, flag);
        response.setContentType("application/octet-stream");
        response.setHeader("Content-disposition", "attachment;filename=practiceSituation.xlsx");
        response.flushBuffer();
        ServletOutputStream outputStream = response.getOutputStream();
        //导出excel
        Workbook workbook = ExcelUtils.exportToExcel(mapList, 1);
        workbook.write(outputStream);
        outputStream.flush();
        outputStream.close();
        ExcelUtils.close(workbook);
    }

    /***
     * @param qrCodeContent 二维码参数
     */
    @PostMapping("/qrcode")
    @ExamControllerLog(description = "导出练习信息")
    public void getQrCode(@RequestBody QrCodeContent qrCodeContent,
                          HttpServletRequest httpServletRequest,
                          HttpServletResponse httpServletResponse) {
        //配置响应头
        new QrCodeContent();
        String extension = FilenameUtils.getExtension("qrCode.png");
        String mimeType = httpServletRequest.getSession().getServletContext().getMimeType("." + extension);
        httpServletResponse.setHeader("content-type", mimeType);
        ServletOutputStream servletOutputStream = null;
        try {
            servletOutputStream = httpServletResponse.getOutputStream();
            practiceService.getQrCode(qrCodeContent.getPrefixUrl(), qrCodeContent.getPracticeId(), servletOutputStream);
        } catch (IOException ex) {
            ex.printStackTrace();
        } finally {
            if (servletOutputStream != null) {
                try {
                    servletOutputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * 根据练习id ,班级id , 题目id 查询学生做题结果(选择题)
     *
     * @param practiceId         练习id
     * @param classIds           班级id
     * @param practiceQuestionId 题目id
     * @return 各个选项选择人数及学生信息，未提交人数及学生信息
     */
    @GetMapping("/practice-problem/getSubmitInfo")
    public ResultDto<?> getPrSubmitInfo(@RequestParam Long practiceId,
                                        @RequestParam Long[] classIds,
                                        @RequestParam Long practiceQuestionId) {
        return practiceService.getPrSubmitInfo(practiceId, classIds, practiceQuestionId);
    }

    /**
     * 可视化-饼状图-显示练习(书面作业)下的未提交人数 / 已提交人数
     * @param practiceId 练习id
     * @param classIds 班级id
     * @return
     */
    @GetMapping("/visual/percentage")
    public ResultDto<?> visualPercentage(Long practiceId, Long[] classIds) {
        return practiceService.getPracticePercentage(practiceId,classIds);
    }

    /**
     * 可视化-学生做题数据(学生角度)
     * @param courseId 课程id
     * @param classIds 班级id
     * @return
     */
    @GetMapping("/visual/studentExerciseData")
    public ResultDto<?> visualStudentExerciseData(@RequestParam Long courseId,@RequestParam Long[] classIds,@RequestParam String term) {
        return practiceService.getStudentExerciseData(courseId,classIds,term);
    }

    /**
     * 可视化-学生做题数据(学生角度)
     * @param courseId 课程id
     * @param classIds 班级id
     * @return
     */
    @GetMapping("/visual/practiceExerciseData")
    public ResultDto<?> visualPracticeExerciseData(@RequestParam Long courseId,@RequestParam Long[] classIds,@RequestParam String term) {
        return practiceService.getPracticeExerciseData(courseId,classIds,term);
    }

}
