package com.anyview.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * @Author CZM
 * @create 2020/10/20 15:38
 * 权限控制实体
 */
@Data
@NoArgsConstructor
public class AccessControl implements AnyviewEntity {
    /**
     * 主键id
     */
    private Long id;
    /**
     * 单个权限
     */
    private String access;
    /**
     * 单个权限描述
     */
    private String description;
    /**
     * 可访问url列表
     */
    private Set<String> url;
    /**
     * 角色id
     */
    private Long roleId;

}
