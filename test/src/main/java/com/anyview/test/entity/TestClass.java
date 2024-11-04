package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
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
@TableName("test_testclass")
public class TestClass {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long classId;
    private Long testId;

}
