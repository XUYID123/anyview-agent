package com.anyview.user.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.AccessControl;
import com.anyview.user.bo.AddAccessBo;
import com.anyview.user.dto.AccessControlDto;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @author junfu
 * @description
 * @date 2021/5/28 20:25
 */
public interface AccessControlService {
    /**
     * 添加一个权限到权限表
     *
     * @param url         权限
     * @param description 权限描述
     * @return 返回数据库数据改变行数
     */
    Long addUrl(String url, String description);

    /**
     * 赋予某个角色某种权限
     *
     * @param roleId   角色id
     * @param accessId 权限id
     * @return 返回数据库数据改变行数
     */
    Long addUrlToRole(Long roleId, Long accessId);

    /**
     * 通过权限url查询权限id
     *
     * @param url 权限url
     * @return 返回权限id
     */
    Long findUrlId(String url);

    /**
     * 给某些角色添加新权限
     *
     * @param addAccessBo 相关信息的封装类
     * @return 返回添加结果
     */
    ResultDto<?> addAccessToRoles(@RequestBody AddAccessBo addAccessBo);

    /**
     * 查询数据库access_controller表的全部数据
     *
     * @return List<AccessControl>
     */
    ResultDto<List<AccessControl>> listAccess();

    List<AddAccessBo> listAccessControlRole(String url,Long roleId);

    Integer deleteAccess(Long accessId,Long roleId);

    Integer updateAccess(AddAccessBo addAccessBo);
}
