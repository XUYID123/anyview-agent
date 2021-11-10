package com.anyview.entity.base;

import com.anyview.constants.EnumConstants;
import com.anyview.dto.UserInfo;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 多角色控制(需要角色的权限id以及在表上的id)
 * @author pyc
 * @date 2021/1/25 19:47
 */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class MultiRoleControllable extends SingleRoleControllable {

    /**
     * 创建者id
     */
    protected Long roleIdOfCreatedBy;

    /**
     * 更新者id
     */
    protected Long roleIdOfUpdatedBy;

    @JsonIgnore
    public final Long getRoleIdOfCreatedBy() {
        return roleIdOfCreatedBy;
    }

    @JsonIgnore
    public final Long getRoleIdOfUpdatedBy() {
        return roleIdOfUpdatedBy;
    }

    public void setUpdatedUserData(UserInfo userInfo){
        this.roleIdOfUpdatedBy = userInfo.getRoleId();
        super.updatedBy = userInfo.getName();
        super.idOfUpdatedBy = userInfo.getId();
        super.updatedDate = new Date();
    }

    public void setCreatedUserData(UserInfo userInfo){
        this.roleIdOfCreatedBy = userInfo.roleIdOfCreatedBy;
        super.createdBy = userInfo.getName();
        super.idOfCreatedBy = userInfo.getIdOfCreatedBy();
        super.createdDate = new Date();
    }

    /** 判断创造者是否是教师 */
    public boolean createPersonIsTeacher(){
        return roleIdOfCreatedBy.equals(EnumConstants.authorityEnum.teacher.getValue());
    }

    /** 判断创建者是否是学生 */
    public boolean createPersonIsSuperManager() {
        return roleIdOfCreatedBy.equals(EnumConstants.authorityEnum.superManager.getValue());
    }

    public boolean createPersonIsSchoolManager() {
        return roleIdOfCreatedBy.equals(EnumConstants.authorityEnum.schoolManager.getValue());

    }
}
