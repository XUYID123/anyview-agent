package com.anyview.dao;

import com.anyview.entity.TouristCode;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author ou`zi`ming
 * @date 2024年06月03日16时
 * discription
 */
@Mapper
public interface TouristCodeDao extends BaseDao<Integer , TouristCode> {
    /**
     * 插入多条算法序号数据
     * @param touristCodes 算法序号数据集合
     * @return 成功插入数据的数量
     */
    @Override
    Long insertAll(@Param("touristCodes")List<TouristCode> touristCodes);

    /**
     * 通过算法序列查询
     * @param str 算法序列
     * @return 算法序列实体类
     */
    TouristCode findByCode(@Param("str")String str);

}
