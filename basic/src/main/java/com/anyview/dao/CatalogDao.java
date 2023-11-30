package com.anyview.dao;

import com.anyview.dto.CatalogInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;


/**
 * 学生做题目录获取
 * @author fzw
 */
public interface CatalogDao extends BaseDao<Long,CatalogInfo>{

    /**
     * 虚拟作业表 获取学生做题详细信息(编译正确次数、通过时间等信息---exercise表)
     * @param schemeId 作业表id
     * @param sid 学生id
     * @param cid 班级id
     * @return :
     */
    List<CatalogInfo> getCodeCatalogs(@Param("vid") Long schemeId, @Param("sid") Long sid, @Param("cid") Long cid);

    /**
     * 实验题虚拟作业表 获取学生做题详细信息
     * @param schemeId 作业表id
     * @param sid 学生id
     * @param cid 班级id
     * @return :
     */
    List<CatalogInfo> getLabCatalogs(@Param("vid") Long schemeId, @Param("sid") Long sid, @Param("cid") Long cid);

    /**
     * 课程设计题虚拟作业表 获取学生做题详细信息
     * @param vid 作业表id
     * @param sid 学生id
     * @param cid 班级id
     * @return :
     */
    List<CatalogInfo> getCourseDesignCatalogs(@Param("vid") Long vid, @Param("sid") Long sid, @Param("cid") Long cid);
}
