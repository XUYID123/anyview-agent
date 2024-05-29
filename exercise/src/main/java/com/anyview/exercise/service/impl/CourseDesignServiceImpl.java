package com.anyview.exercise.service.impl;

import com.anyview.constants.ExamplanEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.SchemeClassDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.exercise.dto.*;
import com.anyview.exercise.exception.DataSimpleException;
import com.anyview.exercise.service.CourseDesignService;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.IterableUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.util.*;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

/**
 * @author ou`zi`ming
 * @date 2023年11月22日17时
 * discription
 */
@Slf4j
@Service
@Transactional(rollbackFor = Exception.class)
public class CourseDesignServiceImpl extends BaseServiceImpl<Long, CourseDesignExercise> implements CourseDesignService {

    @Resource
    private  CourseDesignExerciseDao courseDesignExerciseDao;

    @Resource
    private ClassDao classDao;

    @Resource
    private StudentDao studentDao;

    @Resource
    private ClassAndStudentDao classAndStudentDao;

    @Resource
    private CourseDesignQuestionDao courseDesignQuestionDao;

    @Resource
    private CourseDesignScoreDao courseDesignScoreDao;

    @Resource
    private CourseDesignCodeContentDao courseDesignCodeContentDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDesignExerciseDao;
    }



    @Override
    public AnyviewPageInfo<SchemeClassDto> getClassDataList(Long teacherId, Long courseId, Long schemeId, String term, Integer proportion, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        List<ClassEntity> classes = classDao.findListByHomeworkArrange(term, teacherId, courseId, schemeId);
        if (IterableUtils.isEmpty(classes)) {
            throw new DataSimpleException("作业表未关联班级");
        }
        classes = classes.stream().filter(c -> search == null || "".equals(search) || c.getName().contains(search)).collect(Collectors.toList());
        classes.forEach(c -> c.setStudentCount((long) classAndStudentDao.howManyStudents(c.getId())));
        List<CourseDesignQuestion> questions = courseDesignQuestionDao.findBySchemeId(schemeId);
        if (IterableUtils.isEmpty(questions)) {
            throw new DataSimpleException("没有题目");
        }
        Map<Integer,List<CourseDesignQuestion>> chapterQuesMap = questions.stream()
                .collect(Collectors.groupingBy(CourseDesignQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet().stream()
                .sorted().collect(Collectors.toList());
        // 计算各个班级
        List<SchemeClassDto> schemeClassDs = new LinkedList<>();
        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);
        for(ClassEntity aClass : classes){
            simpleFindParams.put("classId",aClass.getId());
            List<CourseDesignExercise> exercises = courseDesignExerciseDao.simpleFindList(simpleFindParams);
            if(IterableUtils.isEmpty(exercises)){
                continue;
            }
            //CourseDesignExercise里面的question是Integer类型
            Map<Integer, List<CourseDesignExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(CourseDesignExercise::getQuestionId));
            int target = (int)Math.ceil(1.0 * proportion * aClass.getStudentCount() / 100);
            int passNum = 0;
            int allNum = 0;
            List<String> chapters = new LinkedList<>();
            //各章节
            for(Integer chapter : chapterList){
                int chapterPassCount = 0;
                //各题目
                List<CourseDesignQuestion> questionList = chapterQuesMap.get(chapter);
                allNum += questionList.size();
                for(CourseDesignQuestion question : questionList){
                    List<CourseDesignExercise> list = proExeMap.get(question.getId());
                    if (list == null || list.size() <= 0){
                        continue;
                    }
                    // 大于目标则加1
                    chapterPassCount += (int) list.stream().
                            filter(e -> ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue().equals(e.getExerciseStatus())).
                            count() >= target ? 1 : 0;
                }
                chapters.add(String.valueOf(chapter) + '-' + chapterPassCount + '/' + questionList.size());
                passNum += chapterPassCount;
            }
            SchemeClassDto dto = new SchemeClassDto(aClass.getId(), schemeId, aClass.getName(),Math.toIntExact(aClass.getStudentCount()),String.valueOf(passNum) + '/' + questions.size(),chapters,passNum,allNum);
            schemeClassDs.add(dto);
        }
        schemeClassDs.sort(new SortComparator(SchemeClassDto.class,sortPropertyName,sortRule,"className"));
        return PageUtil.toPage(schemeClassDs, pageNumber, pageSize);
    }

    @Override
    public CourseDesignListDisplayDto getStudentDataList(Long teacherId, String term, Long courseId, Long schemeId, List<Long> classIds, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        CourseDesignListDisplayDto result = new CourseDesignListDisplayDto();
        result.setCourseId(courseId);
        result.setSchemeId(schemeId);

        List<StuCourseDesignScore> studentDataList = new ArrayList<>();
        List<CourseDesignQuestion> questions = courseDesignQuestionDao.findBySchemeId(schemeId);
        if (IterableUtils.isEmpty(questions)){
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        Map<Integer, List<CourseDesignQuestion>> chapterQuesMap = questions.stream()
                .collect(Collectors.groupingBy(CourseDesignQuestion::getChapter));
        List<Integer> chapterList = chapterQuesMap.keySet()
                .stream()
                .sorted()
                .collect(Collectors.toList());
        //排序后的CourseDesignQuestion
        List<CourseDesignQuestion> resCourseDesignQuestionList = new ArrayList<>();
        for (Integer chapter : chapterList){
            List<CourseDesignQuestion> quesList = chapterQuesMap.get(chapter);
            resCourseDesignQuestionList.addAll(quesList);
        }

        Map<String, Object> simpleFindParams = new HashMap<>(5);
        simpleFindParams.put("teacherId", teacherId);
        simpleFindParams.put("term", term);
        simpleFindParams.put("courseId", courseId);
        simpleFindParams.put("schemeId", schemeId);

        List<Long> quesIds = questions.stream().map(CourseDesignQuestion ::getId).collect(Collectors.toList());

        for (Long classId : classIds){
            ClassEntity classEntity = classDao.find(classId);
            List<Student> students = studentDao.findByClassId(classId);
            students = students.stream()
                    // 筛选
                    .filter(s -> search == null || "".equals(search) || classEntity.getName().contains(search) || s.getUsername().contains(search) || s.getName().contains(search))
                    .collect(Collectors.toList());
            // 学生全被过滤，不继续
            if (IterableUtils.isEmpty(students)) {
                continue;
            }
            simpleFindParams.put("classId", classId);
            //这个班的课程设计题做题数据
            List<CourseDesignExercise> courseDesignExercises = courseDesignExerciseDao.simpleFindList(simpleFindParams);
            if (IterableUtils.isEmpty(courseDesignExercises)){
                log.info("班级{}作业表{}没有做题数据", classId, schemeId);
                courseDesignExercises = Collections.emptyList();
            }


            Map<Integer, List<CourseDesignExercise>> stuExeMap = courseDesignExercises.stream()
                    .collect(Collectors.groupingBy(CourseDesignExercise ::getStudentId));


            List<CourseDesignScore> stuCourseDesignScore = new ArrayList<>();
            //一次性获取指定班级，指定作业表的所有课程设计题分数数据
            for (Long quesId : quesIds){
                stuCourseDesignScore.addAll(courseDesignScoreDao.findByClassIdAndCourseDesignQuestionId(classId, quesId));
            }
            //每个同学的课程设计题成绩数据
            Map<Long, List<CourseDesignScore>> stuScoreMap = stuCourseDesignScore.stream()
                    .collect(Collectors.groupingBy(CourseDesignScore::getStudentId));
            for (Student student : students){
                List<CourseDesignExercise> list = stuExeMap.get(student.getId().intValue());

                if (IterableUtils.isEmpty(list)){
                    log.info("班级{}作业表{}学生{}没有做题数据", classId, schemeId, student.getId());
                    continue;
                }
                Map<Integer, CourseDesignExercise>proExeMap = list.stream()
                        .collect(Collectors.toMap(CourseDesignExercise::getQuestionId, e -> e));
                Map<Long, CourseDesignScore> proScoreMap = null;
                if (!IterableUtils.isEmpty(stuScoreMap.get(student.getId()))){
                    proScoreMap = stuScoreMap.get(student.getId())
                            .stream()
                            .distinct()
                            .collect(Collectors.toMap(
                                    CourseDesignScore::getCourseDesignExerciseId,
                                    e -> e,
                                    BinaryOperator.maxBy(
                                            (o1, o2) -> o1.getCreateTime().before(o2.getCreateTime() )? 0 : -1)));
                }
                //所有课程设计题的总分
                Float totalScore = 0F;
                List<Integer> isSubmit = new ArrayList<>();
                List<Integer> isCorrect = new ArrayList<>();
                //分数
                List<Float> stuScore = new ArrayList<>();
                List<Integer> questionTotalScore = new ArrayList<>();
                // 已做题数
                int passNum = 0;
                for (Integer chapter:chapterList){
                    List<CourseDesignQuestion> quesList = chapterQuesMap.get(chapter);
                    for (CourseDesignQuestion courseDesignQuestion:quesList){
                        CourseDesignExercise courseDesignExercise = proExeMap.get(courseDesignQuestion.getId().intValue());
                        if (Objects.isNull(courseDesignExercise)){
                            log.info("班级'{}'作业表'{}'学生'{}'题目'{}'没有做题数据", classId, schemeId, student.getId(), courseDesignQuestion.getId());
                            continue;
                        }
                        //获取课程设计题状态 1表示已提交 2表示已批改
                        if (courseDesignExercise.getExerciseStatus() == 1){
                            isSubmit.add(1);
                            passNum++;
                            isCorrect.add(0);
                        }else if (courseDesignExercise.getExerciseStatus() == 2){
                            isSubmit.add(1);
                            passNum++;
                            isCorrect.add(1);
                        }else {
                            isSubmit.add(0);
                            isCorrect.add(0);
                        }
                        //初始化CourseDesignScore
                        CourseDesignScore courseDesignScore = null;
                        if (proScoreMap != null){
                            courseDesignScore = proScoreMap.get(courseDesignExercise.getId());
                        }
                        if (Objects.isNull(courseDesignScore)){
                            courseDesignScore = new CourseDesignScore();
                            courseDesignScore.init(courseDesignExercise.getId(),student.getId());
                            courseDesignScoreDao.insert(courseDesignScore);
                        }
                        totalScore += courseDesignExercise.getScore();
                        stuScore.add(courseDesignExercise.getScore());
                        questionTotalScore.add(courseDesignScore.getScore());
                    }
                }
                StuCourseDesignScore score = new StuCourseDesignScore();
                score.setTotalScore(totalScore);
                totalScore /= list.size();
                score.setSid(student.getId());
                score.setCid(classId);
                score.setClassName(classEntity.getName());
                score.setUsername(student.getUsername());
                score.setName(student.getName());
                score.setSex(student.getSex());
                score.setStuScore(stuScore);
                score.setPassNumInt(passNum);
                score.setQuestionTotalScore(questionTotalScore);
                score.setAverageScore(totalScore);
                score.setIsSubmit(isSubmit);
                score.setIsCorrect(isCorrect);
                studentDataList.add(score);

            }
        }

        studentDataList.sort(new SortComparator(StuCourseDesignScore.class,sortPropertyName,sortRule,"className"));
        result.setStudentData(PageUtil.toPage(studentDataList,pageNumber,pageSize));
        result.setCourseDesignQuestions(resCourseDesignQuestionList);
        return result;
    }

    @Override
    public CorrectStuCourseDesignDto getCourseDesignCorrect(Long schemeId, Long studentId, Long courseDesignQuestionId) {
        CorrectStuCourseDesignDto result = new CorrectStuCourseDesignDto();
        CourseDesignExercise courseDesignExercise = courseDesignExerciseDao.findByCourseDesignQuestionIdAndStudentId(schemeId,courseDesignQuestionId,studentId);
        //获取学生代码
        List<CourseDesignCodeContent> stuCode =courseDesignCodeContentDao.queryAllCourseDesignExerciseByCourseDesignExerciseId(courseDesignExercise.getId());
        result.setEContent(stuCode);
        //获取成绩信息
        CourseDesignScore score = courseDesignScoreDao.findByCourseDesignExerciseIdAndStudentId(courseDesignExercise.getId(),studentId);

        if (courseDesignExercise.getExerciseStatus()==1){
            result.setIsSubmit(1);
        }else if(courseDesignExercise.getExerciseStatus()==2){
            result.setIsSubmit(1);
            result.setIsCorrect(1);
        }
        //设置学生成绩
        result.setStuScore(courseDesignExercise.getScore());
        result.setScore(score);

        return result;
    }

    @Override
    public ResultDto<?> updateCourseDesignScore(UserInfo user, CourseDesignScoreDto cds) {
        CourseDesignExercise  courseDesignExercise = courseDesignExerciseDao.findByCourseDesignQuestionIdAndStudentId(cds.getSchemeId(), cds.getCourseDesignQuestionId(), cds.getStudentId());
        if (Objects.isNull(courseDesignExercise)||courseDesignExercise.getExerciseStatus()==0){
            return ResultDto.buildSimpleErrorMessage("该学生未提交课程设计题，无法赋分!");
        }
        CourseDesignScore score = courseDesignScoreDao.findByCourseDesignExerciseIdAndStudentId(courseDesignExercise.getId(), cds.getStudentId());
        if (cds.getScore() < 0||cds.getScore() > score.getScore()){
            return ResultDto.buildSimpleErrorMessage("评分失败，所赋分值不合理!");
        }
        score.setUpdateTime(new Date());
        score.setUpdatePersonId(user.getId());
        score.setUpdatePersonRoleId(user.getRoleId().intValue());
        courseDesignScoreDao.update(score);
        courseDesignExercise.setScore(cds.getScore());
        courseDesignExercise.setUpdateTime(new Date());
        courseDesignExercise.setExerciseStatus(2);
        if (courseDesignExerciseDao.updateCourseDesignScore(courseDesignExercise)){
            log.info("修改学生'{}':题目'{}'为'{}'分成功！",cds.getStudentId(),cds.getCourseDesignQuestionId(),cds.getScore());
            return ResultDto.buildSuccessMessage("修改成功！");
        }
        return ResultDto.buildSimpleErrorMessage("修改失败，请联系管理员！");
    }

    @Override
    public List<VisualDto<Integer, Integer>> visualScheme(Long schemeId, List<Long> classIds, int proportion) {
        List<VisualDto<Integer, Integer>> dtos = new LinkedList<>();
        //题目
        List<CourseDesignQuestion> questions = courseDesignQuestionDao.findBySchemeId(schemeId);
        if (questions == null || questions.size() <= 0){
            log.info("作业表{}没有题目", schemeId);
            throw new DataSimpleException("该作业表没有题目");
        }
        //按章节分类
        Map<Integer, List<CourseDesignQuestion>> chaQueMap = questions.stream().collect(Collectors.groupingBy(CourseDesignQuestion::getChapter));
        //做题数据
        List<CourseDesignExercise> exercises = new LinkedList<>();
        //总人数
        int num = 0;
        for (Long classId : classIds){
            Map<String, Object> simpleFindParams = new HashMap<>(5);
            simpleFindParams.put("classId", classId);
            simpleFindParams.put("schemeId", schemeId);
            List<CourseDesignExercise> exerciseList = courseDesignExerciseDao.simpleFindList(simpleFindParams);
            if (exerciseList == null || exerciseList.size() <= 0){
                log.info("作业表{}班级{}没有做题数据", schemeId, classId);
                continue;
            }
            exercises.addAll(exerciseList);
            num += classAndStudentDao.howManyStudents(classId);
        }
        //目标人数
        int target = num * proportion / 100;
        //做题数据按题目分类
        Map<Integer, List<CourseDesignExercise>> proExeMap = exercises.stream().collect(Collectors.groupingBy(CourseDesignExercise::getQuestionId));
        //遍历章节
        for (Integer chapter : chaQueMap.keySet()){
            List<CourseDesignQuestion> questionList = chaQueMap.get(chapter);
            int chaPast = 0;
            for (CourseDesignQuestion question : questionList){
                List<CourseDesignExercise> exerciseList = proExeMap.get(question.getId());
                if (exerciseList == null || exerciseList.size() <= 0){
                    log.info("作业表{}题目{}没有做题数据", schemeId, question.getId());
                    continue;
                }
                long count = exerciseList.stream().filter(e -> e.getExerciseStatus() == 2).count();
                //大于目标人数就+1
                chaPast += count >= target ? 1 : 0;
            }
            dtos.add(new VisualDto<>(chapter, "第" + chapter + "章", chaPast, questionList.size()));
        }
        dtos.sort(new SortComparator(VisualDto.class, "id"));
        return dtos;
    }
}
