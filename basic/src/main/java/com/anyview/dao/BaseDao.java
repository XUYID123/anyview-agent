package com.anyview.dao;

import com.anyview.entity.AnyviewEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * Dao基类
 *
 * @param <PK>
 * @param <T>
 * @author pyc
 * @date 2020/11/4 21:00
 */
public interface BaseDao<PK, T extends AnyviewEntity> {

    /**
     * 根据主键查询
     *
     * @param pk 主键
     * @return T
     */
    T find(PK pk);

    /**
     * 全部为等值查询
     *
     * @param params params
     * @return T
     */
    List<T> findByParams(Map<String, ?> params);

    /**
     * 有些为等值查询,有些为模糊查询(LIKE CONCAT)用在搜索框上
     *
     * @param params params
     * @return T
     */
    List<T> findByPage(Map<String, ?> params);

    /**
     * 单次插入
     *
     * @param entity entity
     * @return 更新行数
     */
    Long insert(T entity);

    /**
     * 批量插入
     *
     * @param entityList entityList
     * @return 更新行数
     */
    Long insertAll(List<T> entityList);

    /**
     * 根据主键更新
     *
     * @param entity 必须含有id主键
     * @return 更新行数
     */
    Long update(T entity);

    /**
     * 根据主键删除
     *
     * @param pk 主键
     * @return 更新行数
     */
    Long delete(PK pk);

    /**
     * 批量删操作
     *
     * @param ids 主键List
     * @return 更新行数
     */
    @Deprecated
    Long deleteAll(@Param("ids") List<PK> ids);

}
