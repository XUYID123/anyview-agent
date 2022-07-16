package com.anyview.dto;


import com.anyview.entity.base.MultiRoleControllable;
import com.anyview.entity.base.Recoverable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/10/23 14:18
 * 保存在token里的用户信息
 */
@EqualsAndHashCode(callSuper = false)
@Data
@NoArgsConstructor
public class UserInfo extends MultiRoleControllable implements Serializable {

    /**
     * 这个用户在表中的id主键
     */
    protected Long id;

    /**
     * 权限id , -1 超管 , 0 教师 , 1 校级管理员 , 3 学生
     */
    protected Long roleId;

    /**
     * 用户的姓名
     */
    protected String name;

    /**
     * 学校id
     */
    protected Long schoolId;

    public UserInfo(String name) {
        this.name = name;
    }

    public UserInfo(User user) {
        id = user.getId();
        roleId = user.getRoleId();
        name = user.getName();
        schoolId = user.getSchoolId();
    }

    @JsonIgnore
    public final boolean isManager() {
        return isSuperManager() || isSchoolManager();
    }

    @JsonIgnore
    public final boolean isSuperManager() {
        return AnyviewRole.as(roleId).isSuperManager();
    }

    @JsonIgnore
    public final boolean isSchoolManager() {
        return AnyviewRole.as(roleId).isSchoolManager();
    }

    @JsonIgnore
    public final boolean isTeacher() {
        return AnyviewRole.as(roleId).isTeacher();
    }

    @JsonIgnore
    public final boolean isStudent() {
        return AnyviewRole.as(roleId).isStudent();
    }

}
