package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author suyiiyii
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("test_student_finish_report")
public class StudentFinishReport {
    Long id;
    Long testId;
    Long sid;
    Long finishAt;
    Long finish;
    Long takeTime;
}
