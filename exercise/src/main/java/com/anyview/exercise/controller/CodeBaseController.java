package com.anyview.exercise.controller;

import com.anyview.dto.AnyviewRole;
import com.anyview.dto.CurrentUserInfo;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.exercise.service.CodeBaseService;
import com.anyview.utils.JwtUtil;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * @author dyr
 * @date 2022/1/21
 * @apiNote
 */
@RestController
@RequestMapping("/codeBase")
public class CodeBaseController {

    @Autowired
    private CodeBaseService codeBaseService;

    @PostMapping("/batchBeforeBeginTime")
    public ResultDto<?> batchInspection(Integer status) {
        return codeBaseService.batchInspection(status);
    }


    @PostMapping("/batchAfterBeginTime")
    public ResultDto<?> batchInspection(Integer status, String date) throws ParseException {
        return codeBaseService.batchInspectionAfterTime(status, date);
    }

    @PutMapping("/changeCodeBaseStatus")
    public ResultDto<?> changeCodeBaseStatus(Integer pid) {
        return codeBaseService.changeCodeBaseStatus(pid);
    }


    @PutMapping("/init")
    public ResultDto<?> changeMostSimilarityStatus() {
        return codeBaseService.changeMostSimilarityStatus();
    }


    @GetMapping("/getSimilarityContent")
    public ResultDto<?> getSimilarityContent(@RequestHeader("token") String token,
                                          Long eid1,
                                          Long eid2) throws DocumentException {
        Long createId = JwtUtil.getCurrentUser(token).getId();
       return   codeBaseService.getSimilarityContent(eid1,eid2,createId);
    }


    @GetMapping("/getMostSimilarityStudents")
    public ResultDto<?> getMostSimilarityStudents(Integer [] eids){
        List<Integer> eidList =new ArrayList<>();
        for (Integer eid : eids) {
            eidList.add(eid);
        }
        return codeBaseService.getMostSimilarityStudents(eidList);
    }

    @PutMapping("/completeResult")
    public ResultDto<?>  completeResult(){
        return codeBaseService.completeResult();
    }

    @GetMapping("/stuMostSimilarCompare")
    public ResultDto<?> stuMostSimilarCompare(@RequestParam Long eid){
        UserInfo currentUser = CurrentUserInfo.get();
        AnyviewRole role = AnyviewRole.as(currentUser.getRoleId());
        if (!role.isTeacher() && !role.isManager()) {
            throw new RuntimeException("权限不足");
        }
        return codeBaseService.stuMostSimilarCompare(eid);
    }

    @GetMapping("test")
    public  ResultDto<?> test(){
        return codeBaseService.test();
    }

}