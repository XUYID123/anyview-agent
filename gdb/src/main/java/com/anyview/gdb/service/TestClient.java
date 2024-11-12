package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "test-service")
@Service
public interface TestClient {


    @PutMapping("/test/score")
    public ResultDto<?> updateScore(@RequestParam("testId") Integer testId,
                                    @RequestParam("sid") Integer sid,
                                    @RequestParam("cid") Integer cid,
                                    @RequestParam("eid") Integer eid,
                                    @RequestParam("pid") Integer pid,
                                    @RequestParam("passed") Integer passed);

    @GetMapping("/test/score")
    public ResultDto<?> getScore(@RequestParam("testId") Integer testId,
                                 @RequestParam("sid") Integer sid,
                                 @RequestParam("cid") Integer cid,
                                 @RequestParam("eid") Integer eid,
                                 @RequestParam("pid") Integer pid);

}
