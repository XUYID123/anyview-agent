package com.anyview.exercise.dto.dataStatistics;

import com.anyview.exercise.bo.SchemeAndCourseArrangeStatistics;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SchemeAndCourseArrangeStatisticsDto {

    private String term;

    private Long courseId;

    private Long teacherId;

    private Long classId;

    private Long schemeId;

    private String courseName;

    private String teacherName;

    private String className;

    private String schemeName;

    private Long quesDoneCount;

    private Long quesPassCount;

    private Long studentCount;

    private Long onlineTime;

    public SchemeAndCourseArrangeStatisticsDto(SchemeAndCourseArrangeStatistics statistics) {
        this.term = statistics.getTerm();
        this.courseId = statistics.getCourse().getId();
        this.teacherId = statistics.getTeacher().getId();
        this.classId = statistics.getClassEntity().getId();
        this.schemeId = statistics.getScheme().getId();
        this.courseName = statistics.getCourse().getName();
        this.teacherName = statistics.getTeacher().getName();
        this.className = statistics.getClassEntity().getName();
        this.schemeName = statistics.getScheme().getName();
        this.quesDoneCount = statistics.getQuesDoneCount();
        this.quesPassCount = statistics.getQuesPassCount();
        this.studentCount = statistics.getClassEntity().getStudentCount();
        this.onlineTime = 0L;
    }
}
