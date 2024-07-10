package com.anyview.utils;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.UserInfo;
import com.anyview.entity.AnyviewEntity;

import java.lang.reflect.Field;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @author pyc
 * @date 2021/1/25 15:04
 */
public abstract class AnyviewEntitySetter {

	private static final String[] fieldNames = {
			"createdDate",
			"idOfCreatedBy",
			"roleIdOfCreatedBy",
			"updatedDate",
			"idOfUpdatedBy",
			"roleIdOfUpdatedBy",
			"enabled"
	};

	private static final Map<Class<?>, Map<String, Field>> classFieldMap = new HashMap<>();

	private static synchronized Map<String, Field> initClassFields(Class<?> clazz) {
		Map<String, Field> fieldMap;
		if ((fieldMap = classFieldMap.get(clazz)) != null) {
			return fieldMap;
		}

		Class<?> it = Objects.requireNonNull(clazz);

		// 从当前类不断向上迭代, 获取所有的Field[]
		Stream.Builder<Field[]> builder = Stream.builder();

		while (it != null) {
			builder.add(it.getDeclaredFields());
			it = it.getSuperclass();
		}

		List<Field> allFields = builder.build().flatMap(Arrays::stream).collect(Collectors.toList());

		fieldMap = new HashMap<>();

		for (Field field : allFields) {
			field.setAccessible(true);
			// 判断是否存在重复的Field
			if (fieldMap.put(field.getName(), field) != null) {
				throw new RuntimeException("duplicate field: " + field);
			}
		}

		classFieldMap.put(clazz, fieldMap);
		return fieldMap;
	}

	public static void setNewestInfo(AnyviewEntity entity) {
		Class<?> clazz = entity.getClass();

		Map<String, Field> fieldMap;

		if ((fieldMap = classFieldMap.get(clazz)) == null) {
			fieldMap = initClassFields(clazz);
		}

		// 当前用户信息
		UserInfo currentUserInfo = CurrentUserInfo.get();

		try {
			// 获取id主键
			Field idField = fieldMap.get("id");
			Object id = idField != null ? idField.get(entity) : null;

			for (String fieldName : fieldNames) {
				Field field = fieldMap.get(fieldName);
				if (field == null) {
					continue;
				}
				// 如果是新插入的
				if (id == null || id.equals(0L)) {
					switch (fieldName) {
						case "createdDate":
							field.set(entity, new Date());
							break;
						case "idOfCreatedBy":
							field.set(entity, currentUserInfo.getId());
							break;
						case "roleIdOfCreatedBy":
							field.set(entity, currentUserInfo.getRoleId());
							break;
					}
				}
				// 默认的
				switch (fieldName) {
					case "updatedDate":
						field.set(entity, new Date());
						break;
					case "idOfUpdatedBy":
						field.set(entity, currentUserInfo.getId());
						break;
					case "roleIdOfUpdatedBy":
						field.set(entity, currentUserInfo.getRoleId());
						break;
					case "enabled":
						field.set(entity, true);
						break;
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			throw new RuntimeException(e);
		}
	}

}
