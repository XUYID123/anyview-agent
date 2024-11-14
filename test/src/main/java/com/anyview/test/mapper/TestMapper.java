package com.anyview.test.mapper;

import com.anyview.test.dto.ClassDto;
import com.anyview.test.dto.TestCourseDto;
import com.anyview.test.dto.TestDto;
import com.anyview.test.dto.TestProblemDto;
import com.anyview.test.entity.Test;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author suyiiyii
 */
public interface TestMapper extends BaseMapper<Test> {
    @Select("SELECT\n" +
            "	test_test.*, \n" +
            "	coursetable.CourseName, \n" +
            "	COUNT(schemecontenttable.VID) AS questionCount\n" +
            "FROM\n" +
            "	class_studenttable\n" +
            "	INNER JOIN\n" +
            "	test_testclass\n" +
            "	ON \n" +
            "		class_studenttable.CID = test_testclass.class_id\n" +
            "	INNER JOIN\n" +
            "	studenttable\n" +
            "	ON \n" +
            "		class_studenttable.SID = studenttable.SID\n" +
            "	INNER JOIN\n" +
            "	test_test\n" +
            "	ON \n" +
            "		test_testclass.test_id = test_test.id\n" +
            "	INNER JOIN\n" +
            "	coursetable\n" +
            "	ON \n" +
            "		test_test.course_id = coursetable.CourseID\n" +
            "	INNER JOIN\n" +
            "	schemetable\n" +
            "	ON \n" +
            "		test_test.v_id = schemetable.VID\n" +
            "	INNER JOIN\n" +
            "	schemecontenttable\n" +
            "	ON \n" +
            "		schemetable.VID = schemecontenttable.VID\n" +
            "WHERE\n" +
            "	studenttable.SID = #{studentId}\n" +
            "GROUP BY\n" +
            "	schemecontenttable.VID")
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
            "\ttest_test.*, \n" +
            "\tcoursetable.CourseName AS courseName, \n" +
            "\tteachertable.TName AS createPersonName, \n" +
            "\tschemetable.VName AS schemeName\n" +
            "FROM\n" +
            "\ttest_test\n" +
            "\tINNER JOIN\n" +
            "\tcoursetable\n" +
            "\tON \n" +
            "\t\ttest_test.course_id = coursetable.CourseID\n" +
            "\tINNER JOIN\n" +
            "\tteachertable\n" +
            "\tON \n" +
            "\t\ttest_test.create_person_id = teachertable.TID\n" +
            "\tINNER JOIN\n" +
            "\tschemetable\n" +
            "\tON \n" +
            "\t\ttest_test.v_id = schemetable.VID\n" +
            "WHERE\n" +
            "\tteachertable.TID = #{teacherId} AND\n" +
            "\ttest_test.deleted = 0\n" +
            "<if test='keyWord !=null and keyWord != \"\"'>" +
            "AND test_test.name LIKE CONCAT('%',#{keyWord},'%')" +
            "</if>" +
            "</script>")
    IPage<TestDto> getTestByTeacherId(IPage<?> page, int teacherId, String keyWord);

    @Select("SELECT\n" +
            "\ttest_test.*, \n" +
            "\tcoursetable.CourseName AS courseName, \n" +
            "\tteachertable.TName AS createPersonName, \n" +
            "\tschemetable.VName AS schemeName\n" +
            "FROM\n" +
            "\ttest_test\n" +
            "\tINNER JOIN\n" +
            "\tcoursetable\n" +
            "\tON \n" +
            "\t\ttest_test.course_id = coursetable.CourseID\n" +
            "\tINNER JOIN\n" +
            "\tteachertable\n" +
            "\tON \n" +
            "\t\ttest_test.create_person_id = teachertable.TID\n" +
            "\tINNER JOIN\n" +
            "\tschemetable\n" +
            "\tON \n" +
            "\t\ttest_test.v_id = schemetable.VID\n" +
            "WHERE\n" +
            "\ttest_test.id = #{id} AND\n" +
            "\ttest_test.deleted = 0\n")
    TestDto getTestById(Long id);
}
