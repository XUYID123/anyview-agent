package com.anyview.service.impl;

import com.anyview.dao.BaseDao;
import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.AnyviewEntity;
import com.anyview.entity.College;
import com.anyview.service.BaseService;
import com.anyview.utils.JsonUtil;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;

import java.util.*;

/**
 * ServiceImpl基类
 * 
 * @param <PK> 主键
 * @param <T>  实体类型
 * @author pyc
 * @date 2020/10/27 22:09
 */
public abstract class BaseServiceImpl<PK, T extends AnyviewEntity> implements BaseService<PK, T> {

	/** 一个键 */
	private static final String USE_ENABLED = "useEnabled";

	protected BaseDao<PK, T> baseDao;

	/**
	 * 设置baseDao , 务必加上@PostConstruct
	 * 
	 * @see {@link javax.annotation.PostConstruct}
	 */
	protected abstract void setBaseDao();

	/**
	 * 检查当前用户是否具有对该主键的修改权限
	 * 
	 * @param pk
	 */
	protected void checkBeforeUpdate(PK pk) {
		/**
		 * ... do something
		 * maybe use CurrentUserInfo.get();
		 */
	}

	/**
	 * 检查当前用户是否具有对该实体的修改权限
	 * 
	 * @param entity
	 */
	protected void checkBeforeUpdate(T entity) {
		/**
		 * ... do something
		 * maybe use CurrentUserInfo.get();
		 */
	}

	/**
	 * 检查当前主键对应的实体是否具备删除条件
	 * 
	 * @param pk
	 */
	protected void checkBeforeDelete(PK pk) {
		// ... do something (自定义删除规则)
	}

	@Override
	public Long insert(T entity) {
		return baseDao.insert(entity);
	}

	@Override
	public Long insertAll(List<T> entityList) {
		return baseDao.insertAll(entityList);
	}

	@Override
	public Long update(T entity) {
		checkBeforeUpdate(entity);
		return baseDao.update(entity);
	}

	@Override
	public Long delete(PK pk) {
		checkBeforeDelete(pk);
		checkBeforeUpdate(pk);
		return baseDao.delete(pk);
	}

	@SafeVarargs
	@Override
	public final Long deleteAll(PK... pks) {
		return pks != null ? deleteAll(Arrays.asList(pks)) : 0L;
	}

	@Override
	public Long deleteAll(List<PK> pks) {
		return pks.stream().mapToLong(this::delete).sum();
	}

	@Override
	public T find(PK pk) {
		return baseDao.find(pk);
	}

	@Override
	public T find(
			String key,
			Object value) {
		return find(Collections.singletonMap(Objects.requireNonNull(key), value));
	}

	@Override
	public T find(Map<String, Object> params) {
		return find(params, null);
	}

	@Override
	public T find(
			Map<String, Object> params,
			Boolean userEnabled) {
		List<T> list = findList(Objects.requireNonNull(params), userEnabled);
		return list.size() > 0 ? list.get(0) : null;
	}

	@Override
	public List<T> findList(
			String key,
			Object value) {
		return findList(Collections.singletonMap(Objects.requireNonNull(key), value));
	}

	@Override
	public List<T> findAll() {
		return findList(Collections.emptyMap());
	}

	@Override
	public List<T> findList(Map<String, Object> params) {
		return findList(params, null);
	}

	@Override
	public List<T> findList(
			Map<String, Object> params,
			Boolean useEnabled) {
		if (useEnabled != null) {
			params.put(USE_ENABLED, useEnabled);
		}
		return baseDao.findByParams(params);
	}

	@Override
	public List<T> findListByEntity(T entity) {
		return findList(JsonUtil.cast(Objects.requireNonNull(entity)));
	}

	@Override
	public T findByEntity(T entity) {
		final List<T> list = findListByEntity(entity);
		return list.size() > 0 ? list.get(0) : null;
	}

	@Override
	public PageInfo<T> findByPage(
			Integer pageNumber,
			Integer pageSize,
			Map<String, Object> params) {
		return findByPage(new AnyviewPageable(pageNumber, pageSize, params));
	}

	@Override
	public PageInfo<T> findByPage(AnyviewPageable pageable) {
		if (pageable.isPageable()) {
			/*
			 * 什么时候会导致不安全的分页？
			 * 官方文档: https://github.com/pagehelper/Mybatis-PageHelper/blob/master/wikis/en/
			 * HowToUse.md#4-%E4%BB%80%E4%B9%88%E6%97%B6%E5%80%99%E4%BC%9A%E5%AF%BC%E8%87%B4
			 * %E4%B8%8D%E5%AE%89%E5%85%A8%E7%9A%84%E5%88%86%E9%A1%B5
			 */
			PageHelper.startPage(pageable.getPageNumber(), pageable.getPageSize());
		}

		return new AnyviewPageInfo<>(baseDao.findByPage(pageable.getParams()));
	}
}
