package com.anyview.dao;

import com.anyview.entity.CodeBase;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.remoting.rmi.CodebaseAwareObjectInputStream;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author dyr
 * @data 2022/1/17
 * @apiNote
 */
@Repository
public interface CodeBaseDao extends BaseDao<Long, CodeBase> {


    /**
     * 根据版本号获取对应的CodeBase
     *
     * @param eid
     * @return
     */
    CodeBase getByVersion(Long eid);


    CodeBase getByVersionMaster(Long eid);


    /**
     * 一次性更新数据
     *
     * @param codeBases
     */
    void updateAll(List<CodeBase> codeBases);


    /**
     * 根据题目id获取此道题目所有的代码库版本
     *
     * @param pid
     * @return
     */
    List<CodeBase> getAllByPid(@Param("pid") Integer pid);


    /**
     * 根据题库id和题目id获取对应的版本库
     *
     * @param pid
     * @param lid
     * @return
     */
    List<CodeBase> getAllByLidAndPid(@Param("pid") Integer pid, @Param("lid") Integer lid);


    List<CodeBase> getTest();

    /**
     * 清空该题目的代码库
     *
     * @param questionId
     */
    void clearCodeBase(Long questionId);

}
