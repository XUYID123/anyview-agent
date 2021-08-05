package com.anyview.exercise.service.impl;

import com.anyview.constants.SchemeEnum;
import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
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

    @Override
    public void statisticsAllSchools(String seed) {
        setEmptyStatisticsMap();
        // 遍历每个学校
        List<School> schools = schoolDao.allSchoolList();
        Map<String, SchoolStatistics> map;
        for (School school : schools) {
            // 对这个学校全部学期进行统计
            map = statisticsOfOneSchoolAllTerm(school);
            schoolStatisticsMap.put(school.getId(), map);
        }
    }

    @Override
    public AnyviewPageInfo<SchoolStatisticsDto> listOfSchoolStatistics(String startTerm, String endTerm, String schoolName, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        setMapIfNull();
        if (startTerm == null || endTerm == null) {
            List<String> terms = courseArrangeDao.allTermList();
            startTerm = terms.get(0);
            endTerm = terms.get(terms.size() - 1);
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
    public AnyviewPageInfo<CollegeStatisticsDto> listOfCollegeStatistics(Long schoolId, String startTerm, String endTerm, String collegeName, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        setMapIfNull();
        if (startTerm == null || endTerm == null) {
            List<String> terms = courseArrangeDao.allTermList();
            startTerm = terms.get(0);
            endTerm = terms.get(terms.size() - 1);
        }
        List<College> colleges = collegeDao.findListBySchoolIdAndName(schoolId, collegeName);
        LinkedList<CollegeStatisticsDto> dtos = new LinkedList<>();
        CollegeStatisticsDto dto;
        for (College college : colleges) {
            dto = statisticsOfOneCollegeSomeTerms(college, startTerm, endTerm);
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(CollegeStatisticsDto.class, sortPropertyName, sortRule, "collegeName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public AnyviewPageInfo<Teacher> listOfTeachers(Long collegeId) {
        return PageUtil.toPage(teacherDao.findListByCollegeId(collegeId), null, null);
    }

    @Override
    public AnyviewPageInfo<Course> listOfCourses(Long collegeId) {
        return PageUtil.toPage(courseDao.findListByCeID(collegeId, null, true), null, null);
    }

    @Override
    public AnyviewPageInfo<Scheme> listOfSchemes(Long collegeId) {
        return PageUtil.toPage(schemeDao.findSchemesOfHomeWorkByCollegeId(collegeId), null, null);
    }

    @Override
    public AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsByTeacherId(Long teacherId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        setMapIfNull();
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        Map<String, TeacherStatistics> termToTeacherStatisticsMap = teacherStatisticsMap.get(teacherId);
        TeacherStatistics teacherStatistics = termToTeacherStatisticsMap.get(term);
        if (teacherStatistics == null) {
            return PageUtil.toPage(dtos, pageNumber, pageSize);
        }
        List<SchemeAndCourseArrangeStatistics> statisticsList = teacherStatistics.getSchemeAndCourseArrangeStatisticsList();
        SchemeAndCourseArrangeStatisticsDto dto;
        for (SchemeAndCourseArrangeStatistics statistics : statisticsList) {
            // 筛选
            if (!isStatisticsContainCourseOrSchemeOrClass(statistics, search)) {
                continue;
            }
            dto = new SchemeAndCourseArrangeStatisticsDto(statistics);
            dto.setOnlineTime(classEntityBOMap.get(statistics.getClassEntity().getId()).getOnlineTime());
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(SchemeAndCourseArrangeStatisticsDto.class, sortPropertyName, sortRule, "courseName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsByCourseId(Long courseId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        setMapIfNull();
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        Map<String, CourseStatistics> termToCourseStatisticsMap = courseStatisticsMap.get(courseId);
        CourseStatistics courseStatistics = termToCourseStatisticsMap.get(term);
        if (courseStatistics == null) {
            return PageUtil.toPage(dtos, pageNumber, pageSize);
        }
        List<SchemeAndCourseArrangeStatistics> statisticsList = courseStatistics.getSchemeAndCourseArrangeStatisticsList();
        SchemeAndCourseArrangeStatisticsDto dto;
        for (SchemeAndCourseArrangeStatistics statistics : statisticsList) {
            // 筛选
            if (!isStatisticsContainSchemeOrClass(statistics, search)) {
                continue;
            }
            dto = new SchemeAndCourseArrangeStatisticsDto(statistics);
            dto.setOnlineTime(classEntityBOMap.get(statistics.getClassEntity().getId()).getOnlineTime());
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(SchemeAndCourseArrangeStatisticsDto.class, sortPropertyName, sortRule, "courseName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsBySchemeId(Long schemeId, String term, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize) {
        setMapIfNull();
        LinkedList<SchemeAndCourseArrangeStatisticsDto> dtos = new LinkedList<>();
        Map<String, SchemeStatistics> termToSchemeStatisticsMap = schemeStatisticsMap.get(schemeId);
        SchemeStatistics schemeStatistics = termToSchemeStatisticsMap.get(term);
        if (schemeStatistics == null) {
            return PageUtil.toPage(dtos, pageNumber, pageSize);
        }
        List<SchemeAndCourseArrangeStatistics> statisticsList = schemeStatistics.getSchemeAndCourseArrangeStatisticsList();
        SchemeAndCourseArrangeStatisticsDto dto;
        for (SchemeAndCourseArrangeStatistics statistics : statisticsList) {
            // 筛选
            if (!isStatisticsContainCourseOrClass(statistics, search)) {
                continue;
            }
            dto = new SchemeAndCourseArrangeStatisticsDto(statistics);
            dto.setOnlineTime(classEntityBOMap.get(statistics.getClassEntity().getId()).getOnlineTime());
            dtos.add(dto);
        }
        dtos.sort(new SortComparator(SchemeAndCourseArrangeStatisticsDto.class, sortPropertyName, sortRule, "courseName"));
        return PageUtil.toPage(dtos, pageNumber, pageSize);
    }

    @Override
    public List<String> termsListOfAllSchool() {
        return courseArrangeDao.allTermList();
    }

    @Override
    public List<String> termsListOfSchool(Long schoolId) {
        setMapIfNull();
        Map<String, SchoolStatistics> statisticsMap = schoolStatisticsMap.get(schoolId);
        List<String> terms = new ArrayList<>(statisticsMap.keySet());
        Collections.sort(terms);
        return terms;
    }

    @Override
    public List<String> termsListOfCollege(Long collegeId) {
        setMapIfNull();
        Map<String, CourseStatistics> statisticsMap = courseStatisticsMap.get(collegeId);
        List<String> terms = new ArrayList<>(statisticsMap.keySet());
        Collections.sort(terms);
        return terms;
    }

    @Override
    public List<String> termsListOfCourse(Long courseId) {
        setMapIfNull();
        Map<String, CourseStatistics> statisticsMap = courseStatisticsMap.get(courseId);
        List<String> terms = new ArrayList<>(statisticsMap.keySet());
        Collections.sort(terms);
        return terms;
    }

    @Override
    public List<String> termsListOfTeacher(Long teacherId) {
        setMapIfNull();
        Map<String, TeacherStatistics> statisticsMap = teacherStatisticsMap.get(teacherId);
        List<String> terms = new ArrayList<>(statisticsMap.keySet());
        Collections.sort(terms);
        return terms;
    }

    @Override
    public List<String> termsListOfScheme(Long schemeId) {
        Map<String, SchemeStatistics> statisticsMap = schemeStatisticsMap.get(schemeId);
        List<String> terms = new ArrayList<>(statisticsMap.keySet());
        Collections.sort(terms);
        return terms;
    }

    private void setMapIfNull() {
        if (schoolStatisticsMap != null) {
            return;
        }
        statisticsAllSchools(null);
    }

    /**
     * 对指定学校进行某段学期的数据统计
     * @param school 指定学校
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @return
     */
    private SchoolStatisticsDto statisticsOfOneSchoolSomeTerms(School school, String startTerm, String endTerm) {
        SchoolStatisticsDto dto = new SchoolStatisticsDto();
        // 初始化
        dto.setAllToZero();
        dto.setSchoolId(school.getId());
        dto.setSchoolName(school.getName());
        // 获取数据
        Map<String, SchoolStatistics> termToSchoolStatisticsMap = schoolStatisticsMap.get(school.getId());
        // 遍历学期
        String term = null;
        SchoolStatistics schoolStatistics;
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            schoolStatistics = termToSchoolStatisticsMap.get(term);
            if (schoolStatistics == null) {
                continue;
            }
            dto.integrateSchoolStatistics(schoolStatistics);
        }
        dto.setTeacherCount(teacherDao.getCountBySchoolId(school.getId()));
        dto.setStudentCount(studentDao.getCountBySchoolId(school.getId()));
        dto.setCourseCount(courseArrangeDao.countAllCourseBySchoolId(school.getId()));
        dto.setSchemeCount(schemeDao.getCountBySchoolId(school.getId(), SchemeEnum.typeEnum.working.getValue()));
        dto.setQuestionCount(schemeContentTableDao.getCountBySchoolId(school.getId(), SchemeEnum.typeEnum.working.getValue()));
        return dto;
        
    }

    /**
     * 对指定学院进行某段学期的数据统计
     * @param college 指定学院
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @return
     */
    private CollegeStatisticsDto statisticsOfOneCollegeSomeTerms(College college, String startTerm, String endTerm) {
        CollegeStatisticsDto dto = new CollegeStatisticsDto();
        dto.setAllToZore();
        dto.setCollegeId(college.getId());
        dto.setCollegeName(college.getName());
        Map<String, CollegeStatistics> termToCollegeStatisticsMap = collegeStatisticsMap.get(college.getId());
        String term = null;
        CollegeStatistics collegeStatistics;
        while ((term = commonService.nextTerm(term, startTerm, endTerm)) != null) {
            collegeStatistics = termToCollegeStatisticsMap.get(term);
            if (collegeStatistics == null) {
                continue;
            }
            dto.integrateCollegeStatistics(collegeStatistics);
        }
        dto.setClassCount(classDao.getCountByCollegeId(college.getId()));
        dto.setTeacherCount(teacherDao.getCountByCollegeId(college.getId()));
        dto.setStudentCount(studentDao.getCountByCollegeId(college.getId()));
        dto.setCourseCount(courseArrangeDao.countAllCourseByCollegeId(college.getId()));
        dto.setSchemeCount(schemeDao.getCountByCollegeId(college.getId(), SchemeEnum.typeEnum.working.getValue()));
        dto.setQuestionCount(schemeContentTableDao.getCountByCollegeId(college.getId(), SchemeEnum.typeEnum.working.getValue()));
        return dto;
    }

    /**
     * SchemeAndCourseArrangeStatistics是否包含search
     * @param statistics 作业表课程安排数据统计
     * @param search 模糊查询: 课程名, 作业表名, 班级名
     * @return 数据统计是否包含所查询的关键字. 当search是null或""时, 返回true
     */
    private boolean isStatisticsContainCourseOrSchemeOrClass(SchemeAndCourseArrangeStatistics statistics, String search) {
        return isContainsCourseName(statistics, search) || isContainsSchemeName(statistics, search) || isContainsClassName(statistics, search);
    }

    private boolean isStatisticsContainSchemeOrClass(SchemeAndCourseArrangeStatistics statistics, String search) {
        return isContainsSchemeName(statistics, search) || isContainsClassName(statistics, search);
    }

    private boolean isStatisticsContainCourseOrClass(SchemeAndCourseArrangeStatistics statistics, String search) {
        return isContainsCourseName(statistics, search) || isContainsClassName(statistics, search);
    }

    private boolean isContainsCourseName(SchemeAndCourseArrangeStatistics statistics, String courseName) {
        if (courseName == null || courseName.length() <= 0) {
            return true;
        }
        return statistics.getCourse().getName().contains(courseName);
    }

    private boolean isContainsSchemeName(SchemeAndCourseArrangeStatistics statistics, String schemeName) {
        if (schemeName == null || schemeName.length() <= 0) {
            return true;
        }
        return statistics.getScheme().getName().contains(schemeName);
    }

    private boolean isContainsClassName(SchemeAndCourseArrangeStatistics statistics, String className) {
        if (className == null || className.length() <= 0) {
            return true;
        }
        return statistics.getClassEntity().getName().contains(className);
    }


    /************************************ 以上为服务, 以下为统计 ************************************************/


    private void setEmptyStatisticsMap() {
        setEmptyMap();
        schoolStatisticsMap = new HashMap<>(25);
        collegeStatisticsMap = new HashMap<>(60);
        courseStatisticsMap = new HashMap<>(40);
        teacherStatisticsMap = new HashMap<>(50);
        schemeStatisticsMap = new HashMap<>(300);
    }

    private void setEmptyMap() {
        courseMap = new HashMap<>(40);
        teacherMap = new HashMap<>(50);
        schemeMap = new HashMap<>(300);
        classEntityBOMap = new HashMap<>(100);
    }

    /**
     * 对指定学校全部学期进行统计
     * @param school 指定学校
     * @return 统计结果集。学期:每学期的统计
     */
    private Map<String, SchoolStatistics> statisticsOfOneSchoolAllTerm(School school) {
        HashMap<String, SchoolStatistics> map = new HashMap<>(10);
        // 遍历学校的全部学院, 建立学院数据统计结果
        List<College> colleges = collegeDao.findListBySchoolId(school.getId());
        for (College college : colleges) {
            // 统计某学院并将结果加入到学院数据统计集合CollegeStatisticsMap
            statisticsOfCollegeAllTermToStatisticsMap(college);
        }
        // 遍历学期
        List<String> terms = courseArrangeDao.termList(null, school.getId());
        SchoolStatistics schoolStatistics;
        for (String term : terms) {
            // 统计这个学期的学校数据
            schoolStatistics = statisticsOfOneSchoolOneTerm(school, colleges, term);
            map.put(term, schoolStatistics);
        }
        return map;
    }

    /**
     * 对指定学院所有学期进行数据统计, 将结果加入到collegeStatisticsMap中
     * @param college 指定学院
     */
    private void statisticsOfCollegeAllTermToStatisticsMap(College college) {
        Map<String, CollegeStatistics> termToStatisticsMap = collegeStatisticsMap.computeIfAbsent(college.getId(), k -> new HashMap<>(10));
        // 学院下所有有作业表的课程安排
        List<CourseArrangeAndScheme> courseArrangeAndSchemeList = courseArrangeAndSchemeDao.findListByCollegeId(college.getId());
        HashMap<Long, Course> map = new HashMap<>(20);
        SchemeAndCourseArrangeStatistics statistics;
        for (CourseArrangeAndScheme cas : courseArrangeAndSchemeList) {
            CourseArrange courseArrange = courseArrangeDao.find(cas.getCourseArrangeId());
            statistics = new SchemeAndCourseArrangeStatistics();
            // 已完成题数
            long quesPassCount = exerciseDao.countPassBySchemeIdAndClassId(cas.getSchemeId(), cas.getClassId());
            // 做题人次 = 学生数 * 题数
            Course course = getCourse(courseArrange.getCourseId());
            ClassEntity classEntity = getClassEntity(cas.getClassId());
            Scheme scheme = getScheme(cas.getSchemeId());
            Teacher teacher = getTeacher(courseArrange.getTeacherId());
            long quesDoneCount = classEntity.getStudentCount() * scheme.getQuestionCount();
            statistics.setTerm(courseArrange.getTerm());
            statistics.setCourse(course);
            statistics.setClassEntity(classEntity);
            statistics.setScheme(scheme);
            statistics.setTeacher(teacher);
            statistics.setQuesPassCount(quesPassCount);
            statistics.setQuesDoneCount(quesDoneCount);
            // 放入到三个statisticsMap
            integrateSchemeAndCourseArrangeStatisticsToStatisticsMap(statistics);
            map.put(course.getCollegeId(), course);
        }
        List<String> terms = courseArrangeDao.termListByCollegeId(college.getId());
        CollegeStatistics collegeStatistics;
        for (String term : terms) {
            collegeStatistics = statisticsOfOneCollegeOneTerm(college, new LinkedList<>(map.values()), term);
            termToStatisticsMap.put(term, collegeStatistics);
        }
    }

    /**
     * 对指定学校, 指定学期进行数据统计
     * @param school 指定学校
     * @param colleges 学校的全部学院集
     * @param term 指定学期
     * @return 这个学校这个学期的数据统计结果
     */
    private SchoolStatistics statisticsOfOneSchoolOneTerm(School school, List<College> colleges, String term) {
        SchoolStatistics schoolStatistics = new SchoolStatistics();
        LinkedList<CollegeStatistics> collegeStatisticsList = new LinkedList<>();
        for (College college : colleges) {
            Map<String, CollegeStatistics> map = collegeStatisticsMap.get(college.getId());
            CollegeStatistics collegeStatistics = map.get(term);
            if (collegeStatistics == null) {
                continue;
            }
            collegeStatisticsList.add(collegeStatistics);
        }
        // 学校
        schoolStatistics.setSchool(school);
        // 班级数：累加学院班级数
        schoolStatistics.setClassCount(collegeStatisticsList.stream().mapToInt(CollegeStatistics::getClassCount).sum());
        // 课程数：不同学院可能上一样的课程，不能直接累加所以学院的课程数
        schoolStatistics.setCourseCount(courseArrangeDao.countAllCourseBySchoolId(school.getId()));
        // 总做题人次：累加学院的做题人次
        schoolStatistics.setQuesDoneCount(collegeStatisticsList.stream().mapToLong(CollegeStatistics::getQuesDoneCount).sum());
        // 已完成题数：累加课程的已完成题数
        schoolStatistics.setQuesPassCount(collegeStatisticsList.stream().mapToLong(CollegeStatistics::getQuesPassCount).sum());
        // 题目数：累加学院的题目数
        schoolStatistics.setQuestionCount(collegeStatisticsList.stream().mapToInt(CollegeStatistics::getQuestionCount).sum());
        // 总在线时长：累加学院的总在线时长
        schoolStatistics.setOnlineTime(collegeStatisticsList.stream().mapToLong(CollegeStatistics::getOnlineTime).sum());
        // 教师数：累加学院的教师数
        schoolStatistics.setTeacherCount(collegeStatisticsList.stream().mapToInt(CollegeStatistics::getTeacherCount).sum());
        // 作业表数：累加学院的作业表数
        schoolStatistics.setSchemeCount(collegeStatisticsList.stream().mapToInt(CollegeStatistics::getSchemeCount).sum());
        // 学生数：累加学院的学生数
        schoolStatistics.setStudentCount(collegeStatisticsList.stream().mapToInt(CollegeStatistics::getStudentCount).sum());
        schoolStatistics.setCollegeStatisticsList(collegeStatisticsList);
        return schoolStatistics;
    }

    /**
     * 对指定学院, 指定学期进行数据统计
     * @param college 指定学院
     * @param courses 学院下的全部课程
     * @param term 指定学期
     * @return
     */
    private CollegeStatistics statisticsOfOneCollegeOneTerm(College college, List<Course> courses, String term) {
        CollegeStatistics collegeStatistics = new CollegeStatistics();
        LinkedList<CourseStatistics> courseStatisticsList = new LinkedList<>();
        for (Course course : courses) {
            Map<String, CourseStatistics> map = courseStatisticsMap.get(course.getId());
            CourseStatistics courseStatistics = map.get(term);
            if (courseStatistics == null) {
                continue;
            }
            courseStatistics.statistics();
            courseStatisticsList.add(courseStatistics);
        }
        // 学院
        collegeStatistics.setCollege(college);
        // 已完成题数
        collegeStatistics.setQuesPassCount(courseStatisticsList.stream().mapToLong(CourseStatistics::getQuesPassCount).sum());
        // 做题人次
        collegeStatistics.setQuesDoneCount(courseStatisticsList.stream().mapToLong(CourseStatistics::getQuesDoneCount).sum());
        // 教师数
        collegeStatistics.setTeacherCount(teacherDao.getCountByCollegeId(college.getId()));
        Map<String, Object> countClassMap = countClassesInCollege(college);
        // 学生数
        collegeStatistics.setStudentCount((Integer) countClassMap.get("studentCount"));
        // 总在线时长
        collegeStatistics.setOnlineTime((Long) countClassMap.get("onlineTime"));
        // 班级数
        collegeStatistics.setClassCount((Integer) countClassMap.get("classCount"));
        // 课程数
        collegeStatistics.setCourseCount(courseArrangeDao.countAllCourseByCollegeId(college.getId()));
        Map<String, Integer> countSchemeMap = countSchemeInCollege(college);
        // 作业表数
        collegeStatistics.setSchemeCount(countSchemeMap.get("schemeCount"));
        // 题目数
        collegeStatistics.setQuestionCount(countSchemeMap.get("questionCount"));
        collegeStatistics.setCourseStatisticsList(courseStatisticsList);
        return collegeStatistics;
    }

    /**
     * 将schemeAndCourseArrangeStatistics结果整合进三个statisticsMap中
     * @param schemeAndCourseArrangeStatistics
     */
    private void integrateSchemeAndCourseArrangeStatisticsToStatisticsMap(SchemeAndCourseArrangeStatistics schemeAndCourseArrangeStatistics) {
        String term = schemeAndCourseArrangeStatistics.getTerm();
        // 加入到课程数据集
        Course course = schemeAndCourseArrangeStatistics.getCourse();
        Long courseId = course.getId();
        Map<String, CourseStatistics> termToCourseStatisticsMap = courseStatisticsMap.computeIfAbsent(courseId, k -> new HashMap<>(10));
        CourseStatistics courseStatistics = termToCourseStatisticsMap.get(term);
        if (courseStatistics == null) {
            courseStatistics = new CourseStatistics();
            courseStatistics.setCourse(course);
            courseStatistics.setAllToZero();
            courseStatistics.setSchemeAndCourseArrangeStatisticsList(new LinkedList<>());
            termToCourseStatisticsMap.put(term, courseStatistics);
        }
        courseStatistics.getSchemeAndCourseArrangeStatisticsList().add(schemeAndCourseArrangeStatistics);

        // 加入到教师数据集
        Teacher teacher = schemeAndCourseArrangeStatistics.getTeacher();
        Long teacherId = teacher.getId();
        Map<String, TeacherStatistics> termToTeacherStatisticsMap = teacherStatisticsMap.computeIfAbsent(teacherId, k -> new HashMap<>(10));
        TeacherStatistics teacherStatistics = termToTeacherStatisticsMap.get(term);
        if (teacherStatistics == null) {
            teacherStatistics = new TeacherStatistics();
            teacherStatistics.setTeacher(teacher);
            teacherStatistics.setAllToZero();
            teacherStatistics.setSchemeAndCourseArrangeStatisticsList(new LinkedList<>());
            termToTeacherStatisticsMap.put(term, teacherStatistics);
        }
        teacherStatistics.getSchemeAndCourseArrangeStatisticsList().add(schemeAndCourseArrangeStatistics);

        // 加入到作业表数据集
        Scheme scheme = schemeAndCourseArrangeStatistics.getScheme();
        Long schemeId = scheme.getId();
        Map<String, SchemeStatistics> termToSchemeStatisticsMap = schemeStatisticsMap.computeIfAbsent(schemeId, k -> new HashMap<>(10));
        SchemeStatistics schemeStatistics = termToSchemeStatisticsMap.get(term);
        if (schemeStatistics == null) {
            schemeStatistics = new SchemeStatistics();
            schemeStatistics.setScheme(scheme);
            schemeStatistics.setAllToZero();
            schemeStatistics.setSchemeAndCourseArrangeStatisticsList(new LinkedList<>());
            termToSchemeStatisticsMap.put(term, schemeStatistics);
        }
        schemeStatistics.getSchemeAndCourseArrangeStatisticsList().add(schemeAndCourseArrangeStatistics);
    }

    private Course getCourse(Long courseId) {
        Course course = courseMap.get(courseId);
        if (course == null) {
            course = courseDao.find(courseId);
            courseMap.put(course.getId(), course);
        }
        return course;
    }

    private ClassEntity getClassEntity(Long classId) {
        ClassEntityBO classEntityBO = classEntityBOMap.get(classId);
        if (classEntityBO == null) {
            classEntityBO = new ClassEntityBO();
            ClassEntity classEntity = classDao.find(classId);
            classEntity.setStudentCount((long) classAndStudentDao.howManyStudents(classId));
            classEntityBO.setClassEntity(classEntity);
            classEntityBO.setOnlineTime((long) studentDao.sumOnlineTimeByClassId(classId));
            classEntityBOMap.put(classId, classEntityBO);
        }
        return classEntityBO.getClassEntity();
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

    private Teacher getTeacher(Long teacherId) {
        Teacher teacher = teacherMap.get(teacherId);
        if (teacher == null) {
            teacher = teacherDao.find(teacherId);
            teacherMap.put(teacher.getId(), teacher);
        }
        return teacher;
    }

    /**
     * 对指定学院的全部班级进行统计: 学生总数, 总在线时长, 班级数
     * @param college 指定学院
     * @return
     */
    private Map<String, Object> countClassesInCollege(College college) {
        // 所有被关联进课程安排的班级
        HashMap<String, Object> resMap = new HashMap<>(3);
        HashMap<String, Object> paramMap = new HashMap<>(1);
        paramMap.put("collegeId", college.getId());
        List<ClassEntity> classEntities = classDao.findByParams(paramMap);
        // 遍历班级
        int studentCount = 0, classCount = 0;
        long onlineTime = 0;
        for (ClassEntity classEntity : classEntities) {
            ClassEntityBO classEntityBO = classEntityBOMap.get(classEntity.getId());
            if (classEntityBO == null) {
                continue;
            }
            classCount++;
            // 学生数
            studentCount += classEntityBO.getClassEntity().getStudentCount();
            // 总在线时长
            onlineTime += classEntityBO.getOnlineTime();
        }
        resMap.put("studentCount", studentCount);
        resMap.put("onlineTime", onlineTime);
        resMap.put("classCount", classCount);
        return resMap;
    }

    /**
     * 计算学院的作业表数据: 题数, 作业表数
     * @param college
     * @return
     */
    private Map<String, Integer> countSchemeInCollege(College college) {
        // 所有作业表
        HashMap<String, Integer> resMap = new HashMap<>(2);
        HashMap<String, Object> paramMap = new HashMap<>(3);
        paramMap.put(SchemeDao.PARAM_COLLEGE_ID, college.getId());
        // 作业表
        paramMap.put(SchemeDao.PARAM_TYPE, 1);
        // 启用的
        paramMap.put(SchemeDao.PARAM_STATUS, 1);
        List<Scheme> schemes = schemeDao.findByParams(paramMap);
        // 遍历作业表
        int questionCount = 0, schemeCount = 0;
        for (Scheme scheme : schemes) {
            Scheme sch = schemeMap.get(scheme.getId());
            if (sch == null) {
                continue;
            }
            schemeCount++;
            questionCount += sch.getQuestionCount();
        }
        resMap.put("questionCount", questionCount);
        resMap.put("schemeCount", schemeCount);
        return resMap;
    }
}
