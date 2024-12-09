package com.anyview.test.mapper;

import com.anyview.test.dto.*;
import com.anyview.test.entity.Test;
import com.anyview.test.service.TestStudentService;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author suyiiyii
 */
public interface TestMapper extends BaseMapper<Test> {
    @Select("SELECT\n" +
            "	test_test.*,\n" +
            "	coursetable.CourseName,\n" +
            "	COUNT( schemecontenttable.VID ) AS questionCount,\n" +
            "	class_studenttable.CID AS classId,\n" +
            "	classtable.Cname AS className \n" +
            "FROM\n" +
            "	class_studenttable\n" +
            "	INNER JOIN test_testclass ON class_studenttable.CID = test_testclass.class_id\n" +
            "	INNER JOIN studenttable ON class_studenttable.SID = studenttable.SID\n" +
            "	INNER JOIN test_test ON test_testclass.test_id = test_test.id\n" +
            "	INNER JOIN coursetable ON test_test.course_id = coursetable.CourseID\n" +
            "	INNER JOIN schemetable ON test_test.v_id = schemetable.VID\n" +
            "	INNER JOIN schemecontenttable ON schemetable.VID = schemecontenttable.VID\n" +
            "	INNER JOIN classtable ON class_studenttable.CID = classtable.CID \n" +
            "WHERE\n" +
            "	studenttable.SID = #{studentId} \n" +
            "	AND deleted = 0 \n" +
            "GROUP BY\n" +
            "	test_test.id \n" +
            "ORDER BY\n" +
            "	test_test.prepare_time DESC")
    List<TestCourseDto> getTestByStudentId(Long studentId);


    @Select("SELECT\n" +
            "	schemecontenttable.PID\n" +
            "FROM\n" +
            "	test_test\n" +
            "	INNER JOIN\n" +
            "	schemetable\n" +
            "	ON \n" +
            "		test_test.v_id = schemetable.VID\n" +
            "	INNER JOIN\n" +
            "	schemecontenttable\n" +
            "	ON \n" +
            "		schemetable.VID = schemecontenttable.VID\n" +
            "WHERE\n" +
            "	test_test.id = #{testId}")
    List<TestProblemDto> getTestProblemByTestId(Long testId);

    @Select("SELECT\n" +
            "	classtable.CID AS classId,\n" +
            "	classtable.Cname AS className\n" +
            "FROM\n" +
            "	classtable\n" +
            "	JOIN test_testclass ON test_testclass.class_id = classtable.CID\n" +
            "	JOIN test_test ON test_test.id = test_testclass.test_id \n" +
            "WHERE\n" +
            "	test_test.id = #{testId}")
    List<ClassDto> getClasses(Long testId);

    @Select("<script>" +
            "SELECT\n" +
            "    test_test.*, \n" +
            "    coursetable.CourseName AS courseName, \n" +
            "    teachertable.TName AS createPersonName, \n" +
            "    schemetable.VName AS schemeName,\n" +
            "    CASE\n" +
            "        WHEN NOW() &lt; FROM_UNIXTIME(test_test.prepare_time / 1000) THEN '未开始'\n" +
            "        WHEN NOW() &gt;= FROM_UNIXTIME(test_test.prepare_time / 1000) \n" +
            "             AND NOW() &lt; FROM_UNIXTIME(test_test.start_time / 1000) THEN '准备开考'\n" +
            "        WHEN NOW() &gt;= FROM_UNIXTIME(test_test.start_time / 1000) \n" +
            "             AND NOW() &lt; DATE_ADD(FROM_UNIXTIME(test_test.start_time / 1000), INTERVAL test_test.duration MINUTE) THEN '考试中'\n" +
            "        WHEN NOW() &gt;= DATE_ADD(FROM_UNIXTIME(test_test.start_time / 1000), INTERVAL test_test.duration MINUTE) THEN '已结束'\n" +
            "        ELSE '未知状态'\n" +
            "    END AS test_status\n" +
            "FROM\n" +
            "    test_test\n" +
            "    INNER JOIN\n" +
            "    coursetable\n" +
            "    ON \n" +
            "        test_test.course_id = coursetable.CourseID\n" +
            "    INNER JOIN\n" +
            "    teachertable\n" +
            "    ON \n" +
            "        test_test.create_person_id = teachertable.TID\n" +
            "    INNER JOIN\n" +
            "    schemetable\n" +
            "    ON \n" +
            "        test_test.v_id = schemetable.VID\n" +
            "WHERE\n" +
            "    teachertable.TID = #{teacherId} AND\n" +
            "    test_test.deleted = 0\n" +
            "<if test='keyWord !=null and keyWord != \"\"'>" +
            "AND test_test.name LIKE CONCAT('%',#{keyWord},'%')" +
            "</if>\n" +
            "ORDER BY \n" +
            "    CASE\n" +
            "        WHEN NOW() &lt; FROM_UNIXTIME(test_test.prepare_time / 1000) THEN 0\n" +
            "        WHEN NOW() &gt;= FROM_UNIXTIME(test_test.prepare_time / 1000) \n" +
            "             AND NOW() &lt; FROM_UNIXTIME(test_test.start_time / 1000) THEN -1\n" +
            "        WHEN NOW() &gt;= FROM_UNIXTIME(test_test.start_time / 1000) \n" +
            "             AND NOW() &lt; DATE_ADD(FROM_UNIXTIME(test_test.start_time / 1000), INTERVAL test_test.duration MINUTE) THEN -10\n" +
            "        WHEN NOW() &gt;= DATE_ADD(FROM_UNIXTIME(test_test.start_time / 1000), INTERVAL test_test.duration MINUTE) THEN 3\n" +
            "        ELSE -100\n" +
            "    END ASC,\n" +
            "        test_test.start_time DESC" +
            "</script>")
    IPage<TestDto> getTestByTeacherId(IPage<?> page, int teacherId, String keyWord);

    @Select("SELECT\n" +
            "    test_test.*, \n" +
            "    coursetable.CourseName AS courseName, \n" +
            "    teachertable.TName AS createPersonName, \n" +
            "    schemetable.VName AS schemeName\n" +
            "FROM\n" +
            "    test_test\n" +
            "    INNER JOIN\n" +
            "    coursetable\n" +
            "    ON \n" +
            "        test_test.course_id = coursetable.CourseID\n" +
            "    INNER JOIN\n" +
            "    teachertable\n" +
            "    ON \n" +
            "        test_test.create_person_id = teachertable.TID\n" +
            "    INNER JOIN\n" +
            "    schemetable\n" +
            "    ON \n" +
            "        test_test.v_id = schemetable.VID\n" +
            "WHERE\n" +
            "    test_test.id = #{id} AND\n" +
            "    test_test.deleted = 0\n")
    TestDto getTestById(Long id);

    //获得某场考试的全部班级学生
    @Select("SELECT classtable.CID AS classId,studenttable.SID AS studentId,classtable.Cname AS className,studenttable.SName AS studentName,studenttable.Sno AS studentNum\n" +
            "FROM test_testclass\n" +
            "INNER JOIN class_studenttable ON class_studenttable.CID = test_testclass.class_id\n" +
            "INNER JOIN classtable ON classtable.CID = class_studenttable.CID\n" +
            "INNER JOIN studenttable ON studenttable.SID = class_studenttable.SID\n" +
            "WHERE test_testclass.test_id = #{testId}")
    List<TestStatusDto.TestClassDto> getTestStudent(Long testId);
}
