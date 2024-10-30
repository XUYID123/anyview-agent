package com.anyview.test.controller;

import com.anyview.test.utils.TestApplicationHelper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    @GetMapping("/healthz")
    public String health() {
        return "ok";
    }

    @GetMapping("/userinfo")
    public Object userinfo() {
        return TestApplicationHelper.getCurrentUserInfo();
    }

}
