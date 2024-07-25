package com.anyview.user.controller;

import com.anyview.dto.ResultDto;
import com.anyview.user.service.TouristService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * @author cjm
 */
@RestController
public class TouristController {

    @Resource
    private TouristService touristService;

    /**
     * 游客注册
     */
    @PostMapping("/touristRegister")
    public ResultDto<?> register(String username,
                                 String name,
                                 String password,
                                 String checkPassword,
                                 String email, String sex,
                                 String authCode,
                                 @RequestParam("touristCode") String touristCode) {
        // 参数校验
        if (StringUtils.isAnyBlank(username, name, password, checkPassword, email, sex, authCode)) {
            throw new RuntimeException("请将信息填写完毕再提交");
        }
        int result = touristService.touristRegister(username, name, password, checkPassword, email, sex, authCode, touristCode);
        if (result != 1) {
            // 注册失败
            return ResultDto.buildSuccessMessage("注册失败");
        }
        return ResultDto.buildSuccessMessage("注册成功");
    }
}
