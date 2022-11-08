package com.anyview.dao;

import com.anyview.entity.Complete;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author HONOR
 * @date 2022/9/19 20:49
 */
public interface CompleteDao extends BaseDao<Long,Complete>{

    /**
     * 根据题目id删除Complete表的数据
     * @param pid 题目id
     * @return 影响行数
     */
    int delCompleteByPid(@Param("pid") Long pid);

    /**
     *根据题目id找题目的代码补全
     * @param pid 题目id
     * @return 返回查到的数据
     */
    List<Complete> findCompleteByPid(@Param(("pid"))Long pid);
}
