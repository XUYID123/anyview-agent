package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学生在线状态dto
 * @author Makonike
 * @date 2021-11-25 20:25
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StudentStatus {

    /** 学生id */
    private Long userId;

    /** 角色id 考虑到扩展使用 一般为3 */
    private Long roleId;

    /**
     * 301-该学生上线
     * 302-该学生下线
     * 403-滞留页面超时
     */
    private Integer statusType;
}
