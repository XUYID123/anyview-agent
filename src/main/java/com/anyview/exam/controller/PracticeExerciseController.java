package com.anyview.exam.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.*;
import com.anyview.entity.PracticeQuestionExercise;
import com.anyview.exam.exception.ExamControllerLog;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.exam.service.PracticeQuestionService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.utils.AnyviewSystemUtil;
import org.apache.commons.io.FilenameUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生练习相关的controller
 * @author Makonike
 * @date 2021-11-21 12:19
 **/
@RestController
@RequestMapping("/practice/exercise")
public class PracticeExerciseController {

    @Resource
    private PracticeExerciseService practiceExerciseService;

    @Resource
    private PracticeQuestionService practiceQuestionService;

    /**
     * 可根据课程筛选
     * @param pageable 分页包装数据
     * @param courseId 课程id
     * @param sortPropertyName 排序字段
     * @param sortRule 排序规则
     * @return 学生自己的练习
     */
    @GetMapping("/list")
    @ExamControllerLog(description = "学生查询自己的练习")
    public ResultDto<AnyviewPageInfo<?>> list(AnyviewPageable pageable,
                                                     @RequestParam(value = "term", required = false) String term,
                                                     @RequestParam(value = "showCourse", required = false) Long courseId,
                                                     @RequestParam(value = "showClass", required = false) Long classId,
                                                     @RequestParam(value = "showStatus", required = false) Integer status,
                                                     @RequestParam(value = "sortPropertyName", required = false) String sortPropertyName,
                                                     @RequestParam(value = "sortRule", required = false) String sortRule){
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        Map<String, Object> map = new HashMap<>(4);

        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        map.put("showCourse", courseId);
        map.put("showClass", classId);
        map.put("showStatus", status);
        map.put("studentId", user.getId());
        if(term == null || "".equals(term)){
            map.put("term", AnyviewSystemUtil.getThisTerm());
        }

        if ("所有学期".equals(term)){
            map.put("term", null);
        } else {
            map.put("term", term);
        }
        pageable.setParams(map);
        return ResultDto.buildSuccessData(new AnyviewPageInfo<>(practiceExerciseService.findStudentPracticeList(pageable).getList()));
    }

    /**
     * @param practiceQuestionExerciseDto 练习答案dto
     */
    @PostMapping("/submit")
    @ExamControllerLog(description = "学生提交练习")
    public ResultDto<?> submit(@RequestBody PracticeQuestionExerciseDto practiceQuestionExerciseDto){
        Long studentId = ExamApplicationHelper.getCurrentUserInfo().getId();
        return practiceExerciseService.submit(practiceQuestionExerciseDto.getPracticeId(),
                practiceQuestionExerciseDto.getPracticeQuestionExercises(),
                studentId);
    }

    /**
     * @param practiceId 练习id
     * @return 某个学生某个练习的答案 > 包括练习题关系
     */
    @GetMapping("/get/exercise/{practiceId}")
    @ExamControllerLog(description = "获取某个学生某个练习的答案")
    public ResultDto<List<PracticeQuestionExercise>> getExerciseList(@PathVariable("practiceId") Long practiceId, @RequestHeader("token") String token){
        Long studentId = ExamApplicationHelper.getCurrentUserInfo().getId();
        return ResultDto.buildSuccessData(practiceExerciseService.getList(practiceId, studentId));
    }

    /**
     * @param practiceId 练习id
     * @return 练习题列表
     */
    @GetMapping("/get/question/{practiceId}")
    @ExamControllerLog(description = "根据练习id获取练习题列表")
    public ResultDto<PracticeQuestionInfo> getPracticeQuestionList(@PathVariable("practiceId") Long practiceId){
        return ResultDto.buildSuccessData(practiceQuestionService.getById(practiceId, false));
    }

    @GetMapping("/get/score/{practiceId}")
    @ExamControllerLog(description = "获取自己的分数表")
    public ResultDto<?> getScore(@PathVariable("practiceId") Long practiceId){
        return practiceExerciseService.getScoreInfo(practiceId);
    }

    /**
     * @param practiceId 练习id
     * @return 状态码
     */
    @GetMapping("/get/status/{practiceId}")
    @ExamControllerLog(description = "获取练习状态")
    public ResultDto<?> getPracticeStatus(@PathVariable("practiceId") Long practiceId){
        return practiceExerciseService.getPracticeStatus(practiceId);
    }

    /**
     * 为填空题上传附件
     * @param file       文件
     * @param contentId  练习内容id
     * @return 响应
     */
    @RequestMapping(value = "/file",method={RequestMethod.PUT,RequestMethod.POST})
    public ResultDto<?> saveFile(@RequestParam("file") MultipartFile file, @RequestParam("contentId") Long contentId) {
        UserInfo userInfo = ExamApplicationHelper.getCurrentUserInfo();
        return practiceExerciseService.saveAttachmentForContent(contentId, file, userInfo);
    }

    @GetMapping("/file/all/{practiceId}")
    public ResultDto<?> getArchiveForPractice(@PathVariable("practiceId") Long practiceId) {
        UserInfo userInfo = ExamApplicationHelper.getCurrentUserInfo();
        return practiceExerciseService.getArchiveForPractice(practiceId, userInfo);
    }

    @GetMapping("/file/single/{contentId}")
    public ResultDto<?> getArchiveForExercise(@PathVariable("contentId") Long contentId) {
        UserInfo userInfo = ExamApplicationHelper.getCurrentUserInfo();
        return practiceExerciseService.getArchiveForExercise(contentId, userInfo);
    }

    @GetMapping("/file/single/{contentId}/{studentId}")
    public ResultDto<?> getArchiveForExercise(@PathVariable("contentId") Long contentId
                                            , @PathVariable("studentId") Long studentId) {
        UserInfo userInfo = new UserInfo();
        userInfo.setRoleId(EnumConstants.authorityEnum.student.getValue());
        userInfo.setId(studentId);
        return practiceExerciseService.getArchiveForExercise(contentId, userInfo);
    }

    @DeleteMapping("/file/{time}/{fileName}")
    public ResultDto<?> deleteFile(@PathVariable("time") String time, @PathVariable("fileName")String fileName){
        return practiceExerciseService.deleteArchive(time, fileName);
    }

    @PostMapping("/file/{time}/{fileName}")
    public void readFile(@PathVariable("fileName") String fileName,
                         @PathVariable("time") String time,
                         HttpServletRequest httpServletRequest,
                         HttpServletResponse httpServletResponse) {
        //配置响应头
        String extension = FilenameUtils.getExtension(fileName);
        String mimeType = httpServletRequest.getSession().getServletContext().getMimeType("." + extension);
        httpServletResponse.setHeader("content-type", mimeType);
        ServletOutputStream servletOutputStream = null;
        try {
            servletOutputStream = httpServletResponse.getOutputStream();
            practiceExerciseService.readFile(time, fileName, servletOutputStream);
        } catch (IOException ex) {
            ex.printStackTrace();
        }finally {
            if (servletOutputStream != null) {
                try {
                    servletOutputStream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

}
