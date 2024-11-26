package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 23217
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("studenttable")
public class StudentTable {
    @TableId(value = "SID", type = IdType.AUTO)
    private Long sId;

    @TableField("SName")
    private String studentName;

    @TableField("Ssex")
    private String sex;

    @TableField("UnID")
    private Long unId;

    /**
     * 学号
     */
    @TableField("Sno")
    private String sno;

    @TableField("SPsw")
    private String psw;

    @TableField("Enabled")
    private Integer enabled;

    @TableField("LoginStatus")
    private Integer loginStatus;

    @TableField("EMAIL")
    private String email;

    @TableField("IS_LOCKED")
    private Integer isLocked;

    @TableField("LOCKED_DATE")
    private String lockedDate;

    @TableField("LOGIN_FAILURE_COUNT")
    private Integer loginFailureCount;

    @TableField("LAST_LOGIN_DATE")
    private String lastLoginDate;

    @TableField("LAST_LOGIN_IP")
    private String lastLoginIp;

    @TableField("CreateTime")
    private String createTime;

    @TableField("UpdateTime")
    private String updateTime;

    @TableField("CreatePersonId")
    private String createPersonId;

    @TableField("CreatePersonRoleId")
    private String createPersonRoleId;

    @TableField("UpdatePersonId")
    private String updatePersonId;

    @TableField("UpdatePersonRoleId")
    private String updatePersonRoleId;

    @TableField("onlineTime")
    private String onlineTime;

    @TableField("State")
    private Integer state;

    @TableField("IS_TOURIST")
    private Integer isTourist;


}
