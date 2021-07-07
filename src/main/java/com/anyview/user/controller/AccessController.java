package com.anyview.user.controller;

import com.anyview.dto.ResultDto;
import com.anyview.user.service.AccessControlService;
import com.anyview.user.utils.RedisStrongUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author junfu
 * @description
 * @date 2021/5/27 22:02
 */
@RestController
@RequestMapping("/access")
public class AccessController {

    @Autowired
    private AccessControlService accessControlService;

    @PostMapping("addUrl")
    public ResultDto<?> addUrl(String url){
        return accessControlService.addUrl(url)>0?ResultDto.buildSuccessData("添加成功"):ResultDto.buildSimpleErrorMessage("添加失败");
    }

    @PostMapping("addUrlToRole")
    public ResultDto<?> addUrlToRole(Long roleId,Long accessId){
        try {
            if (accessControlService.addUrlToRole(roleId,accessId)>1){
                RedisStrongUtil.del("access_" + roleId);
                return ResultDto.buildSuccessData("添加成功");
            }
        } catch (Exception exception) {
            exception.printStackTrace();
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }
        return ResultDto.buildSimpleErrorMessage("添加失败");
    }

}
