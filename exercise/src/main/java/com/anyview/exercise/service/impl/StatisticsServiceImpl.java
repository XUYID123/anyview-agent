package com.anyview.exercise.service.impl;

import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.UserInfo;
import com.anyview.entity.*;
import com.anyview.exercise.bo.*;
import com.anyview.exercise.dto.dataStatistics.CollegeStatisticsDto;
import com.anyview.exercise.dto.dataStatistics.SchemeAndCourseArrangeStatisticsDto;
import com.anyview.exercise.dto.dataStatistics.SchoolStatisticsDto;
import com.anyview.exercise.service.*;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.exercise.util.PageUtil;
import com.anyview.exercise.util.SortComparator;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class StatisticsServiceImpl extends BaseServiceImpl<Long,Exercise> implements StatisticsService {

    @Autowired
    private ExerciseDao exerciseDao;

    @Autowired
    private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;

    @Autowired
    private CourseArrangeDao courseArrangeDao;

    @Autowired
    private ClassDao classDao;

    @Autowired
    private SchemeContentTableDao schemeContentTableDao;

    @Autowired
    private ClassAndStudentDao classAndStudentDao;

    @Autowired
    private StudentDao studentDao;

    @Autowired
    private SchemeDao schemeDao;

    @Autowired
    private CourseDao courseDao;

    @Autowired
    private CollegeDao collegeDao;

    @Autowired
    private TeacherDao teacherDao;

    @Autowired
    private SchoolDao schoolDao;

    @Autowired
    private CommonService commonService;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = exerciseDao;
    }

    /**
     * 有课程安排和作业表的课程集
     * 数据统计结构构建阶段使用
     */
    private Map<Long, Course> courseMap;

    /**
     * 有课程安排和作业表的教师集
     * 数据统计结构构建阶段使用
     */
    private Map<Long, Teacher> teacherMap;

    /**
     * 有课程安排和作业表的班级集
     * 数据统计结构构建阶段使用
     */
    private Map<Long, ClassEntityBO> classEntityBOMap;

    /**
     * 有课程安排的作业表集
     * 数据统计结构构建阶段使用
     */
    private Map<Long, Scheme> schemeMap;

    /**
     * 全部学校数据统计集
     * 键: 学校id
     * 值: 对应学校的各学期Map集
     *      键: 学期
     *      值: 对应学期的数据统计结果
     */
    private Map<Long, Map<String, SchoolStatistics>> schoolStatisticsMap;

    /**
     * 全部学院数据统计集
     * 键: 学院id
     * 值: 对应学院的各学期Map集
     *      键: 学期
     *      值: 对应学期的数据统计结果
     */
    private Map<Long, Map<String, CollegeStatistics>> collegeStatisticsMap;

    /**
     * 全部教师数据统计集
     * 键: 教师id
     * 值: 对应教师的各学期Map集
     *      键: 学期
     *      值: 对应学期的数据统计结果
     */
    private Map<Long, Map<String, TeacherStatistics>> teacherStatisticsMap;

    /**
     * 全部课程数据统计集
     * 键: 课程id
     * 值: 对应课程的各学期Map集
     *      键: 学期
     *      值: 对应学期的数据统计结果
     */
    private Map<Long, Map<String, CourseStatistics>> courseStatisticsMap;

    /**
     * 全部作业表数据统计集
     * 键: 作业表id
     * 值: 对应作业表的各学期Map集
     *      键: 学期
     *      值: 对应学期的数据统计结果
     */
    private Map<Long, Map<String, SchemeStatistics>> schemeStatisticsMap;

    /**
     * 每个学校的重新数据统计的日期
     * 键: 学校id
     * 值: 最新的更新日期
     */
    private Map<Long, LocalDateTime> resetLatestTimeMap;



    @Override
    public void statisticsAllSchools(String seed) {
        statisticsOfAllSchoolsBeforeCurrentTerm();
    }

    @Override
    public void statisticsOneSchool(Long schoolId, String seed) {
        statisticsIfNull();
        schoolStatisticsMap.remove(schoolId);
        School school = schoolDao.find(schoolId);
        statisticsOfOneSchoolBeforeCurrentTerm(school);
    }

    @Override
    public String resetDate(Long schoolId) {
        statisticsIfNull();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm");
        if (schoolId == null) {
            return resetLatestTimeMap.values().stream().min(LocalDateTime::compareTo).orElse(LocalDateTime.now()).format(dtf);
        }
        return resetLatestTimeMap.get(schoolId).format(dtf);
    }

    @Override
    public List<String> termsListOfAllSchool() {
        statisticsIfNull();
        HashSet<String> termSet = new HashSet<>();
        for (Map<String, SchoolStatistics> map : schoolStatisticsMap.values()) {
            termSet.addAll(map.keySet());
        }
        LinkedList<String> terms = new LinkedList<>(termSet);
        Collections.sort(terms);
        return terms;
    }

    @Override
    public AnyviewPageInfo<SchoolStatisticsDto> listOfSchoolStatistics(String startTerm, String endTerm, String schoolName, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        statisticsIfNull();
        if (startTerm == null || endTerm == null) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        List<School> schools = schoolDao.findSchoolsByName(schoolName);
        LinkedList<SchoolStatisticsDto> dtos = new LinkedList<>();
        SchoolStatisticsDto dto;
        for (School school : schools) {
            dto = statisticsOfOneSchoolSomeTerms(school, startTerm, endTerm);
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(SchoolStatisticsDto.class, sortPropertyName, sortRule, "schoolName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public List<String> termsListOfSchool(Long schoolId) {
        statisticsIfNull();
        Set<String> termSet = schoolStatisticsMap.get(schoolId).keySet();
        LinkedList<String> terms = new LinkedList<>(termSet);
        Collections.sort(terms);
        return terms;
    }

    @Override
    public AnyviewPageInfo<CollegeStatisticsDto> listOfCollegeStatistics(Long schoolId, String startTerm, String endTerm, String collegeName, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        statisticsIfNull();
        if (startTerm == null || endTerm == null) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        List<College> colleges = collegeDao.findListBySchoolIdAndName(schoolId, collegeName);
        LinkedList<CollegeStatisticsDto> dtos = new LinkedList<>();
        for (College college : colleges) {
            CollegeStatisticsDto dto = statisticsOfOneCollegeSomeTerms(college, startTerm, endTerm);
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(CollegeStatisticsDto.class, sortPropertyName, sortRule, "collegeName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public List<String> termsListOfCollege(Long collegeId) {
        statisticsIfNull();
        Set<String> termSet = collegeStatisticsMap.get(collegeId).keySet();
        LinkedList<String> terms = new LinkedList<>(termSet);
        Collections.sort(terms);
        return terms;
    }

    @Override
    public AnyviewPageInfo<Teacher> listOfTeachers(Long collegeId, String startTerm, String endTerm) {
        if (startTerm == null || endTerm == null) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        statisticsIfNull();
        Map<String, CollegeStatistics> termToCollegeStatisticsMap = collegeStatisticsMap.get(collegeId);
        HashSet<Long> teacherIdSet = new HashSet<>();
        String term = null;
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            CollegeStatistics collegeStatistics = termToCollegeStatisticsMap.get(term);
            if (collegeStatistics == null) {
                continue;
            }
            teacherIdSet.addAll(collegeStatistics.getTeacherIdSet());
        }
        LinkedList<Teacher> teachers = new LinkedList<>();
        for (Long teacherId : teacherIdSet) {
            teachers.add(getTeacher(teacherId));
        }
        teachers.sort(new SortComparator(UserInfo.class, "name"));
        return PageUtil.toPage(teachers, null, null);
    }

    @Override
    public AnyviewPageInfo<Course> listOfCourses(Long collegeId, String startTerm, String endTerm) {
        if (startTerm == null || endTerm == null) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        statisticsIfNull();
        Map<String, CollegeStatistics> termToCollegeStatisticsMap = collegeStatisticsMap.get(collegeId);
        HashSet<Long> courseIdSet = new HashSet<>();
        String term = null;
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            CollegeStatistics collegeStatistics = termToCollegeStatisticsMap.get(term);
            if (collegeStatistics == null) {
                continue;
            }
            courseIdSet.addAll(collegeStatistics.getCourseIdSet());
        }
        LinkedList<Course> courses = new LinkedList<>();
        for (Long courseId : courseIdSet) {
            courses.add(getCourse(courseId));
        }
        courses.sort(new SortComparator(Course.class, "name"));
        return PageUtil.toPage(courses, null, null);
    }

    @Override
    public AnyviewPageInfo<Scheme> listOfSchemes(Long collegeId, String startTerm, String endTerm) {
        if (startTerm == null || endTerm == null) {
            startTerm = endTerm = AnyviewSystemUtil.getThisTerm();
        }
        statisticsIfNull();
        Map<String, CollegeStatistics> termToCollegeStatisticsMap = collegeStatisticsMap.get(collegeId);
        HashSet<Long> schemeIdSet = new HashSet<>();
        String term = null;
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            CollegeStatistics collegeStatistics = termToCollegeStatisticsMap.get(term);
            if (collegeStatistics == null) {
                continue;
            }
            schemeIdSet.addAll(collegeStatistics.getSchemeIdSet());
        }
        LinkedList<Scheme> schemes = new LinkedList<>();
        for (Long schemeId : schemeIdSet) {
            schemes.add(getScheme(schemeId));
        }
        schemes.sort(new SortComparator(Scheme.class, "name"));
        return PageUtil.toPage(schemes, null, null);
    }

    @Override
    public List<String> termsListOfTeacher(Long teacherId) {
        statisticsIfNull();
        Map<String, TeacherStatistics> termToTeacherStatisticsMap = teacherStatisticsMap.get(teacherId);
        LinkedList<String> list = new LinkedList<>(termToTeacherStatisticsMap.keySet());
        Collections.sort(list);
        return list;
    }

    @Override
    public AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsByTeacherId(Long teacherId, String startTerm, String endTerm, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        statisticsIfNull();
        String term = null;
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            dtos.addAll(listOfSchemeCourseArrangeStatisticsOneTermByTeacherId(teacherId, term, search));
        }
        dtos.sort(new SortComparator(SchemeAndCourseArrangeStatisticsDto.class, sortPropertyName, sortRule, "courseName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    private List<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsOneTermByTeacherId(Long teacherId, String term, String search) {
        Map<String, TeacherStatistics> termToTeacherStatisticsMap = teacherStatisticsMap.get(teacherId);
        TeacherStatistics teacherStatistics = termToTeacherStatisticsMap.get(term);
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        if (teacherStatistics == null) {
            return dtos;
        }
        for (SchemeAndCourseArrangeStatistics statistics : teacherStatistics.getSchemeAndCourseArrangeStatisticsList()) {
            Course course = statistics.getCourse();
            Scheme scheme = statistics.getScheme();
            ClassEntity classEntity = statistics.getClassEntity();
            // 筛选
            if (search != null && search.length() > 0 && !course.getName().contains(search) && !scheme.getName().contains(search) && !classEntity.getName().contains(search)) {
                continue;
            }
            SchemeAndCourseArrangeStatisticsDto dto = new SchemeAndCourseArrangeStatisticsDto(statistics);
            dto.setOnlineTime(getClassEntityBO(classEntity.getId()).getOnlineTime());
            dtos.add(dto);
        }
        return dtos;
    }

    @Override
    public List<String> termsListOfCourse(Long courseId) {
        statisticsIfNull();
        Map<String, CourseStatistics> termToCourseStatisticsMap = courseStatisticsMap.get(courseId);
        LinkedList<String> list = new LinkedList<>(termToCourseStatisticsMap.keySet());
        Collections.sort(list);
        return list;
    }

    @Override
    public AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsByCourseId(Long courseId, String startTerm, String endTerm, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        statisticsIfNull();
        String term = null;
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            dtos.addAll(listOfSchemeCourseArrangeStatisticsOneTermByCourseId(courseId, term, search));
        }
        dtos.sort(new SortComparator(SchemeAndCourseArrangeStatisticsDto.class, sortPropertyName, sortRule, "courseName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    private List<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsOneTermByCourseId(Long courseId, String term, String search) {
        Map<String, CourseStatistics> termToCourseStatisticsMap = courseStatisticsMap.get(courseId);
        CourseStatistics courseStatistics = termToCourseStatisticsMap.get(term);
        List<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        if (courseStatistics == null) {
            return dtos;
        }
        for (SchemeAndCourseArrangeStatistics statistics : courseStatistics.getSchemeAndCourseArrangeStatisticsList()) {
            Scheme scheme = statistics.getScheme();
            ClassEntity classEntity = statistics.getClassEntity();
            // 筛选
            if (search != null && search.length() > 0 && !scheme.getName().contains(search) && !classEntity.getName().contains(search)) {
                continue;
            }
            SchemeAndCourseArrangeStatisticsDto dto = new SchemeAndCourseArrangeStatisticsDto(statistics);
            dto.setOnlineTime(getClassEntityBO(classEntity.getId()).getOnlineTime());
            dtos.add(dto);
        }
        Map<Long, List<SchemeAndCourseArrangeStatisticsDto>> schemeToDtoMap = dtos.stream().collect(Collectors.groupingBy(SchemeAndCourseArrangeStatisticsDto::getSchemeId));
        schemeToDtoMap.values().forEach(list -> {
            SchemeAndCourseArrangeStatisticsDto dto0 = list.get(0);
            dto0.setClassId(null);
            for (int i = 1; i < list.size(); i++) {
                SchemeAndCourseArrangeStatisticsDto dto = list.get(i);
                dto0.setQuesPassCount(dto0.getQuesPassCount() + dto.getQuesPassCount());
                dto0.setOnlineTime(dto0.getOnlineTime() + dto.getOnlineTime());
            }
        });
        dtos = schemeToDtoMap.values().stream().map(list -> list.get(0)).collect(Collectors.toList());
        return dtos;
    }

    @Override
    public List<String> termsListOfScheme(Long schemeId) {
        statisticsIfNull();
        Map<String, SchemeStatistics> termToSchemeStatisticsMap = schemeStatisticsMap.get(schemeId);
        LinkedList<String> list = new LinkedList<>(termToSchemeStatisticsMap.keySet());
        Collections.sort(list);
        return list;
    }

    @Override
    public AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsBySchemeId(Long schemeId, String startTerm, String endTerm, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        statisticsIfNull();
        String term = null;
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            dtos.addAll(listOfSchemeCourseArrangeStatisticsOneTermBySchemeId(schemeId, term, search));
        }
        dtos.sort(new SortComparator(SchemeAndCourseArrangeStatisticsDto.class, sortPropertyName, sortRule, "courseName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    private List<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsOneTermBySchemeId(Long schemeId, String term, String search) {
        Map<String, SchemeStatistics> termToSchemeStatisticsMap = schemeStatisticsMap.get(schemeId);
        SchemeStatistics schemeStatistics = termToSchemeStatisticsMap.get(term);
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        if (schemeStatistics == null) {
            return dtos;
        }
        for (SchemeAndCourseArrangeStatistics statistics : schemeStatistics.getSchemeAndCourseArrangeStatisticsList()) {
            Course course = statistics.getCourse();
            ClassEntity classEntity = statistics.getClassEntity();
            // 筛选
            if (search != null && search.length() > 0 && !course.getName().contains(search) && !classEntity.getName().contains(search)) {
                continue;
            }
            SchemeAndCourseArrangeStatisticsDto dto = new SchemeAndCourseArrangeStatisticsDto(statistics);
            dto.setOnlineTime(getClassEntityBO(classEntity.getId()).getOnlineTime());
            dtos.add(dto);
        }
        return dtos;
    }

    private SchoolStatisticsDto statisticsOfOneSchoolSomeTerms(School school, String startTerm, String endTerm) {
        SchoolStatisticsDto dto = new SchoolStatisticsDto();
        dto.setAllToZero();
        Map<String, SchoolStatistics> termToSchoolStatisticsMap = schoolStatisticsMap.get(school.getId());
        HashSet<Long> teacherIdSet = new HashSet<>();
        HashSet<Long> courseIdSet = new HashSet<>();
        HashSet<Long> schemeIdSet = new HashSet<>();
        HashSet<Long> classIdSet = new HashSet<>();
        String term = null;
        long quesPassCount = 0L, quesDoneCount = 0L, onlineTime = 0L;
        int studentCount = 0;
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            SchoolStatistics schoolStatistics = termToSchoolStatisticsMap.get(term);
            if (schoolStatistics == null) {
                continue;
            }
            teacherIdSet.addAll(schoolStatistics.getTeacherIdSet());
            courseIdSet.addAll(schoolStatistics.getCourseIdSet());
            schemeIdSet.addAll(schoolStatistics.getSchemeIdSet());
            classIdSet.addAll(schoolStatistics.getClassIdSet());
            quesDoneCount += schoolStatistics.getQuesDoneCount();
            quesPassCount += schoolStatistics.getQuesPassCount();
            studentCount += schoolStatistics.getStudentCount();
            onlineTime += schoolStatistics.getOnlineTime();
        }
        dto.setSchoolId(school.getId());
        dto.setSchoolName(school.getName());
        dto.setTeacherCount(teacherIdSet.size());
        dto.setStudentCount(studentCount);
        dto.setQuesDoneCount(quesDoneCount);
        dto.setCourseCount(courseIdSet.size());
        dto.setSchemeCount(schemeIdSet.size());
        dto.setClassCount(classIdSet.size());
        long quesCount = 0L;
        for (Long schemeId : schemeIdSet) {
            quesCount += getScheme(schemeId).getQuestionCount();
        }
        dto.setQuestionCount((int) quesCount);
        dto.setQuesPassCount(quesPassCount);
        dto.setOnlineTime(onlineTime);
        return dto;
    }

    private CollegeStatisticsDto statisticsOfOneCollegeSomeTerms(College college, String startTerm, String endTerm) {
        CollegeStatisticsDto dto = new CollegeStatisticsDto();
        dto.setAllToZero();
        Map<String, CollegeStatistics> termToCollegeStatisticsMap = collegeStatisticsMap.get(college.getId());
        HashSet<Long> teacherIdSet = new HashSet<>();
        HashSet<Long> courseIdSet = new HashSet<>();
        HashSet<Long> schemeIdSet = new HashSet<>();
        HashSet<Long> classIdSet = new HashSet<>();
        String term = null;
        long quesPassCount = 0L, quesDoneCount = 0L, onlineTime = 0L;
        int studentCount = 0;
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            CollegeStatistics collegeStatistics = termToCollegeStatisticsMap.get(term);
            if (collegeStatistics == null) {
                continue;
            }
            teacherIdSet.addAll(collegeStatistics.getTeacherIdSet());
            courseIdSet.addAll(collegeStatistics.getCourseIdSet());
            schemeIdSet.addAll(collegeStatistics.getSchemeIdSet());
            classIdSet.addAll(collegeStatistics.getClassIdSet());
            quesDoneCount += collegeStatistics.getQuesDoneCount();
            quesPassCount += collegeStatistics.getQuesPassCount();
            studentCount += collegeStatistics.getStudentCount();
            onlineTime += collegeStatistics.getOnlineTime();
        }
        dto.setCollegeId(college.getId());
        dto.setCollegeName(college.getName());
        dto.setTeacherCount(teacherIdSet.size());
        dto.setStudentCount(studentCount);
        dto.setQuesDoneCount(quesDoneCount);
        dto.setCourseCount(courseIdSet.size());
        dto.setSchemeCount(schemeIdSet.size());
        dto.setClassCount(classIdSet.size());
        long quesCount = 0L;
        for (Long schemeId : schemeIdSet) {
            quesCount += getScheme(schemeId).getQuestionCount();
        }
        dto.setQuestionCount((int) quesCount);
        dto.setQuesPassCount(quesPassCount);
        dto.setOnlineTime(onlineTime);
        return dto;
    }


    /***************************************** statistics **************************************************/


    private void statisticsIfNull() {
        if (schoolStatisticsMap != null) {
            return;
        }
        statisticsOfAllSchoolsBeforeCurrentTerm();
    }

    private void setEmptyStatisticsMap() {
        schoolStatisticsMap = new HashMap<>(10);
        collegeStatisticsMap = new HashMap<>(30);
        teacherStatisticsMap = new HashMap<>(20);
        courseStatisticsMap = new HashMap<>(15);
        schemeStatisticsMap = new HashMap<>(40);
        teacherMap = new HashMap<>(20);
        courseMap = new HashMap<>(15);
        schemeMap = new HashMap<>(100);
        classEntityBOMap = new HashMap<>(30);
        resetLatestTimeMap = new HashMap<>(10);
    }

    private void statisticsOfAllSchoolsBeforeCurrentTerm() {
        setEmptyStatisticsMap();
        List<School> schools = schoolDao.allSchoolList();
        for (School school : schools) {
            schoolStatisticsMap.put(school.getId(), new HashMap<>(10));
            statisticsOfOneSchoolBeforeCurrentTerm(school);
        }
    }

    private void statisticsOfOneSchoolBeforeCurrentTerm(School school) {
        resetLatestTimeMap.put(school.getId(), LocalDateTime.now());
        Map<String, SchoolStatistics> termToSchoolStatisticsMap = schoolStatisticsMap.computeIfAbsent(school.getId(), k -> new HashMap<>(10));
        List<College> colleges = collegeDao.findListBySchoolId(school.getId());
        // 统计相关学院
        for (College college : colleges) {
            collegeStatisticsMap.put(college.getId(), new HashMap<>(10));
            statisticsOfOneCollegeBeforeCurrentTerm(college);
        }
        // 将统计好的学院按学期分配到对应学校学期
        for (College college : colleges) {
            Map<String, CollegeStatistics> termToCollegeStatisticsMap = collegeStatisticsMap.get(college.getId());
            for (String term : termToCollegeStatisticsMap.keySet()) {
                SchoolStatistics schoolStatistics = termToSchoolStatisticsMap.computeIfAbsent(term, k -> new SchoolStatistics(school));
                schoolStatistics.getCollegeStatisticsList().add(termToCollegeStatisticsMap.get(term));
            }
        }
        // 每一学期都调用统计
        termToSchoolStatisticsMap.values().forEach(SchoolStatistics::statistics);
    }

    private void statisticsOfOneCollegeBeforeCurrentTerm(College college) {
        // 全部带有作业表的课程安排
        List<CourseArrangeAndScheme> courseArrangeAndSchemeList = courseArrangeAndSchemeDao.findListOfHomeworkByCollegeIdAndTermInterval(college.getId(), null, AnyviewSystemUtil.getThisTerm());
        Map<String, CollegeStatistics> termToCollegeStatisticsMap = collegeStatisticsMap.get(college.getId());
        SchemeAndCourseArrangeStatistics statistics;
        for (CourseArrangeAndScheme cas : courseArrangeAndSchemeList) {
            statistics = new SchemeAndCourseArrangeStatistics();
            CourseArrange courseArrange = courseArrangeDao.find(cas.getCourseArrangeId());
            CollegeStatistics collegeStatistics = termToCollegeStatisticsMap.computeIfAbsent(courseArrange.getTerm(), k -> new CollegeStatistics(college));
            statistics.setTerm(courseArrange.getTerm());

            // 教师，本学院的教师才添加
            Long teacherId = courseArrange.getTeacherId();
            Teacher teacher = getTeacher(teacherId);
            statistics.setTeacher(teacher);
            if (teacher.getCollegeId().equals(college.getId())) {
                collegeStatistics.getTeacherIdSet().add(teacherId);
            }

            // 课程
            Long courseId = courseArrange.getCourseId();
            Course course = getCourse(courseId);
            statistics.setCourse(course);

            // 作业表
            Long schemeId = cas.getSchemeId();
            Scheme scheme = getScheme(schemeId);
            statistics.setScheme(scheme);
            // 课程是本学院的才添加
            if (course.getCollegeId().equals(college.getId())) {
                collegeStatistics.getCourseIdSet().add(courseId);
                collegeStatistics.getSchemeIdSet().add(schemeId);
            }

            // 班级
            Long classId = courseArrange.getClassId();
            ClassEntityBO classEntityBO = getClassEntityBO(classId);
            statistics.setClassEntity(classEntityBO.getClassEntity());
            collegeStatistics.getClassIdSet().add(classId);

            // 通过题数
            statistics.setQuesPassCount((long) exerciseDao.countPassBySchemeIdAndClassId(schemeId, classId));
            // 做题次数
            statistics.setQuesDoneCount(scheme.getQuestionCount() * classEntityBO.getClassEntity().getStudentCount());
            // 学生人次数
            statistics.setStudentCount(Math.toIntExact(classEntityBO.getClassEntity().getStudentCount()));
            // 总在线时长
            statistics.setOnlineTime(classEntityBO.getOnlineTime());
            collegeStatistics.getSchemeAndCourseArrangeStatisticsList().add(statistics);
            statisticsMapOfTeacherCourseScheme(statistics);
        }
        termToCollegeStatisticsMap.values().forEach(CollegeStatistics::statistics);
    }

    private void statisticsMapOfTeacherCourseScheme(SchemeAndCourseArrangeStatistics statistics) {
        String term = statistics.getTerm();
        Teacher teacher = statistics.getTeacher();
        // 教师
        Map<String, TeacherStatistics> termToTeacherStatisticsMap = teacherStatisticsMap.computeIfAbsent(teacher.getId(), k -> new HashMap<>(10));
        TeacherStatistics teacherStatistics = termToTeacherStatisticsMap.computeIfAbsent(term, k -> new TeacherStatistics(teacher));
        teacherStatistics.getSchemeAndCourseArrangeStatisticsList().add(statistics);
        // 课程
        Course course = statistics.getCourse();
        Map<String, CourseStatistics> termToCourseStatisticsMap = courseStatisticsMap.computeIfAbsent(course.getId(), k -> new HashMap<>(10));
        CourseStatistics courseStatistics = termToCourseStatisticsMap.computeIfAbsent(term, k -> new CourseStatistics(course));
        courseStatistics.getSchemeAndCourseArrangeStatisticsList().add(statistics);
        // 作业表
        Scheme scheme = statistics.getScheme();
        Map<String, SchemeStatistics> termToSchemeStatisticsMap = schemeStatisticsMap.computeIfAbsent(scheme.getId(), k -> new HashMap<>(10));
        SchemeStatistics schemeStatistics = termToSchemeStatisticsMap.computeIfAbsent(term, k -> new SchemeStatistics(scheme));
        schemeStatistics.getSchemeAndCourseArrangeStatisticsList().add(statistics);
    }

    private ClassEntityBO getClassEntityBO(Long classId) {
        ClassEntityBO classEntityBO = classEntityBOMap.get(classId);
        if (classEntityBO == null) {
            classEntityBO = new ClassEntityBO();
            ClassEntity classEntity = classDao.find(classId);
            classEntity.setStudentCount((long) classAndStudentDao.howManyStudents(classId));
            classEntityBO.setClassEntity(classEntity);
            classEntityBO.setOnlineTime((long) studentDao.sumOnlineTimeByClassId(classId));
            classEntityBOMap.put(classId, classEntityBO);
        }
        return classEntityBO;
    }

    private Teacher getTeacher(Long teacherId) {
        return teacherMap.computeIfAbsent(teacherId, k -> teacherDao.find(teacherId));
    }

    private Course getCourse(Long courseId) {
        return courseMap.computeIfAbsent(courseId, k -> courseDao.find(courseId));
    }

    private Scheme getScheme(Long schemeId) {
        Scheme scheme = schemeMap.get(schemeId);
        if (scheme == null) {
            scheme = schemeDao.find(schemeId);
            scheme.setQuestionCount((long) schemeContentTableDao.getCountBySchemeId(schemeId));
            schemeMap.put(schemeId, scheme);
        }
        return scheme;
    }
}
