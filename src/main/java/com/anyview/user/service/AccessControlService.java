package com.anyview.user.service;

import com.anyview.dto.ResultDto;
import com.anyview.service.BaseService;

/**
 * @author junfu
 * @description
 * @date 2021/5/28 20:25
 */
public interface AccessControlService {
    Long addUrl(String url);

    Long addUrlToRole(Long roleId, Long accessId);

    void updateRedis(Long roleId);

    Long findUrlId(String url);
}
