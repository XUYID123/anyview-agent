package com.anyview.exercise.controller;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.ResultDto;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exercise.bo.ExerciseScoreUpdateBo;
import com.anyview.exercise.dto.ExerciseDetailDto;
import com.anyview.exercise.dto.HomeworkExcelDataDto;
import com.anyview.exercise.dto.HomeworkExportWay;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.*;
import com.anyview.exercise.util.*;
import com.anyview.utils.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author ljr
 * @description: 批改作业
 * @create:
 */
@Slf4j
@RestController
@RequestMapping("/ExerciseCorrect")
public class ExerciseCorrectController {

    @Autowired
    private ClassService classService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private SchemeService schemeService;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

    @Autowired
    private CourseArrangeService courseArrangeService;

    @Autowired
    private CommonService commonService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private CourseService courseService;

    /**
     * 降序
     */
    private final String SORT_DESC = "desc";

    private final String ALL_TERM = "全部学期";

    /**
     * 根据参数token去识别教师,然后获取到这个教师截止到当前学期的所有课程安排涉及的学期列表
     *
     * @param token 请求头
     * @return 学期列表
     */
    @GetMapping("/list/term")
    public ResultDto<?> termListOfTeacher(@RequestHeader("token") String token) {
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(JwtUtil.getCurrentUser(token).getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        return ResultDto.buildSuccessData(courseArrangeAndSchemeService.termListOfTeacher(JwtUtil.getCurrentUser(token).getId()));
    }

    /**
     * 根据token里教师id, 获取其相关的有课程安排的作业表列表
     *
     * @param token            请求头
     * @param term             学期. null: 当前学期, "全部学期": 全部学期, 其他: 指定学期
     * @param search           模糊查询: 作业表名, 课程
     * @param pageNumber       页码
     * @param pageSize         分页大小
     * @param sortPropertyName 排序名
     * @param sortRule         排序规则
     * @return map:作业表列表、学期
     */
    @GetMapping("/list/homework")
    public ResultDto<?> homeworkListOfTeacher(@RequestHeader("token") String token,
                                              String term,
                                              String search,
                                              String sortPropertyName,
                                              String sortRule,
                                              Integer pageNumber,
                                              Integer pageSize
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        // 教师权限
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(currentUser.getRoleId())) {
            return ExerciseHelper.notPermission();
        }
        // 参数处理
        // 转化term
        term = commonService.getTerm(term);
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        return ResultDto.buildSuccessData(schemeService.homeworkListOfTeacher(currentUser.getId(), term, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 根据教师id和作业表id, 获取作业表的全部题目数据.
     * 数据包括教师的作业表下, 其相关班级学生的做题结果总结:
     * 已完成人数, 平均编译正确/错误次数, 平均运行正确/错误次数, 平均做题时长
     *
     * @param token            请求头
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param term             学期
     * @param search           模糊查询: 题目编号, 题目简介
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 题目数据总结列表
     */
    @GetMapping("/list/problem-data")
    public ResultDto<?> problemDataListOfHomework(@RequestHeader("token") String token,
                                                  Long teacherId,   // 管理传参
                                                  Long courseId,    // 教师必传
                                                  @RequestParam Long schemeId,
                                                  @RequestParam String term,
                                                  String search,
                                                  String sortPropertyName,
                                                  String sortRule,
                                                  Integer pageNumber,
                                                  Integer pageSize
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        // 教师权限
        if (role.isTeacher()) {
            return ResultDto.buildSuccessData(exerciseService.problemDataListOfHomework(currentUser.getId(), courseId, schemeId, term, search, sortPropertyName, sortRule, pageNumber, pageSize));
        }
        // 管理员权限
        if (role.isManager()) {
            return ResultDto.buildSuccessData(exerciseService.problemDataListOfHomework(teacherId, courseId, schemeId, term, search, sortPropertyName, sortRule, pageNumber, pageSize));
        }
        // 学生权限
        Long classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
        return ResultDto.buildSuccessData(exerciseService.problemDataListOfStudent(null, term, courseId, schemeId, classId, currentUser.getId(), search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 获取题目
     * 现在只包括: 题目内容, 题目标准答案
     *
     * @param token     请求头
     * @param problemId 题目id
     * @return 题目（只包含部分属性）
     */
    @GetMapping("/problem")
    public ResultDto<?> getProblem(@RequestHeader("token") String token, @RequestParam Long problemId) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        return ResultDto.buildSuccessData(questionService.findByProblemId(problemId));
    }

    /**
     * 指定教师、作业表下，相关班级列表
     *
     * @param token    请求头
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @return 班级列表
     */
    @GetMapping("/list/homework-class")
    public ResultDto<?> classListOfHomework(@RequestHeader("token") String token,
                                            Long teacherId, // 管理传参
                                            Long courseId,  // 教师必传
                                            @RequestParam String term,
                                            @RequestParam Long schemeId
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        // 教师权限
        if (role.isTeacher()) {
            return ResultDto.buildSuccessData(courseArrangeAndSchemeService.classListOfScheme(currentUser.getId(), courseId, schemeId, term));
        }
        // 管理权限
        if (role.isManager()) {
            return ResultDto.buildSuccessData(courseArrangeAndSchemeService.classListOfScheme(teacherId, courseId, schemeId, term));
        }
        throw new RuntimeException("权限不足");
    }

    /**
     * 指定教师、作业表、题目、班级下，学生的做题数据列表
     *
     * @param token            请求头
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param problemId        题目id
     * @param classId          班级id
     * @param term             学期. null: 当前学期, "全部学期": 全部学期, 其他: 指定学期
     * @param search           模糊查询：班级名，学号，姓名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 学生做题数据列表
     */
    @GetMapping("/list/problem/student-data")
    public ResultDto<?> studentDataListOfProblem(@RequestHeader("token") String token,
                                                 Long teacherId,
                                                 Long courseId,
                                                 @RequestParam Long schemeId,
                                                 @RequestParam Long problemId,
                                                 @RequestParam String term,
                                                 Long classId,
                                                 String search,
                                                 String sortPropertyName,
                                                 String sortRule,
                                                 Integer pageNumber,
                                                 Integer pageSize
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        // 教师权限
        if (role.isTeacher()) {
            return ResultDto.buildSuccessData(exerciseService.studentDataListOfProblem(currentUser.getId(), courseId, schemeId, problemId, classId, term, search, sortPropertyName, sortRule, pageNumber, pageSize));
        }
        // 管理权限
        if (role.isManager()) {
            AnyviewPageInfo<ExerciseDetail> pageInfo = exerciseService.studentDataListOfProblem(teacherId, courseId, schemeId, problemId, classId, term, search, sortPropertyName, sortRule, pageNumber, pageSize);
            for (ExerciseDetail exerciseDetail : pageInfo.getList()) {
                // 不可修改
                exerciseDetail.setProcessReadOnly(0);
                exerciseDetail.setQualityReadOnly(0);
            }
            return ResultDto.buildSuccessData(pageInfo);
        }
        throw new RuntimeException("权限不足");
    }

    /**
     * 指定教师、作业表下，相关班级的每个章节数据总结列表
     *
     * @param term             学期. null: 当前学期, "全部学期": 全部学期, 其他: 指定学期
     * @param courseId         课程id
     * @param schemeId         作业表id
     * @param proportion       百分之proportion的学生已完成题数
     * @param search           模糊查询：班级名
     * @param sortPropertyName 排序关键字
     * @param sortRule         排序规则
     * @param pageNumber       分页的页码
     * @param pageSize         分页的大小
     * @return 班级数据总结列表
     */
    @GetMapping("/list/class-data")
    public ResultDto<?> classDataListOfHomework(Long teacherId,
                                                @RequestParam String term,
                                                Long courseId,
                                                @RequestParam Long schemeId,
                                                @RequestParam Integer proportion,
                                                String search,
                                                String sortPropertyName,
                                                String sortRule,
                                                Integer pageNumber,
                                                Integer pageSize
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        return ResultDto.buildSuccessData(exerciseService.classDataListOfHomework(teacherId, courseId, schemeId, term, proportion, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 指定教师、作业表下，选定班级的平均数据
     *
     * @param token    请求头
     * @param schemeId 作业表id
     * @param classIds 班级id数组
     * @return 平均值
     */
    @GetMapping("/class-data")
    public ResultDto<?> classDataAvg(@RequestHeader("token") String token,
                                     Long teacherId,
                                     @RequestParam String term,
                                     Long courseId,
                                     @RequestParam Long schemeId,
                                     @RequestParam Long[] classIds) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        List<Long> classIdList = new ArrayList<>(classIds.length);
        Collections.addAll(classIdList, classIds);
        // 教师权限
        if (role.isTeacher()) {
            return ResultDto.buildSuccessData(exerciseService.classDataAvg(currentUser.getId(), term, courseId, schemeId, classIdList));
        }
        if (role.isManager()) {
            return ResultDto.buildSuccessData(exerciseService.classDataAvg(teacherId, term, courseId, schemeId, classIdList));
        }
        throw new RuntimeException("权限不足");
    }

    /**
     * 指定作业表、班级下的学生列表
     *
     * @param token
     * @param schemeId         作业表id
     * @param classIds         班级id
     * @param search           模糊查询：班级、学号、姓名
     * @param sortPropertyName
     * @param sortRule
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/list/homework/student-data")
    public ResultDto<?> studentDataListOfHomework(@RequestHeader("token") String token,
                                                  Long teacherId,
                                                  @RequestParam String term,
                                                  Long courseId,
                                                  @RequestParam Long schemeId,
                                                  @RequestParam Long[] classIds,
                                                  String search,
                                                  String sortPropertyName,
                                                  String sortRule,
                                                  Integer pageNumber,
                                                  Integer pageSize
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        List<Long> classIdList = new ArrayList<>(classIds.length);
        Collections.addAll(classIdList, classIds);
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        return ResultDto.buildSuccessData(exerciseService.studentDataListOfHomework(teacherId, term, courseId, schemeId, classIdList, search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 指定作业表、班级、学生下的题目做题列表
     *
     * @param schemeId         作业表id
     * @param classId          班级id
     * @param studentId        学生id
     * @param search           模糊查询：章节，题目编号，题目简介
     * @param sortPropertyName 排序字段名
     * @param sortRule         排序规则 asc || desc
     * @param pageNumber       当前页号
     * @param pageSize         页大小
     * @return 题目数据
     */
    @GetMapping("/list/student/problem-data")
    public ResultDto<?> problemDataListOfStudent(Long teacherId,
                                                 Long courseId,
                                                 @RequestParam String term,
                                                 @RequestParam Long schemeId,
                                                 @RequestParam Long classId,
                                                 @RequestParam Long studentId,
                                                 String search,
                                                 String sortPropertyName,
                                                 String sortRule,
                                                 Integer pageNumber,
                                                 Integer pageSize
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        // 参数处理
        if ("".equals(search)) {
            search = null;
        }
        if ("".equals(sortPropertyName)) {
            sortPropertyName = null;
        }
        teacherId = role.isTeacher() ? currentUser.getId() : teacherId;
        AnyviewPageInfo<StuExerciseDetail> pageInfo = exerciseService.problemDataListOfStudent(teacherId, term, courseId, schemeId, classId, studentId, search, sortPropertyName, sortRule, pageNumber, pageSize);
        if (role.isManager()) {
            for (StuExerciseDetail stuExerciseDetail : pageInfo.getList()) {
                stuExerciseDetail.setProcessReadOnly(0);
                stuExerciseDetail.setQualityReadOnly(0);
            }
        }
        return ResultDto.buildSuccessData(pageInfo);
    }

    /**
     * 作业表图形概况
     *
     * @param token      请求头
     * @param term       学期
     * @param courseId   课程id
     * @param schemeId   作业表id
     * @param classId    班级id数组
     * @param proportion 百分之几的学生完成
     * @return ResultDto<?>
     */
    @GetMapping("/visualChart/scheme")
    public ResultDto<?> visualSchemeTable(@RequestHeader("token") String token,
                                          Long teacherId,
                                          Long courseId,
                                          @RequestParam String term,
                                          @RequestParam Long schemeId,
                                          @RequestParam Long[] classId,
                                          @RequestParam Integer proportion
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        List<Long> classIds = Arrays.asList(classId);
        return ResultDto.buildSuccessData(exerciseService.visualScheme(schemeId, classIds, proportion));
    }

    /**
     * 作业表每一章的图形概况
     *
     * @param token    请求头
     * @param term     学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId  合班id数组
     * @param chapter  第几章
     * @return ResultDto<?>
     */
    @GetMapping("/visualChart/schemeChapter")
    public ResultDto<?> visualSchemeChapter(@RequestHeader("token") String token,
                                            Long teacherId,
                                            Long courseId,
                                            @RequestParam String term,
                                            @RequestParam Long schemeId,
                                            @RequestParam Long[] classId,
                                            @RequestParam Integer chapter
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        List<Long> classIds = Arrays.asList(classId);
        return ResultDto.buildSuccessData(exerciseService.visualSchemeChapter(schemeId, classIds, chapter));
    }

    /**
     * 评小题分 此时scoreTable是以求平均值规则计算
     * @return java.lang.Long
     */
    @PutMapping("/updateScore")
    public ResultDto<?> updateScore(@RequestHeader("token") String token, ExerciseScoreUpdateBo exerciseScoreUpdateBo) {
        Long eid = exerciseScoreUpdateBo.getEid();
        Float score = exerciseScoreUpdateBo.getScore();
        Integer type = exerciseScoreUpdateBo.getType();
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        log.info("eid: {}, score: {}, type: {}", eid, score, type);
        if (!EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            throw new RuntimeException("不是教师");
        }
        return exerciseService.updateScore(eid, score, type) > 0 ? ResultDto.buildSuccessMessage("成功更新") : ResultDto.buildSuccessMessage("更新失败");
    }

    /**
     * 指定教师, 作业表, 相关班级里学生在这道题的做题数据总结
     *
     * @param token     请求头
     * @param courseId  课程id
     * @param schemeId  作业表id
     * @param term      学期
     * @param problemId 题目id
     * @return 全部/已完成的学生的平均编译正确/错误次数, 平均运行正确/错误次数, 平均做题时长
     */
    @GetMapping("/problem-data")
    public ResultDto<?> problemDataAvg(@RequestHeader("token") String token,
                                       Long teacherId,
                                       Long courseId,
                                       @RequestParam Long schemeId,
                                       @RequestParam String term,
                                       @RequestParam Long problemId
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        // 教师权限
        if (currentUser.isTeacher()) {
            return ResultDto.buildSuccessData(exerciseService.problemDataAvg(currentUser.getId(), courseId, schemeId, term, problemId, null));
        }
        // 管理权限
        if (currentUser.isManager()) {
            return ResultDto.buildSuccessData(exerciseService.problemDataAvg(teacherId, courseId, schemeId, term, problemId, null));
        }
        // 学生权限
        Long classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
        return ResultDto.buildSuccessData(exerciseService.problemDataAvg(null, courseId, schemeId, term, problemId, classId));
    }

    /**
     * 学生个人图形概况 -- new
     *
     * @param token
     * @param teacherId
     * @param courseId
     * @param term
     * @param schemeId
     * @param classId
     * @param studentId
     * @return
     */
    @GetMapping("/stu/visualChart/stuDetail")
    public ResultDto<?> visualStuDetailByStu(@RequestHeader("token") String token,
                                             Long teacherId,
                                             Long courseId,
                                             @RequestParam String term,
                                             @RequestParam Long schemeId,
                                             Long classId,
                                             Long studentId
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (currentUser.isStudent()) {
            classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
            studentId = currentUser.getId();
        }
        return ResultDto.buildSuccessData(exerciseService.visualStuDetail(schemeId, classId, studentId));
    }

    /**
     * 学生个人章节图形概况 -- new
     *
     * @param token
     * @param teacherId
     * @param courseId
     * @param term
     * @param schemeId
     * @param classId
     * @param studentId
     * @param chapter
     * @return [题目ID, 题目名称, 个人xxx, 合班平均xxx]
     * 其中xxx是：编译正确次数，编译错误次数，运行正确次数，运行错误次数，完成时间
     */
    @GetMapping("/stu/visualChart/stuChapter")
    public ResultDto<?> visualStuChapterByStu(@RequestHeader("token") String token,
                                              Long teacherId,
                                              Long courseId,
                                              @RequestParam String term,
                                              @RequestParam Long schemeId,
                                              Long classId,
                                              Long studentId,
                                              @RequestParam Integer chapter
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (currentUser.isStudent()) {
            classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
            studentId = currentUser.getId();
        }
        return ResultDto.buildSuccessData(exerciseService.visualStuChapter(schemeId, classId, studentId, chapter));
    }

    /**
     * 学生个人图形概况
     *
     * @return
     */
    @GetMapping("/visualChart/stuDetail")
    public ResultDto<?> visualStuDetail(Long teacherId,
                                        Long courseId,
                                        @RequestParam String term,
                                        @RequestParam Long schemeId,
                                        @RequestParam Long classId,
                                        @RequestParam Long studentId
    ) {
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        return ResultDto.buildSuccessData(exerciseService.visualStuDetail(schemeId, classId, studentId));
    }

    /**
     * 学生个人章节图形概况
     *
     * @return [题目ID, 题目名称, 个人xxx, 合班平均xxx]
     * 其中xxx是：编译正确次数，编译错误次数，运行正确次数，运行错误次数，完成时间
     * @Param chapter
     */
    @GetMapping("/visualChart/stuChapter")
    public ResultDto<?> visualStuChapter(@RequestHeader("token") String token,
                                         Long teacherId,
                                         Long courseId,
                                         @RequestParam String term,
                                         @RequestParam Long schemeId,
                                         @RequestParam Long classId,
                                         @RequestParam Long studentId,
                                         @RequestParam Integer chapter
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        return ResultDto.buildSuccessData(exerciseService.visualStuChapter(schemeId, classId, studentId, chapter));
    }

    /**
     * 保存教师的评语
     *
     * @param token   请求头
     * @param eid     做题数据的id
     * @param comment 教师的评语字符串
     * @return 是否保存成功
     */
    @PostMapping("/saveComment")
    public ResultDto<?> saveComment(@RequestHeader("token") String token,
                                    Long eid,
                                    String comment
    ) {
        // 将comment从字符串转为xml，再转为字符串
        XmlUtil xmlUtil = new XmlUtil();
        Exercise exercise = new Exercise();
        exercise.setEid(eid);
        exercise.setComment(xmlUtil.convertToXmlText("ecomment", comment));
        return exerciseService.update(exercise) > 0
                ? ResultDto.buildSuccessMessage("保存成功")
                : ResultDto.buildSimpleErrorMessage("保存失败");
    }

    /***
     * @param homeworkExcelDataDto   需要导出表格数据的
     * @param response  当前http响应
     * @throws IOException IOException
     */
    @PostMapping("/homework/download")
    public void download(@RequestBody HomeworkExcelDataDto homeworkExcelDataDto, HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        // 在组excel表前需要先对前端传过来的数据进行一下校验
        checkParams(homeworkExcelDataDto);

        List<Map<String, Object>> homeworkParamList = Collections.synchronizedList(new ArrayList<>());

        // 将每个班级数据都分开来，后面再进行一个一个组表
        homeworkExcelDataDto.getClassIds().forEach(classId -> {
            // 班级数据
            List<ClassEntity> classList = new ArrayList<>(1);
            classList.add(classService.find(classId));

            // 班级学生数据
            Map<Long, List<Student>> classStudentMap = new HashMap<>(1);
            classStudentMap.put(classId, studentService.findListByClassId(classId));
            // 组表数据(单个表)
            homeworkParamList.add(getHomeworkData(homeworkExcelDataDto, classList, classStudentMap));
        });

        // 根据token获取教师姓名，拼接文件名需要
        String token = request.getHeader("token");
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        String  teacherName = currentUser.getName();

        // 获取导出的方式，拼接文件名需要
        String exportWay;
        switch (homeworkExcelDataDto.getWay()) {
            case HomeworkExportWay.EXPORT_BY_DATE:
                exportWay = "按日导出";
                break;
            case HomeworkExportWay.EXPORT_BY_WEEK:
                exportWay = "按周导出";
                break;
            case HomeworkExportWay.EXPORT_BY_MONTH:
                exportWay = "按月导出";
                break;
            case HomeworkExportWay.EXPORT_BY_DIY:
                exportWay = "按自定义导出(每" + homeworkExcelDataDto.getDays() + "天)";
                break;
            default:
                throw new DataSimpleException("选择导出方式的参数出错");
        }

        // 获取课程的名称，拼接文件名需要
        Course course = courseService.find(homeworkExcelDataDto.getCourseId());
        String courseName = course.getName();

        // 拼接文件名
        String fileName = teacherName + "-" + courseName + "-" + exportWay + ".xlsx";

        response.setContentType("application/octet-stream");
        response.setHeader("Content-disposition", "attachment;filename=" + fileName);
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
     * 校验作业表数据导出功能前端传来的数据是否合理
     * @return
     */
    private void checkParams(HomeworkExcelDataDto homeworkExcelDataDto){

        int way = homeworkExcelDataDto.getWay();
        int days = homeworkExcelDataDto.getDays();
        if(way < HomeworkExportWay.EXPORT_BY_DATE || way > HomeworkExportWay.EXPORT_BY_DIY){
            throw new DataSimpleException("选择导出方式的参数出错");
        }

        if(way == HomeworkExportWay.EXPORT_BY_DIY && days <= 0){
            throw new DataSimpleException("选择自定义导出方式却没有指定导出周期");
        }

        Date startTime = homeworkExcelDataDto.getStartTime();
        Date endTime = homeworkExcelDataDto.getEndTime();

        if(startTime.after(endTime)){
            throw new DataSimpleException("开始时间应该在结束时间之前");
        }

        Date date = new Date();
        if(endTime.after(date)){
            throw new DataSimpleException("结束时间应该在系统当前时间之前");
        }

        Calendar calendar = new GregorianCalendar();
        calendar.setTime(startTime);
        int weekDay = calendar.get(Calendar.DAY_OF_WEEK) - 1;
        if(way == HomeworkExportWay.EXPORT_BY_WEEK && weekDay != 1){
            throw new DataSimpleException("按周导出，但是开始时间不在周一");
        }

        Long vId = homeworkExcelDataDto.getVId();
        Long courseId = homeworkExcelDataDto.getCourseId();
        List<Long> classIds = homeworkExcelDataDto.getClassIds();

        // 所选中的班级是否是该课程下的班级
        Map<String,Object> courseClassParams = new HashMap<>(2);
        courseClassParams.put("courseId",courseId);

        List<CourseArrange> courseArrangeList = courseArrangeService.findList(courseClassParams);
        Set<Long> tempClassIds = new HashSet<>();
        for (CourseArrange courseArrange : courseArrangeList) {
            Long classId = courseArrange.getClassId();
            tempClassIds.add(classId);
        }
        for (Long classId : classIds) {
            if(!tempClassIds.contains(classId)){
                throw new DataSimpleException("所选中的班级和该课程不符");
            }
        }

        // 校验所选中的作业表和课程的关系
        // 先找到课程编排id，然后拿着课程编排id去课程编排-作业表查询出作业表，然后判断所选中的作业表是否在查询出来的作业表里面

        // 根据课程id和班级id去查询课程编排id
        Map<String,Object> courseArrangeParams = new HashMap<>(2);
        courseArrangeParams.put("courseId",courseId);
        Set<Long> tempSchemeIds = new HashSet<>();
        for (Long classId : classIds) {
            courseArrangeParams.put("classId",classId);
            List<CourseArrange> courseArranges = courseArrangeService.findList(courseArrangeParams);

            for (CourseArrange courseArrange : courseArranges) {
                Long id = courseArrange.getId();

                // 根据课程编排id查询出作业表
                Map<String,Object> schemeParams = new HashMap<>(1);
                schemeParams.put("courseArrangeId",id);
                List<CourseArrangeAndScheme> courseArrangeAndSchemeServiceList = courseArrangeAndSchemeService.findList(schemeParams);
                for (CourseArrangeAndScheme courseArrangeAndScheme : courseArrangeAndSchemeServiceList) {
                    Long schemeId = courseArrangeAndScheme.getSchemeId();
                    tempSchemeIds.add(schemeId);
                }
            }
        }
        if(!tempSchemeIds.contains(vId)){
            throw new DataSimpleException("所选中的作业表和该课程不符");
        }
    }



    /**
     * 获取作业数据
     */
    private Map<String, Object> getHomeworkData(HomeworkExcelDataDto homeworkExcelDataDto, List<ClassEntity> classList,
                                                Map<Long, List<Student>> classStudentMap) {
        Map<String, Object> res = new HashMap<>(14);
        //表格数据
        List<ExerciseDetailDto> exerciseDetailDtoList = new ArrayList<>();

        //学生数据查询参数
        Map<String, Object> params = new HashMap<>(3);
        params.put("vid", homeworkExcelDataDto.getVId());

        for (ClassEntity classEntity : classList) {
            params.put("cid", classEntity.getId());
            //一次查出一个班级的学生答案数据
            List<Exercise> serviceList = exerciseService.findList(params);
            Map<Long, List<Exercise>> exerciseMap = serviceList.stream().collect(Collectors.groupingBy(Exercise::getSid));
            //获取学生数据并关联
            for (Student student : classStudentMap.get(classEntity.getId())) {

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
        }
        res.put("data", exerciseDetailDtoList);

        // 导出方式
        res.put("way",homeworkExcelDataDto.getWay());
        return res;
    }

    /**
     * 获取学生作业表完成题数信息
     */
    private Map<Object,Object> getQuestionsNum(HomeworkExcelDataDto homeworkExcelDataDto,List<Exercise> exerciseslist){
        Map<Object, Object> questionsNum = new HashMap<>(10);
        // 当前已完成题数总数
        int finishedQuestionsNum = 0;
        // 记录当天，当周，当月，或自定义时段的已完成的题数
        int tempQuestionsNum;

        Date startTime = homeworkExcelDataDto.getStartTime();
        Date tempEndTime = homeworkExcelDataDto.getEndTime();
        Calendar calendar = new GregorianCalendar();
        calendar.setTime(tempEndTime);
        // 把日期往后增加一天,整数  往后推,负数往前移动
        calendar.add(Calendar.DATE, 1);
        // 因为要算上最后一天，所以需要把最后一天往后推一天
        Date endTime = calendar.getTime();

        Date date1 = startTime;
        Date date2;

        int way = homeworkExcelDataDto.getWay();

        // 记录一共有多少天，多少周，多少月，多少个自定义周期
        int nums = 0;
        // 按照什么周期，日，周，月,默认是天
        int cycle = Calendar.DATE;
        // 每多少周期递增,默认为1，只有自定义的时候才会改变
        int cycleNum = 1;

        int year;
        int month;
        int date;

        switch (way){
            case HomeworkExportWay.EXPORT_BY_DATE:
                // 按天导出
                break;
            case HomeworkExportWay.EXPORT_BY_WEEK:
                // 按周导出
                cycle = Calendar.WEEK_OF_MONTH;
                break;
            case HomeworkExportWay.EXPORT_BY_MONTH:
                // 按月导出
                cycle = Calendar.MONTH;
                break;
            case HomeworkExportWay.EXPORT_BY_DIY:
                // 自定义导出
                cycleNum = homeworkExcelDataDto.getDays();
                break;
            default:
                // 出错了
                throw new DataSimpleException("选择导出方式的参数出错");
        }

        do{
            calendar.setTime(date1);
           year =  calendar.get(Calendar.YEAR);
           month = calendar.get(Calendar.MONTH) + 1;
           date = calendar.get(Calendar.DATE);
            calendar.add(cycle, cycleNum);
            date2 = calendar.getTime();
            tempQuestionsNum = 0;

            if(date2.after(endTime)){
                date2 = endTime;
            }
            for (Exercise exercise : exerciseslist) {
                Date firstPastTime = exercise.getFirstPastTime();
                if (null == firstPastTime || firstPastTime.before(startTime) || firstPastTime.after(endTime)) {
                    continue;
                }

                if(firstPastTime.after(date1)&&firstPastTime.before(date2)) {
                    tempQuestionsNum++;
                }

            }
            date1 = date2;
            nums++;

            questionsNum.put(nums,tempQuestionsNum);

            questionsNum.put("year"+nums,year);
            questionsNum.put("month"+nums,month);
            questionsNum.put("date"+nums,date);

            if(way == HomeworkExportWay.EXPORT_BY_DIY){
                calendar.setTime(date1);
                year =  calendar.get(Calendar.YEAR);
                month = calendar.get(Calendar.MONTH) + 1;
                date = calendar.get(Calendar.DATE) - 1;
                questionsNum.put("year0"+nums,year);
                questionsNum.put("month0"+nums,month);
                questionsNum.put("date0"+nums,date);
            }
            finishedQuestionsNum += tempQuestionsNum;
        }while (date2.before(endTime));
        questionsNum.put("nums",nums);

        questionsNum.put("finishedQuestionsNum",finishedQuestionsNum);
        return questionsNum;
    }
}



