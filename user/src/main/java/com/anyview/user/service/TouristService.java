package com.anyview.user.service;

import com.anyview.entity.TouristCode;
import com.anyview.service.BaseService;

import javax.xml.crypto.Data;
import java.util.Date;

/**
 * @author ou`zi`ming
 * @date 2024年06月03日18时
 * discription
 */
public interface TouristService extends BaseService<Integer, TouristCode> {
    /**
     *
     * @param num 添加的数量
     * @param numOfaClass 一个班级的数量
     * @param pressId 专业id
     * @param bid 书本id
     * @param expireTime 过期时间
     * @param userId 用户id
     * @return 成功插入数据的数量
     */
    long addTouristCode(int num, int numOfaClass, int pressId, long bid, Date expireTime, long userId, int lifespan);

    /**
     * 查询算法序号
     * @param str 算法序列
     * @return
     */
    boolean checkTouristCode(String str);
}
