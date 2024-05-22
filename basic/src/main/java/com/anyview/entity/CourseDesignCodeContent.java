package com.anyview.entity;

import com.anyview.dao.BaseDao;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 王子晴
 * @create 2023-10-16-16:51
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignCodeContent implements AnyviewEntity  {
    /**
     * 学生代码内容
     */
    private String eContent;
    private Long courseDesignExerciseId;
    /**
     * 断点信息
     * 格式示例 json {1,2,3}
     */
    private String breakpoint;
    /**
     * 相对路径
     */
    private String path;
    private Long codeContentId;
    /**
     * 是否可以被删除
     * 1可删，0不可删
     */
    private Integer canDel;

}
