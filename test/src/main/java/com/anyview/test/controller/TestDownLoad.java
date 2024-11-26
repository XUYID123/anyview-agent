package com.anyview.test.controller;

import com.anyview.test.dto.TestCorrectExcelDataDto;
import com.anyview.test.entity.Classtable;
import com.anyview.test.entity.StudentTable;
import com.anyview.test.service.ClassService;
import com.anyview.test.service.StudentService;
import com.anyview.test.service.TestStudentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.*;

/**
 * @author 郭程朗
 */
@RestController
@RequestMapping("/test")
public class TestDownLoad {

    @Autowired
    private ClassService classService;

    @Autowired
    private StudentService studentService;

    @GetMapping("/Atest")
    public void test() {
        classService.getById(456L);
        studentService.getById(234L);
    }


    @PostMapping("/download")
    public void download(@RequestBody List<TestCorrectExcelDataDto> testCorrectExcelDataDtoList,
                         HttpServletResponse response) {
        boolean flag = true;
        for (TestCorrectExcelDataDto data : testCorrectExcelDataDtoList) {
            List<Classtable> examClasses = classService.findByTestId(data.getTestId());
            List<Long> classIds = new ArrayList<>();

            examClasses.forEach(e -> classIds.add(e.getCId()));
            for (Long classId : data.getClassIds()) {
                if (!classIds.contains(classId)) {
                    flag = false;
                    break;
                }
            }
        }
        if (!flag) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        List<Map<String, Object>> testParamList = Collections.synchronizedList(new ArrayList<>());

        // 每个表
        testCorrectExcelDataDtoList.forEach(data -> {
            // 将一次测验的班级数据都分开来，后面再进行一个一个组表
            data.getClassIds().forEach(classId -> {
                List<Classtable> classList = new ArrayList<>(1);
                // 班级数据
                classList.add(classService.getById(classId));
                Map<Long, List<StudentTable>> classStudentMap = new HashMap<>(1);
                // 班级学生数据
                classStudentMap.put(classId, studentService.findByClassId(classId));
                // 组表数据(单个表)
                //testParamList.add(getCorrectData());
            });
        });

    }
}
