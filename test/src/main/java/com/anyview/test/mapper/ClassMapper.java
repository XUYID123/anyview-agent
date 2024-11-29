package com.anyview.test.mapper;

import com.anyview.test.entity.Classtable;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author 23217
 */
public interface ClassMapper extends BaseMapper<Classtable> {
    @Select("SELECT * FROM classtable\n" +
            "INNER JOIN test_testclass ON test_testclass.class_id = classtable.CID\n" +
            "WHERE test_testclass.test_id = #{testId}")
    List<Classtable> findByTestId(Long testId);

}
