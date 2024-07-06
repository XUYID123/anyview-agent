package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author ou`zi`ming
 * @date 2024年06月03日16时
 * discription
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TouristCode implements AnyviewEntity{
    /** 主键id */
    private int codeId;

    /** 出版社id */
    private int pressId;

    /** 过期时间 */
    private Date expireTime;

    /** 激活时间 */
    private Date activateTime;

    /** 创建时间 */
    private Date createTime;

    /** 删除标志位：0，已删除  1，没被删除 */
    private int enabled;

    /** 使用状态：0-未激活，1-已激活，2-已过期 */
    private int status;

    /** 算法序号 */
    private String code;

    /** 使用者id */
    private  int sid;

    /** 该码绑定的班级id */
    private int cid;

    /** 该码绑定的书本id */
    private int bid;

    /** 有效天数 */
    private int lifespan;
}
