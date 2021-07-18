package com.anyview.exercise.service;

import com.anyview.dao.*;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.exercise.bo.*;
import com.anyview.exercise.dto.dataStatistics.CollegeStatisticsDto;
import com.anyview.exercise.dto.dataStatistics.SchemeAndCourseArrangeStatisticsDto;
import com.anyview.exercise.dto.dataStatistics.SchoolStatisticsDto;
import com.anyview.exercise.service.impl.StatisticsServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class TestStatisticsService {

    @Autowired
    private StatisticsService statisticsService;

    @Autowired
    private SchemeDao schemeDao;

    @Autowired
    private CourseArrangeDao courseArrangeDao;

    @Autowired
    private TeacherDao teacherDao;

    @Autowired
    private CollegeDao collegeDao;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SchoolDao schoolDao;

    @Test
    public void listOfSchoolStatisticsTest() {
        AnyviewPageInfo<SchoolStatisticsDto> pageInfo = statisticsService.listOfSchoolStatistics("2020春", "2023春", null, null, null, null, null);
        show(pageInfo);
    }

    @Test
    public void listOfCollegeStatisticsTest() {
        AnyviewPageInfo<CollegeStatisticsDto> pageInfo = statisticsService.listOfCollegeStatistics(63L, "2020春", "2023春", "计", null, null, null, null);
        show(pageInfo);
    }

    @Test
    public void listOfSchemeCourseArrangeStatisticsByTeacherIdTest() {
        AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> pageInfo = statisticsService.listOfSchemeCourseArrangeStatisticsByTeacherId(14L, "2021春", null, null, null, null, null);
        show(pageInfo);
    }

    @Test
    public void listOfSchemeCourseArrangeStatisticsByCourseIdTest() {
        AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> pageInfo = statisticsService.listOfSchemeCourseArrangeStatisticsByCourseId(20L, "2021春", null, null, null, null, null);
        show(pageInfo);
    }

    @Test
    public void listOfSchemeCourseArrangeStatisticsBySchemeIdTest() {
        AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> pageInfo = statisticsService.listOfSchemeCourseArrangeStatisticsBySchemeId(77L, "2021春", null, null, null, null, null);
        show(pageInfo);
    }

    private void show(Object obj) {
        try {
            System.out.println(objectMapper.writeValueAsString(obj));
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }

}
