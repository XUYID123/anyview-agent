package com.anyview.dto;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Date;

/**
 * 学生在线状态dto
 * @author Makonike
 * @date 2021-11-25 20:25
 **/
@Data
@AllArgsConstructor
public class StudentStatus {

    /** 学生id */
    private Long userId;

    /** 角色id 考虑到扩展使用 一般为3，3表示学生 */
    private Long roleId;

    /**
     * 301-该学生上线
     * 302-该学生下线
     * 403-滞留页面超时
     */
    private Integer statusType;

    /**
     * 当前记录时间
     */
    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    private Date recordTime;

    /**
     * 在线时间
     */
    private Integer onLineTime;

    /**
     * 登陆ip
     */
    private String onLineIp;

    /**
     * 最后登陆时间
     */
    @JSONField(format = "yyyy-MM-dd HH:mm:ss")
    private Date lastLoginDate;

    public StudentStatus() {
        recordTime = new Date();
    }

    public StudentStatus(Long userId, Long roleId, Integer statusType) {
        this();
        this.userId = userId;
        this.roleId = roleId;
        this.statusType = statusType;
    }

    public StudentStatus(Long userId, Long roleId, Integer statusType, String onLineIp, Date lastLoginDate) {
        this();
        this.userId = userId;
        this.roleId = roleId;
        this.statusType = statusType;
        this.onLineIp = onLineIp;
        this.lastLoginDate = lastLoginDate;
    }

    public StudentStatus(Long userId, Long roleId, Integer statusType, Integer onLineTime) {
        this();
        this.userId = userId;
        this.roleId = roleId;
        this.statusType = statusType;
        this.onLineTime = onLineTime;
    }
}
