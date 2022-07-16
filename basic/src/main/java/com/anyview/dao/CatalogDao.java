package com.anyview.dao;

import com.anyview.dto.CatalogInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

public interface CatalogDao extends BaseDao<Long,CatalogInfo>{

    /**
     * 虚拟作业表 获取学生做题详细信息(编译正确次数、通过时间等信息---exercise表)
     * @param schemeId 作业表id
     * @param sid 学生id
     * @param cid 班级id
     * @return
     */
    List<CatalogInfo> getCatalogs(@Param("vid") Long schemeId, @Param("sid") Long sid, @Param("cid") Long cid);
}
