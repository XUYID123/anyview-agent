package com.anyview.service;

import com.anyview.dao.BaseDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.AnyviewEntity;
import com.anyview.entity.Exercise;
import com.github.pagehelper.PageInfo;

import java.util.List;
import java.util.Map;

/**
 * Service基类
 * @param <PK> 主键
 * @param <T>  实体类型
 * @author pyc
 * @date 2020/10/27 22:09
 */
public interface BaseService<PK, T extends AnyviewEntity> {

	/**
	 * 插入
	 * @param entity
	 * @return 更新行数
	 * @see {@link BaseDao#insert(AnyviewEntity)}
	 */
	Long insert(T entity);

	/**
	 * 批量插入
	 * @param entityList
	 * @return 更新行数
	 */
	Long insertAll(List<T> entityList);

	/**
	 * 更新(根据主键)
	 * @param entity
	 * @return 更新行数
	 * @see {@link BaseDao#update(AnyviewEntity)}
	 */
	Long update(T entity);

	/**
	 * 删除(根据主键)
	 * @param pk 主键
	 * @return 更新行数
	 * @see {@link BaseDao#delete(PK)}
	 */
	Long delete(PK pk);

	/**
	 * 批量删
	 * @param pks
	 * @return
	 * @see {@link #delete(Object)}
	 */
	Long deleteAll(PK... pks);

	/**
	 * 批量删
	 * @param pks
	 * @return
	 * @see {@link #delete(Object)}
	 */
	Long deleteAll(List<PK> pks);

	/**
	 * 根据主键查数据
	 * @param pk
	 * @return
	 */
	T find(PK pk);

	/**
	 * 根据条件查询
	 * @param key   键
	 * @param value 值
	 * @return 返回查询结果的第一个
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	T find(
            String key,
            Object value
    );

	/**
	 * 根据条件查询
	 * @param params 查询条件
	 * @return 返回查询结果的第一个
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	T find(Map<String, Object> params);

	/**
	 * 根据条件查询
	 * @param params 查询条件
	 * @param useEnabled 表示是否使用Enabled字段 , 可为null
	 * @return 返回查询结果的第一个
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	T find(
            Map<String, Object> params,
            Boolean useEnabled
    );

	/**
	 * 根据条件查询
	 * @param key   键
	 * @param value 值
	 * @return 返回所有查询结果
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	List<T> findList(
            String key,
            Object value
    );

	/**
	 * 根据条件查询
	 * @param params 查询条件
	 * @return 返回所有查询结果
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	List<T> findList(Map<String, Object> params);

	/**
	 * 根据条件查询
	 * @param params     查询条件
	 * @param useEnabled 表示是否使用Enabled字段 , 可为null
	 * @return 返回所有查询结果
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	List<T> findList(
            Map<String, Object> params,
            Boolean useEnabled
    );

	/**
	 * 无参的findList
	 * @return
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	List<T> findAll();

	/**
	 * 查询一个
	 * @param entity
	 * @return
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	T findByEntity(T entity);

	/**
	 * 根据实体的非空属性查询(使用反射创建Map)
	 * @param entity 实体
	 * @return 返回所有查询结果
	 * @see {@link BaseDao#findByParams(Map)}
	 */
	List<T> findListByEntity(T entity);

	/**
	 * 分页,借助pageHelper插件
	 * @param pageable 分页的东西,包装成一个对象
	 * @return 返回一个pageHelper的PageInfo
	 * @see {@link BaseDao#findByPage(Map)}
	 */
	PageInfo<T> findByPage(AnyviewPageable pageable);

	/**
	 * 分页
	 * @param pageNumber 如果为null , 表示不分页
	 * @param pageSize   如果为null , 表示不分页
	 * @param params     自定义参数 , 用于{@link BaseDao#findByPage(Map)}
	 * @return
	 * @see {@link BaseDao#findByPage(Map)}
	 */
	PageInfo<T> findByPage(
            Integer pageNumber,
            Integer pageSize,
            Map<String, Object> params
    );


	/**
	 * 某道题目的代码库是否弃用,1表示正常使用，0表示弃用
	 * @param pid
	 * @return
	 */
   // ResultDto changeCodeBaseStatus(Integer pid);







}
