package com.anyview.exercise.controller;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.EnumConstants;
import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.ExerciseDetail;
import com.anyview.dto.ResultDto;
import com.anyview.dto.SchemeDetailDto;
import com.anyview.dto.*;
import com.anyview.entity.*;
import com.anyview.exercise.bo.ExerciseScoreUpdateBo;
import com.anyview.exercise.dto.VisualDto;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.*;
import com.anyview.exercise.util.*;
import com.anyview.utils.JwtUtil;
import org.dom4j.DocumentException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

import static com.anyview.exercise.util.ExerciseHelper.*;

/**
 * @author ljr
 * @description:  批改作业
 * @create:
 */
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
    private ScoreTableService scoreTableService;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private ClassAndStudentService classAndStudentService;

    @Autowired
    private CourseArrangeAndSchemeService courseArrangeAndSchemeService;

    @Autowired
    private SchemeContentTableService schemeContentTableService;

    @Autowired
    private CourseArrangeService courseArrangeService;

    @Autowired
    private CommonService commonService;

    /**
     * 降序
     */
    private final String SORT_DESC = "desc";

    private final String ALL_TERM = "全部学期";

    /**
     * 首页 获取作业表列表
     * @param token 请求头
     * @param pageNumber 页码
     * @param pageSize 分页大小
     * @param schemeName 根据作业表名查询
     * @param updatedBy 根据更新者查询
     * @param sortPropertyName 排序名
     * @param sortRule 排序规则
     * @param term 学期
     * @param schoolId 学校id
     * @param courseId 课程id
     * @return map:作业表列表、学期
     */
    @GetMapping("/list")
    public ResultDto<?> getScheme(@RequestHeader("token") String token,
                                  @RequestParam Integer pageNumber,
                                  @RequestParam Integer pageSize,
                                  String schemeName,    //根据作业表名查询
                                  String updatedBy,     //根据更新者查询
                                  String sortPropertyName,
                                  String sortRule,
                                  String term,
                                  Long schoolId,
                                  Long courseId
    ){
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        HashMap<String,Object> paramMap = new HashMap<>();
        Map<String, Object> resMap;
        System.out.println(roleId);

        // 教师权限
        if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            Long teacherId = currentUser.getId();
            // 学期判断交给service判断
            paramMap.put("teacherId",teacherId);
            resMap = courseArrangeAndSchemeService.findByTidAndTerm(pageNumber
                    , pageSize
                    , paramMap
                    , term
                    , schemeName
                    , updatedBy
                    , sortPropertyName
                    , sortRule);
        } else {
            if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                // 校级管理员权限
                schoolId = currentUser.getSchoolId();
            } else if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
                // 其他
                return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
            }
            // 超管和校级操作一致
            paramMap.put("term",term);
            paramMap.put("unId",schoolId);
            paramMap.put("courseId",courseId);

            paramMap.put("updatedBy",updatedBy);
            paramMap.put("schemeName",schemeName);

            if (Objects.isNull(sortPropertyName)) {
                sortPropertyName = "name";
                sortRule = "ASC";
            }
            paramMap.put("sortPropertyName",sortPropertyName);
            paramMap.put("sortRule",sortRule);

            paramMap.put("pageNumber",pageNumber);
            paramMap.put("pageSize",pageSize);
            resMap = courseArrangeAndSchemeService.findSchemeBySchoolIdAndTermAndCourseId(paramMap);
        }
        return ResultDto.buildSuccessData(resMap);
    }


    /**
     * 获取指定作业表的题目做题详情列表
     * @param token 请求头
     * @param schemeId 作业表id
     * @param schoolId 学校id  --超管传参
     * @param pageNumber 页码
     * @param pageSize 分页大小
     * @param search 查询
     * @param sortPropertyName 排序名称
     * @param sortRule 排序规则
     * @return ResultDto<?>
     */
    @GetMapping("/list/{schemeId}")
    public ResultDto<?> schemeDetail(@RequestHeader("token") String token,
                                  @PathVariable("schemeId")  Long schemeId,
                                  Long schoolId,
                                  Integer pageNumber,
                                  Integer pageSize,
                                  String search,
                                  String sortPropertyName,
                                  String sortRule
    ){
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        HashMap<String, Object> paramMap = new HashMap<>();

        // 权限判断
        if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            Long teacherId = currentUser.getId();
            paramMap.put("teacherId",teacherId);
        } else if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
            // 校级管理员
            schoolId = currentUser.getSchoolId();
        } else if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
            // 其他
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
        }

        paramMap.put("schoolId",schoolId);
        paramMap.put("schemeId",schemeId);

        paramMap.put("search",search);

        // 默认排序
        if (Objects.isNull(sortPropertyName) || sortPropertyName.length() <= 0) {
            paramMap.put("sortPropertyName","VPName");
            paramMap.put("sortRule","ASC");
        }
        paramMap.put("sortPropertyName",sortPropertyName);
        paramMap.put("sortRule",sortRule);

        return exerciseService.getSchemeDetail(paramMap,pageNumber,pageSize);
    }

    /**
     * 作业表图形概况
     * @param token 请求头
     * @param vid 作业表id
     * @param cid 合班id数组
     * @param proportion 百分之几的学生完成
     * @return ResultDto<?>
     */
    @GetMapping("/visualChart/scheme")
    public ResultDto<?> visualSchemeTable(@RequestHeader("token") String token,
                                          Long vid,
                                          Long[] cid,
                                          Long schoolId,
                                          Long proportion
    ){
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        HashMap<String, Object> resMap = new HashMap<>();
        Long teacherId = currentUser.getId();
        List<Long> classIds;
        if (Objects.isNull(cid)) {
            if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
                //作业表+教师查询班级
                classIds =  courseArrangeAndSchemeService.findByTidAndVid(teacherId,vid).stream()
                                                         .map(CourseArrangeAndScheme::getClassId)
                                                         .collect(Collectors.toList());
            } else {
                if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                    schoolId = currentUser.getSchoolId();
                }
                classIds = courseArrangeAndSchemeService.findAllClassIdsBySchemeIdAndSchoolId(vid, schoolId);
            }
        } else {
            classIds = Arrays.asList(cid);
        }
        // 作业表涉及的内容
        List<SchemeContentTable> schemeContentTableList = schemeContentTableService.findByVidClean(vid);
        // 将内容根据章节分组
        Map<Integer, List<SchemeContentTable>> sctMapByChapter = commonService.sctListGroupByChapter(schemeContentTableList);
        // 班级
        HashMap<Long, String> classes = new HashMap<>();
        // 总人数
        int num = 0;
        for (Long classId : classIds) {
            ClassEntity classEntity = classService.find(classId);
            classes.put(classId,classEntity.getName());
            num += classAndStudentService.howManyStudents(classId);
        }
        // 每个题对应要到达的 通过的人的数目
        double amount = num * (proportion == null ? 1 : proportion / 100.0);
        List<Exercise> exerciseList = exerciseService.findByVidAndCids(vid, classIds);
        // 凭Pid分组
        Map<Long, List<Exercise>> exerciseMapByPid = exerciseList.stream().collect(Collectors.groupingBy(Exercise::getPid));
        // 章节情况
        LinkedList<VisualDto<Integer,Integer>> chapters = new LinkedList<>();
        for (Integer key : sctMapByChapter.keySet()) {
            List<SchemeContentTable> sctList = sctMapByChapter.get(key);
            int count = 0;
            for (SchemeContentTable sct : sctList) {
                List<Exercise> ecList = exerciseMapByPid.getOrDefault(sct.getPid(),null);
                if (ecList != null) {
                    count += ecList.stream().filter(e -> e.getExerciseStatus() == 2).count() >= amount ? 1 : 0;
                }
            }
            VisualDto<Integer,Integer> cha = new VisualDto<>();
            cha.setId(key);
            cha.setName("第"+key+"章");
            cha.getData().add(count);
            cha.getData().add(sctList.size());
            chapters.add(cha);
        }
        resMap.put("classes",classes);
        resMap.put("chapters",chapters);
        return ResultDto.buildSuccessData(resMap);
    }

    /**
     * 作业表每一章的图形概况
     * @param token 请求头
     * @param chapter 第几章
     * @param cid 合班id数组
     * @return ResultDto<?>
     */
    @GetMapping("/visualChart/schemeChapter")
    public ResultDto<?> visualSchemeChapter(@RequestHeader("token") String token,
                                            Integer chapter,
                                            Long vid,
                                            Long[] cid,
                                            Long schoolId
    ){
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();

        Long teacherId = currentUser.getId();
        HashMap<String, Object> resMap = new HashMap<>();
        List<Long> cids;
        if (Objects.nonNull(cid)) {
            cids = Arrays.asList(cid);
        } else {
            if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
                // 在课程安排中获取相关班级
                cids = courseArrangeAndSchemeService.findByTidAndVid(teacherId,vid).stream()
                                                    .map(CourseArrangeAndScheme::getClassId)
                                                    .collect(Collectors.toList());
            } else {
                if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                    schoolId = currentUser.getSchoolId();
                }
                cids = courseArrangeAndSchemeService.findAllClassIdsBySchemeIdAndSchoolId(vid, schoolId);
            }
        }
        // 班级
        HashMap<Long, String> classes = new HashMap<>();
        for (Long classId : cids) {
            ClassEntity classEntity = classService.find(classId);
            classes.put(classId,classEntity.getName());
        }
        // 作业表涉及的内容
        List<SchemeContentTable> schemeContentTableList = schemeContentTableService.findByVidClean(vid);
        // 取对应章节内容
        List<SchemeContentTable> schemeContents = schemeContentTableList.stream()
                                                                        .filter(e -> e.getQuestion().getChapter().equals(chapter))
                                                                        .collect(Collectors.toList());
        // 取对应章节的PID
        Map<Long, Question> problemMapByPid = schemeContents.stream().map(SchemeContentTable::getQuestion).collect(Collectors.toMap(Question::getId, question -> question));
        // 获取章节相关的做题数据
        Map<Long, List<Exercise>> exerciseMapByPid = exerciseService.findListByVPsCs(vid,new ArrayList<>(problemMapByPid.keySet()),cids).stream()
                                                     .collect(Collectors.groupingBy(Exercise::getPid));
        // 统计
        LinkedList<VisualDto<Long, Long>> problems = new LinkedList<>();
        for (Long pid : exerciseMapByPid.keySet()) {
            List<Exercise> exercises = exerciseMapByPid.get(pid);
            long count = exercises.stream().filter(e -> e.getExerciseStatus()==2).count();
            VisualDto<Long,Long> pro = new VisualDto<>();
            pro.setId(pid);
            pro.setName(problemMapByPid.get(pid).getName());
            pro.getData().add(count);
            problems.add(pro);
        }
        // 按名称排序
        problems.sort(new SortComparator(VisualDto.class, "name", "asc", "name"));
        resMap.put("classes",classes);
        resMap.put("problems",problems);
        return ResultDto.buildSuccessData(resMap);
    }

    /**
     * 题目详情
     * @param token
     * @param vid
     * @param pid
     * @param cid 合班cid
     * @param pageNumber
     * @param pageSize
     * @param search
     * @param sortPropertyName
     * @param sortRule
     * @return
     * @throws DocumentException
     */
    @GetMapping("/questionDetail")
    public ResultDto<?> questDetails(@RequestHeader("token") String token,
                                  Long vid,
                                  Long pid,
                                  Long[] cid,
                                  Long schoolId,
                                  Integer pageNumber,
                                  Integer pageSize,
                                  String search,
                                  String sortPropertyName,
                                  String sortRule
    ) {

        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        Map<String,Object> map = new HashMap<>();

        // 处理班级id传参  array转list
        List<Long> paramClassIds = null;
        if (cid != null && cid.length > 0) {
            paramClassIds = new ArrayList<>(cid.length);
            Collections.addAll(paramClassIds,cid);
        }

        HashMap<String, Object> paramMap = new HashMap<>();
        paramMap.put("schemeId",vid);
        paramMap.put("problemId",pid);

        if (Objects.nonNull(search)) {
            paramMap.put("search",search);
        }

        if (Objects.isNull(sortPropertyName) || sortPropertyName.length() <= 0) {
            sortPropertyName = "className";
            sortRule = "ASC";
        }
        paramMap.put("sortPropertyName",sortPropertyName);
        paramMap.put("sortRule",sortRule);

        // 根据权限获取全部班级
        List<Long> allClassIds;
        if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            Long teacherId = currentUser.getId();
            paramMap.put("teacherId",teacherId);

            allClassIds =  courseArrangeAndSchemeService.findByTidAndVid(teacherId,vid)
                                                     .stream()
                                                     // 抽取班级classId
                                                     .map(CourseArrangeAndScheme::getClassId)
                                                     .collect(Collectors.toList());
        } else {
            if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                schoolId = currentUser.getSchoolId();
            } else if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
                return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
            }
            allClassIds = courseArrangeAndSchemeService.findAllClassIdsBySchemeIdAndSchoolId(vid,schoolId);
        }

        if (Objects.isNull(paramClassIds) || paramClassIds.size() <= 0) {
            paramClassIds = allClassIds;
        }

        paramMap.put("schoolId",schoolId);
        paramMap.put("classIds",paramClassIds);
        // 获取这道题学生做题情况
        AnyviewPageInfo<ExerciseDetail> details = exerciseService.getProblemDetail(paramMap,pageNumber,pageSize);
        map.put("exerciseList", details);

        // 题目相关信息
        Question question = questionService.find(pid);
        JSONObject questionContent = new JSONObject();
        questionContent.put("standard_answer",question.getStdAnswer());
        questionContent.put("student_answer",question.getStuAnswer());
        map.put("question",question);
        map.put("questionContent",questionContent);

        HashMap<String, Object> proMap = new HashMap<>();
        proMap.put("schemeId",vid);
        proMap.put("classIds",allClassIds);
        LinkedList<Object> problemIds = new LinkedList<>();
        problemIds.add(pid);
        proMap.put("problemIds", problemIds);
        proMap.put("sortPropertyName","pid");

        // 获取这道题平均数据
        Map<String, Object> avgMap = exerciseService.getAvgDateOrderByProblemId(proMap);

        map.put("avgMap",avgMap);

        return ResultDto.buildSuccessData(map);
   }

    /**
     *  评小题分 此时scoreTable是以求平均值规则计算
     * @param eid exerciseId
     * @param score 分数
     * @param type 卷面分-1、态度分-2
     * @return java.lang.Long
     */
    @PutMapping("/updateScore")
    public ResultDto<?> updateScore(@RequestHeader("token") String token, ExerciseScoreUpdateBo exerciseScoreUpdateBo){
        Long eid = exerciseScoreUpdateBo.getEid();
        Float score = exerciseScoreUpdateBo.getScore();
        Integer type = exerciseScoreUpdateBo.getType();
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            Exercise exercise = exerciseService.find(eid);
            int totalNum = schemeService.findNumByVid(exercise.getVid());
            ScoreTable scoreTable = scoreTableService.findBySVC(exercise.getSid(), exercise.getVid(), exercise.getCid());
            // 卷面分
            if (type == 1) {
                scoreTable.setPaperScore((parseIfNull(scoreTable.getPaperScore(),0f)*totalNum - parseIfNull(exercise.getPaperScore(),0f) + score)/totalNum);
                exercise.setPaperScore(score);
                exercise.setManualPaperScore(1);
            } else {
                // 态度分
                scoreTable.setAttitudeScore((parseIfNull(scoreTable.getAttitudeScore(),0f)*totalNum - parseIfNull(exercise.getAttitudeScore(),0f) + score)/totalNum);
                exercise.setAttitudeScore(score);
                exercise.setManualAttitudeScore(1);
            }
            scoreTableService.update(scoreTable);
            return exerciseService.update(exercise) > 0 ? ResultDto.buildSuccessMessage("成功更新") : ResultDto.buildSuccessMessage("更新失败");
        } else {
            return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
        }
    }

    /**
     * @description 按班级批改
     * @param token
     * @param pageNumber
     * @param pageSize
     * @param vid 要查询的作业表
     * @param proportion 百分之多少的学生通过
     * @return java.util.List<SchemeClassDto>
     */
    @GetMapping("/classList")
    public ResultDto<?> classList(@RequestHeader("token") String token,
                               @RequestParam Integer pageNumber,
                               @RequestParam Integer pageSize,
                               Long vid,
                               Long schoolId,
                               Integer proportion,
                               String search,
                               String sortPropertyName,
                               String sortRule
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        List<SchemeClassDto> dtos = new ArrayList<>();

        List<Long> classIds;
        if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            Long teacherId = currentUser.getId();
            // 查看教师的课程编排，获取对应班级
            List<CourseArrangeAndScheme> courseArrangeAndSchemeList = courseArrangeAndSchemeService.findByTidAndVid(teacherId, vid);
            if (courseArrangeAndSchemeList == null || courseArrangeAndSchemeList.size() <= 0) {
                return ResultDto.buildSimpleErrorMessage("作业表未关联班级，无法批改");
            }
            classIds = courseArrangeAndSchemeList.stream().map(CourseArrangeAndScheme::getClassId).collect(Collectors.toList());
        } else {
            if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                schoolId = currentUser.getSchoolId();
            } else if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
                return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
            }
            classIds = courseArrangeAndSchemeService.findAllClassIdsBySchemeIdAndSchoolId(vid, schoolId);
        }

        // 作业表涉及的内容
        List<SchemeContentTable> schemeContentTableList = schemeContentTableService.findByVidClean(vid);
        if (schemeContentTableList == null || schemeContentTableList.size() <= 0) {
            return ResultDto.buildSimpleErrorMessage("作业表未添加题目，无法批改");
        }
        // 将内容根据章节分组
        Map<Integer, List<SchemeContentTable>> sctMapByChapter = commonService.sctListGroupByChapter(schemeContentTableList);

        // 948ms
        for (Long cid : classIds) {
            int num = classAndStudentService.howManyStudents(cid);
            ClassEntity classEntity = classService.find(cid);
            // 每个题对应要到达的 通过的人的数目
            double amount = num * (proportion == null ? 1 : proportion / 100.0);
            List<Exercise> exercises = exerciseService.findByVidAndCid(vid, cid);
            // 凭Pid分组
            Map<Long, List<Exercise>> mapByPid = exercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
            // 总通过数
            int passNum = 0;
            for (List<Exercise> es : mapByPid.values()) {
                // 完成这道题的学生的数目
                long passCount = es.stream().filter(e -> e.getExerciseStatus() == 2).count();
                passNum += (passCount >= amount ? 1 : 0);
            }
            // 章节情况
            ArrayList<String> chapters = new ArrayList<>();
            for (Integer key : sctMapByChapter.keySet()) {
                List<SchemeContentTable> sctList = sctMapByChapter.get(key);
                int count = 0;
                for (SchemeContentTable sct : sctList) {
                    List<Exercise> ecList = mapByPid.getOrDefault(sct.getPid(),null);
                    if (ecList != null) {
                        count += ecList.stream().filter(e -> e.getExerciseStatus() == 2).count() >= amount ? 1 : 0;
                    }
                }
                chapters.add(key + "-" + count + "/" + sctList.size());
            }
            SchemeClassDto dto = new SchemeClassDto(cid,vid,classEntity.getName(),num,passNum+"/"+mapByPid.size(),chapters,passNum,mapByPid.size());
            dto.setPassNumInt(passNum);
            dto.setAllNumInt(mapByPid.size());
            dtos.add(dto);
        }
        if (dtos.size() > 0) {
            // 筛选
            if (search != null && !"".equals(search)) {
                dtos = dtos.stream().filter(e -> (e.getClassName().contains(search))).collect(Collectors.toList());
            }
            // 排序
            if (dtos.size() > 0) {
                dtos.sort(new SortComparator(SchemeClassDto.class, sortPropertyName, sortRule, "className"));
            }
            // 分页
            return ResultDto.buildSuccessData(PageUtil.toPage(dtos,pageNumber,pageSize));
        } else {
            return ResultDto.buildSimpleErrorMessage("没有数据");
        }
    }

    /**
     * 根据班级批改 -> （合班）学生列表 || 综合评分获取的页面
     * @param token
     * @param vid
     * @param cid 合班的cid
     * @param pageNumber
     * @param pageSize
     * @param search
     * @param sortPropertyName
     * @param sortRule
     * @return
     */
    @GetMapping("/studentList")
    public ResultDto<?> studentList(@RequestHeader("token") String token,
                                 Long vid,
                                 Long[] cid,
                                 Integer pageNumber,
                                 Integer pageSize,
                                 String search,
                                 String sortPropertyName,
                                 String sortRule
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();
        List<StuScore> stuScores;
        Map<String, Object> resMap;
        if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            Long teacherId = currentUser.getId();
            Teacher teacher = teacherService.find(teacherId);
            // 根据教师处理数据
            resMap = exerciseService.handleExercise(teacher, vid, cid);
        } else {
            if (!EnumConstants.authorityEnum.superManager.getValue().equals(roleId)
                    && !EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
                return ResultDto.buildErrorMessage(ResultCodeEnum.NOT_PERMISSION.getCode(),ResultCodeEnum.NOT_PERMISSION.getMessage());
            }
            resMap = exerciseService.handleExercise(vid,cid);
        }
        stuScores = (List<StuScore>) resMap.get("stuScores");
        List<StuScore> resList = stuScores;
        // 筛选
        if (search != null && !"".equals(search)) {
            resList = (stuScores).stream().filter(e -> (e.getClassName().contains(search) || e.getUsername().contains(search) || e.getName().contains(search))).collect(Collectors.toList());
        }
        // 排序
        resList.sort(new SortComparator(StuScore.class, sortPropertyName, sortRule, "className"));
        // 分页
        AnyviewPageInfo<StuScore> pageInfo = PageUtil.toPage(resList, pageNumber, pageSize);

        HashMap<String, Object> res = new HashMap<>();
        res.put("attitudeScoreAvg",resMap.get("attitudeScoreAvg"));
        res.put("paperScoreAvg",resMap.get("paperScoreAvg"));
        res.put("totalTimeAvg",resMap.get("totalTimeAvg"));
        res.put("passNumAvg",resMap.get("passNumAvg"));
        res.put("stuScores", pageInfo);
        res.put("proportion", resMap.get("proportion"));
        return ResultDto.buildSuccessData(res);
    }

    /**
     * 根据班级批改 -> （合班）学生列表 -> 学生做题详情
     * @param token
     * @param sid
     * @param vid
     * @param cid 当前学生的班级cid
     * @param unionCid 合班的cid
     * @param pageNumber
     * @param pageSize
     * @return
     */
    @GetMapping("/studentDetail")
    public ResultDto<?> studentDetail(@RequestHeader("token") String token, Long sid, Long vid, Long cid, Long[] unionCid,
                                   Integer pageNumber, Integer pageSize,
                                   String search, String sortPropertyName, String sortRule
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        Long roleId = currentUser.getRoleId();

        ArrayList<Long> cids = new ArrayList<>(unionCid.length);
        Collections.addAll(cids,unionCid);
        List<Exercise> exercises = exerciseService.findBySVC(sid, vid, cid);
        // 获取合班做题数据 13846ms
        List<Exercise> exerciseList = exerciseService.findByVidAndCids(vid, cids);
        if (exerciseList == null || exerciseList.size() <= 0) {
            throw new DataSimpleException("该作业表该班级没有做题数据");
        }
        Map<Long, List<Exercise>> exerciseMapByPid = exerciseList
                .stream()
                // 通过pid分组为Map集合
                .collect(Collectors.groupingBy(Exercise::getPid));
        // 获取作业表问题  32695ms
        Map<Long, Question> questionMapByPid = questionService.simpleFindByPids(new ArrayList<>(exerciseMapByPid.keySet()))
                .stream()
                // 收集并分组为Map集合
                .collect(Collectors.toMap(Question::getId, question -> question));
        // 查找分数表
        ScoreTable scoreTable = scoreTableService.findBySVC(sid,vid,cid);

        List<StuExerciseDetail> stuDetailExerciseList = new ArrayList<>();
        for (Exercise exercise : exercises) {
            Long pid = exercise.getPid();
            Question question = questionMapByPid.get(pid);
            // 解析exercise的xml学生答案
            commonService.parseXml(exercise);
            StuExerciseDetail detail = new StuExerciseDetail();
            // 复制已有
            BeanUtils.copyProperties(exercise, detail);
            detail.setQuestionId(exercise.getPid());
            detail.setEContent(exercise.getContent());
            detail.setEComment(exercise.getComment());
            detail.setAccumTime(parseIfNull(detail.getAccumTime(),0L));
            detail.setFirstPastTime(exercise.getFirstPastTime());

            detail.setChapter("第"+question.getChapter()+"章");
            detail.setQuestionName(question.getName());
            detail.setMemo(question.getRemark());
            detail.setDifficulty(question.getDifficulty());
            detail.setPSubject(question.getSubject());
            detail.setStdAnswer(question.getStdAnswer());

            // 班级平均情况SchemeDetailDto
            SchemeDetailDto dto = new SchemeDetailDto();
            Map<String, Object> map = exerciseService.toCountExercises(exerciseMapByPid.get(pid));
            int passNum = (int) map.get("passNum");
            dto.setPassNum(passNum);
            dto.setCompRightAvg(((float) map.get("compRightAvg")));
            dto.setCompErrorAvg(((float) map.get("compErrorAvg")));
            dto.setRunRightAvg(((float) map.get("runRightAvg")));
            dto.setRunErrorAvg(((float) map.get("runErrorAvg")));
            // 秒
            dto.setAccumTimeAvg(((Long) map.get("accumTimeAvg")));

            dto.setAllCompRightAvg(((float) map.get("allCompRightAvg")));
            dto.setAllCompErrorAvg(((float) map.get("allCompErrorAvg")));
            dto.setAllRunRightAvg(((float) map.get("allRunRightAvg")));
            dto.setAllRunErrorAvg(((float) map.get("allRunErrorAvg")));
            dto.setAllAccumTimeAvg(((Long) map.get("allAccumTimeAvg")));
            dto.setSubject(question.getSubject());
            dto.setStdAnswer(question.getStdAnswer());
            detail.setSchemeDetailDto(dto);

            if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
                // 默认自动评分
                detail.setPagerReadOnly((scoreTable.getManualPaperScore()==null || scoreTable.getManualPaperScore()==1) ? 0 : 1);
                detail.setAttitudeReadOnly((scoreTable.getManualAttitudeScore()==null || scoreTable.getManualAttitudeScore() == 1) ? 0 : 1);
            } else {
                detail.setPagerReadOnly(0);
                detail.setAttitudeReadOnly(0);
            }

            stuDetailExerciseList.add(detail);
        }
        List<StuExerciseDetail> resList = stuDetailExerciseList;
        // 筛选
        if (Objects.nonNull(search) && !"".equals(search)) {
            resList = stuDetailExerciseList.stream().filter(e -> (e.getChapter().contains(search) || e.getQuestionName().contains(search) || e.getPSubject().contains(search))).collect(Collectors.toList());
        }
        // 排序
        resList.sort(new SortComparator(StuExerciseDetail.class, sortPropertyName, sortRule, "chapter"));
        // 分页
        AnyviewPageInfo<StuExerciseDetail> pageInfo = PageUtil.toPage(resList, pageNumber, pageSize);
        return ResultDto.buildSuccessData(pageInfo);
    }

    @GetMapping("/list/problem-data")
    public ResultDto<?> getProDataListByStu(@RequestHeader("token") String token,
                                            @RequestParam String term,
                                            @RequestParam Long courseId,
                                            @RequestParam Long schemeId,
                                            String search,
                                            String sortPropertyName,
                                            String sortRule,
                                            Integer pageNumber,
                                            Integer pageSize
    ) {
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (!currentUser.isStudent()) {
            throw new RuntimeException("不是学生");
        }
        Long classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
        return ResultDto.buildSuccessData(exerciseService.problemDataListOfStudent(null, term, courseId, schemeId, classId, currentUser.getId(), search, sortPropertyName, sortRule, pageNumber, pageSize));
    }

    /**
     * 指定教师, 作业表, 相关班级里学生在这道题的做题数据总结
     * @param token 请求头
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param term 学期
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
    public ResultDto<?> visualStuDetail(@RequestHeader("token") String token,
                                        Long teacherId,
                                        Long courseId,
                                        @RequestParam String term,
                                        @RequestParam Long schemeId,
                                        Long classId,
                                        Long studentId
    ){
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (currentUser.isStudent()) {
            classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
            studentId = currentUser.getId();
        }
        return ResultDto.buildSuccessData(exerciseService.visualStuDetail(schemeId, classId, studentId));
    }

    /**
     * 学生个人章节图形概况 -- new
     * @param token
     * @param teacherId
     * @param courseId
     * @param term
     * @param schemeId
     * @param classId
     * @param studentId
     * @param chapter
     * @return [题目ID, 题目名称, 个人xxx, 合班平均xxx]
     *      其中xxx是：编译正确次数，编译错误次数，运行正确次数，运行错误次数，完成时间
     */
    @GetMapping("/stu/visualChart/stuChapter")
    public ResultDto<?> visualStuChapter(@RequestHeader("token") String token,
                                         Long teacherId,
                                         Long courseId,
                                         @RequestParam String term,
                                         @RequestParam Long schemeId,
                                         Long classId,
                                         Long studentId,
                                         @RequestParam Integer chapter
    ){
        UserInfo currentUser = JwtUtil.getCurrentUser(token);
        if (currentUser.isStudent()) {
            classId = courseArrangeService.findCidByStuCourseArrange(term, courseId, schemeId, currentUser.getId());
            studentId = currentUser.getId();
        }
        return ResultDto.buildSuccessData(exerciseService.visualStuChapter(schemeId, classId, studentId, chapter));
    }

    /**
     * 学生个人图形概况
     * @param token
     * @param studentId
     * @param cid
     * @return
     */
    @GetMapping("/visualChart/stuDetail")
    public ResultDto<?> visualStuDetail(@RequestHeader("token") String token,
                                        Long studentId,
                                        Long vid,
                                        Long[] cid
    ){
        Long teacherId = JwtUtil.getCurrentUser(token).getId();
        List<Long> cids = Arrays.asList(cid);
        int num = 0;
        for (Long classId : cids) {
            num += classAndStudentService.howManyStudents(classId);
        }
        // 获取内容并按章节分组
        List<SchemeContentTable> schemeContentTables = schemeContentTableService.findByVidClean(vid);
        Map<Integer, List<SchemeContentTable>> sctMapByChapter = commonService.sctListGroupByChapter(schemeContentTables);
        // 合班做题数据
        List<Exercise> allExercises = exerciseService.findByVidAndCids(vid, cids);
        Map<Long, List<Exercise>> allExerciseMap = allExercises.stream().collect(Collectors.groupingBy(Exercise::getPid));
        // 筛出某个学生的做题数据
        Map<Long, Exercise> oneExerciseMap = allExercises.stream()
                                                        .filter(e -> e.getSid().equals(studentId))
                                                        .collect(Collectors.toMap(Exercise::getPid, e -> e));
        // 统计
        HashMap<String, Object> resMap = new HashMap<>();
        LinkedList<VisualDto<Integer, Integer>> accumNumList = new LinkedList<>();
        LinkedList<VisualDto<Integer, Integer>> cmpRightList = new LinkedList<>();
        LinkedList<VisualDto<Integer, Integer>> cmpErrorList = new LinkedList<>();
        LinkedList<VisualDto<Integer, Integer>> runRightList = new LinkedList<>();
        LinkedList<VisualDto<Integer, Integer>> runErrorList = new LinkedList<>();
        LinkedList<VisualDto<Integer, Long>> accumTimeList = new LinkedList<>();
        for (Integer key : sctMapByChapter.keySet()) {
            Map<Long, Question> questionMap = sctMapByChapter.get(key).stream().map(SchemeContentTable::getQuestion).collect(Collectors.toMap(Question::getId, q -> q));
            int allPass = 0, allCmpRight = 0, allCmpError = 0, allRunRight = 0, allRunError = 0;
            int onePass = 0, oneCmpRight = 0, oneCmpError = 0, oneRunRight = 0, oneRunError = 0;
            long allAccumTime = 0, oneAccumTime = 0;
            for (Long pid : questionMap.keySet()) {
                // 处理合班
                List<Exercise> allPassList = allExerciseMap.get(pid).stream().filter(e -> e.getExerciseStatus() == 2).collect(Collectors.toList());
                allPass += allPassList.size();
                for (Exercise e : allPassList) {
                    allCmpRight += e.getCmpRightCount();
                    allCmpError += e.getCmpErrorCount();
                    allRunRight += e.getRunRightCount();
                    allRunError += e.getRunErrCount();
                    allAccumTime += e.getAccumTime();
                }
                // 处理个人
                Exercise oneExer = oneExerciseMap.get(pid);
                if (oneExer.getExerciseStatus() == 2) {
                    onePass ++;
                    oneCmpRight += oneExer.getCmpRightCount();
                    oneCmpError += oneExer.getCmpErrorCount();
                    oneRunRight += oneExer.getRunRightCount();
                    oneRunError += oneExer.getRunErrCount();
                    oneAccumTime += oneExer.getAccumTime();
                }
            }
            // 完成数目
            VisualDto<Integer, Integer> anCha = new VisualDto<>();
            anCha.setId(key);
            anCha.setName("第"+key+"章");
            anCha.getData().add(onePass);
            anCha.getData().add(allPass/num);
            accumNumList.add(anCha);
            // 编译成功
            VisualDto<Integer, Integer> crCha = new VisualDto<>();
            crCha.setId(key);
            crCha.setName("第"+key+"章");
            crCha.getData().add(oneCmpRight);
            crCha.getData().add(allCmpRight/num);
            cmpRightList.add(crCha);
            // 编译失败
            VisualDto<Integer,Integer> ceCha = new VisualDto<>();
            ceCha.setId(key);
            ceCha.setName("第"+key+"章");
            ceCha.getData().add(oneCmpError);
            ceCha.getData().add(allCmpError/num);
            cmpErrorList.add(ceCha);
            // 运行成功
            VisualDto<Integer,Integer> rrCha = new VisualDto<>();
            rrCha.setId(key);
            rrCha.setName("第"+key+"章");
            rrCha.getData().add(oneRunRight);
            rrCha.getData().add(allRunRight/num);
            runRightList.add(rrCha);
            // 运行失败
            VisualDto<Integer,Integer> reCha = new VisualDto<>();
            reCha.setId(key);
            reCha.setName("第"+key+"章");
            reCha.getData().add(oneRunError);
            reCha.getData().add(allRunError/num);
            runErrorList.add(reCha);
            // 完成时间
            VisualDto<Integer,Long> atCha = new VisualDto<>();
            atCha.setId(key);
            atCha.setName("第"+key+"章");
            atCha.getData().add(oneAccumTime);
            atCha.getData().add(allAccumTime/num);
            accumTimeList.add(atCha);
        }
        resMap.put("accumNumList", accumNumList);
        resMap.put("cmpRightList", cmpRightList);
        resMap.put("cmpErrorList", cmpErrorList);
        resMap.put("runRightList", runRightList);
        resMap.put("runErrorList", runErrorList);
        resMap.put("accumTimeList", accumTimeList);
        return ResultDto.buildSuccessData(resMap);
    }

    /**
     * 学生个人章节图形概况
     * @param token
     * @param studentId
     * @param vid
     * @Param chapter
     * @param cid
     * @return [题目ID, 题目名称, 个人xxx, 合班平均xxx]
     *      其中xxx是：编译正确次数，编译错误次数，运行正确次数，运行错误次数，完成时间
     */
    @GetMapping("/visualChart/stuChapter")
    public ResultDto<?> visualStuChapter(@RequestHeader("token") String token,
                                         Long studentId,
                                         Long vid,
                                         Integer chapter,
                                         Long[] cid
    ){
        Long teacherId = JwtUtil.getCurrentUser(token).getId();
        List<Long> cids = Arrays.asList(cid);
        // 作业表涉及的内容
        List<SchemeContentTable> schemeContentTableList = schemeContentTableService.findByVidClean(vid);
        // 取对应章节内容
        List<SchemeContentTable> schemeContents = schemeContentTableList.stream()
                                                                        .filter(e -> e.getQuestion().getChapter().equals(chapter))
                                                                        .collect(Collectors.toList());
        // 取对应章节的PID
        Map<Long, Question> questionMap = schemeContents.stream()
                                                            .map(SchemeContentTable::getQuestion)
                                                            .collect(Collectors.toMap(Question::getId, q -> q));
        // 获取章节相关的做题数据
        List<Exercise> allExercises = exerciseService.findListByVPsCs(vid, new ArrayList<>(questionMap.keySet()), cids);
        Map<Long, List<Exercise>> allExerciseMap = allExercises.stream()
                                                                 .collect(Collectors.groupingBy(Exercise::getPid));
        // 筛出某个学生的做题数据
        Map<Long, Exercise> oneExerciseMap = allExercises.stream()
                                                         .filter(e -> e.getSid().equals(studentId))
                                                         .collect(Collectors.toMap(Exercise::getPid, e -> e));
        // 班级人数
        int stuNum = 0;
        for (Long classId : cids) {
            stuNum += classAndStudentService.howManyStudents(classId);
        }


        // 结果统计
        HashMap<String, Object> resMap = new HashMap<>();
        LinkedList<VisualDto<Long,Integer>> cmpRightList = new LinkedList<>();
        LinkedList<VisualDto<Long,Integer>> cmpErrorList = new LinkedList<>();
        LinkedList<VisualDto<Long,Integer>> runRightList = new LinkedList<>();
        LinkedList<VisualDto<Long,Integer>> runErrorList = new LinkedList<>();
        LinkedList<VisualDto<Long, Long>> accumTimeList = new LinkedList<>();
        for (Long key : questionMap.keySet()) {
            Question question = questionMap.get(key);
            // 仅统计通过的学生
            List<Exercise> exerciseList = allExerciseMap.get(key).stream()
                                                        .filter(e -> e.getExerciseStatus() == 2)
                                                        .collect(Collectors.toList());
            int allCmpRightAvg = 0, allCmpErrorAvg = 0, allRunRightAvg = 0, allRunErrorAvg = 0;
            long allAccumTimeAvg = 0L;
            // 统计合班
            for (Exercise e : exerciseList) {
                allCmpRightAvg += e.getCmpRightCount();
                allCmpErrorAvg += e.getCmpErrorCount();
                allRunRightAvg += e.getRunRightCount();
                allRunErrorAvg += e.getRunErrCount();
                allAccumTimeAvg += e.getAccumTime();
            }
            if (stuNum > 0) {
                allCmpRightAvg = allCmpRightAvg / stuNum;
                allCmpErrorAvg = allCmpErrorAvg / stuNum;
                allRunRightAvg = allRunRightAvg / stuNum;
                allRunErrorAvg = allRunErrorAvg / stuNum;
                allAccumTimeAvg = allAccumTimeAvg / stuNum;
            }
            // 统计个人
            Exercise exercise = oneExerciseMap.get(key);
            // 编译正确
            VisualDto<Long, Integer> crPro = new VisualDto<>();
            crPro.setId(key);
            crPro.setName(question.getName());
            crPro.getData().add(exercise.getCmpRightCount());
            crPro.getData().add(allCmpRightAvg);
            cmpRightList.add(crPro);
            // 编译错误
            VisualDto<Long, Integer> cePro = new VisualDto<>();
            cePro.setId(key);
            cePro.setName(question.getName());
            cePro.getData().add(exercise.getCmpErrorCount());
            cePro.getData().add(allCmpErrorAvg);
            cmpErrorList.add(cePro);
            // 运行正确
            VisualDto<Long, Integer> rrPro = new VisualDto<>();
            rrPro.setId(key);
            rrPro.setName(question.getName());
            rrPro.getData().add(exercise.getRunRightCount());
            rrPro.getData().add(allRunRightAvg);
            runRightList.add(rrPro);
            // 运行错误
            VisualDto<Long, Integer> rePro = new VisualDto<>();
            rePro.setId(key);
            rePro.setName(question.getName());
            rePro.getData().add(exercise.getRunErrCount());
            rePro.getData().add(allRunErrorAvg);
            runErrorList.add(rePro);
            // 完成时间，有人完成才加入集合
            VisualDto<Long, Long> atPro = new VisualDto<>();
            atPro.setId(key);
            atPro.setName(question.getName());
            // 未完成就0
            if (exercise.getExerciseStatus() == 2) {
                atPro.getData().add(exercise.getAccumTime());
            } else {
                atPro.getData().add(0L);
            }
            atPro.getData().add(allAccumTimeAvg);
            accumTimeList.add(atPro);
        }
        // 按名称排序
        cmpRightList.sort(new SortComparator(VisualDto.class, "name","asc","name"));
        cmpErrorList.sort(new SortComparator(VisualDto.class, "name","asc","name"));
        runRightList.sort(new SortComparator(VisualDto.class, "name","asc","name"));
        runErrorList.sort(new SortComparator(VisualDto.class, "name","asc","name"));
        accumTimeList.sort(new SortComparator(VisualDto.class, "name","asc","name"));
        resMap.put("cmpRightList",cmpRightList);
        resMap.put("comErrorList",cmpErrorList);
        resMap.put("runRightList",runRightList);
        resMap.put("runErrorList",runErrorList);
        resMap.put("accumTimeList",accumTimeList);
        return ResultDto.buildSuccessData(resMap);
    }

    /**
     * 保存教师的评语
     * @param token 请求头
     * @param eid 做题数据的id
     * @param comment 教师的评语字符串
     * @return 是否保存成功
     */
    @PostMapping("/saveComment")
    public ResultDto<?> saveComment(@RequestHeader("token") String token,
                                    Long eid,
                                    String comment
    ){
        // 将comment从字符串转为xml，再转为字符串
        XmlUtil xmlUtil = new XmlUtil();
        Exercise exercise = new Exercise();
        exercise.setEid(eid);
        exercise.setComment(xmlUtil.convertToXmlText("ecomment",comment));
        return exerciseService.update(exercise) > 0
                ? ResultDto.buildSuccessMessage("保存成功")
                : ResultDto.buildSimpleErrorMessage("保存失败");
    }
}
