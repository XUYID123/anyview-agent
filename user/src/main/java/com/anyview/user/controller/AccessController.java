package com.anyview.user.controller;

import com.anyview.constants.ResultCodeEnum;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.entity.AccessControl;
import com.anyview.user.bo.AddAccessBo;
import com.anyview.user.dto.AccessControlDto;
import com.anyview.user.service.AccessControlService;
import com.anyview.user.utils.RedisStrongUtil;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author junfu
 * @description
 * @date 2021/5/27 22:02
 */
@RestController
@RequestMapping("/access")
public class AccessController {
    @Resource
    private AccessControlService accessControlService;

    @PostMapping("/addUrl")
    public ResultDto<?> addUrl(@RequestParam("url") String url, @RequestParam("description") String description) {
        if (accessControlService.findUrlId(url) != null) {
            return ResultDto.buildSimpleErrorMessage("该权限已存在数据库");
        }
        return accessControlService.addUrl(url, description) > 0 ? ResultDto.buildSuccessData("添加成功") : ResultDto.buildSimpleErrorMessage("添加失败");
    }

    @PostMapping("/addUrlToRole")
    public ResultDto<?> addUrlToRole(@RequestParam("roleId") Long roleId, @RequestParam("url") String url) {
        if (accessControlService.addUrlToRole(roleId, accessControlService.findUrlId(url)) > 0) {
            RedisStrongUtil.del("access_" + roleId);
            return ResultDto.buildSuccessData("添加成功");
        }
        return ResultDto.buildSimpleErrorMessage("添加失败");
    }

    @PostMapping("/addAccessToRoles")
    public ResultDto<?> addAccessToRoles(@RequestBody AddAccessBo addAccessBo) {
        return accessControlService.addAccessToRoles(addAccessBo);
    }

    @GetMapping("/listAccess")
    public ResultDto<List<AccessControl>> listAccess() {
        return accessControlService.listAccess();
    }

    @GetMapping("/list")
    public ResultDto<List<AddAccessBo>> listAccessControlRole(String url, Long roleId) {
        return ResultDto.buildSuccessData(accessControlService.listAccessControlRole(url, roleId));
    }

    @PostMapping("/addAccessToRole")
    public ResultDto<?> addUrlToRole(@RequestParam("roleId") Long roleId, @RequestParam("accessId") Long accessId) {
        if (accessControlService.addUrlToRole(roleId, accessId) > 0) {
            RedisStrongUtil.del("access_" + roleId);
            return ResultDto.buildSuccessData("添加成功");
        }
        return ResultDto.buildSimpleErrorMessage("添加失败");
    }

    @GetMapping("/deleteAccess")
    public ResultDto<?> deleteAccess(Long accessId, Long roleId) {
        accessControlService.deleteAccess(accessId, roleId);
        return ResultDto.buildSuccessMessage("删除成功");
    }

    @PostMapping("/update")
    public ResultDto<?> updateAccess(@RequestBody AddAccessBo addAccessBo) {
        accessControlService.updateAccess(addAccessBo);
        return ResultDto.buildSuccessMessage("更新成功");
    }


}
