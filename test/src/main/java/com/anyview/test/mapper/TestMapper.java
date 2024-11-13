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
            "\ttest_test.*, \n" +
            "\tcoursetable.CourseName, \n" +
            "\tCOUNT(schemecontenttable.VID) AS questionCount\n" +
            "FROM\n" +
            "\tclass_studenttable\n" +
            "\tINNER JOIN\n" +
            "\ttest_testclass\n" +
            "\tON \n" +
            "\t\tclass_studenttable.CID = test_testclass.class_id\n" +
            "\tINNER JOIN\n" +
            "\tstudenttable\n" +
            "\tON \n" +
            "\t\tclass_studenttable.SID = studenttable.SID\n" +
            "\tINNER JOIN\n" +
            "\ttest_test\n" +
            "\tON \n" +
            "\t\ttest_testclass.test_id = test_test.id\n" +
            "\tINNER JOIN\n" +
            "\tcoursetable\n" +
            "\tON \n" +
            "\t\ttest_test.course_id = coursetable.CourseID\n" +
            "\tINNER JOIN\n" +
            "\tschemetable\n" +
            "\tON \n" +
            "\t\ttest_test.v_id = schemetable.VID\n" +
            "\tINNER JOIN\n" +
            "\tschemecontenttable\n" +
            "\tON \n" +
            "\t\tschemetable.VID = schemecontenttable.VID\n" +
            "WHERE\n" +
            "\tstudenttable.SID = #{studentId}\n" +
            "GROUP BY\n" +
            "\tschemecontenttable.VID")
    List<TestCourseDto> getTestByStudentId(Long studentId);


    @Select("SELECT\n" +
            "\tschemecontenttable.PID\n" +
            "FROM\n" +
            "\ttest_test\n" +
            "\tINNER JOIN\n" +
            "\tschemetable\n" +
            "\tON \n" +
            "\t\ttest_test.v_id = schemetable.VID\n" +
            "\tINNER JOIN\n" +
            "\tschemecontenttable\n" +
            "\tON \n" +
            "\t\tschemetable.VID = schemecontenttable.VID\n" +
            "WHERE\n" +
            "\ttest_test.id = #{testId}")
    List<TestProblemDto> getTestProblemByTestId(Long testId);

    @Select("SELECT\n" +
            "\tclasstable.CID AS classId,\n" +
            "\tclasstable.Cname AS className\n" +
            "FROM\n" +
            "\tclasstable\n" +
            "\tJOIN test_testclass ON test_testclass.class_id = classtable.CID\n" +
            "\tJOIN test_test ON test_test.id = test_testclass.test_id \n" +
            "WHERE\n" +
            "\ttest_test.id = #{testId}")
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
//    List<TestDto>  getTestByTeacherId(int teacherId);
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
