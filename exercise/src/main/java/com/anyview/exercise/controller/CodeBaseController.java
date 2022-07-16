package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.exercise.service.CodeBaseService;
import com.anyview.utils.JwtUtil;
import com.sun.mail.imap.protocol.INTERNALDATE;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author dyr
 * @data 2022/1/21
 * @apiNote
 */
@RestController
@RequestMapping("/codeBase")
public class CodeBaseController {


    @Autowired
    private CodeBaseService codeBaseService;


    @PostMapping("/batchBeforeBeginTime")
    public ResultDto batchInspection(Integer status) {
        return codeBaseService.batchInspection(status);
    }


    @PostMapping("/batchAfterBeginTime")
    public ResultDto batchInspection(Integer status, String date) throws ParseException {
        return codeBaseService.batchInspectionAfterTime(status, date);
    }



    @PutMapping("/changeCodeBaseStatus")
    public ResultDto changeCodeBaseStatus(Integer pid) {
        return codeBaseService.changeCodeBaseStatus(pid);
    }


    @PutMapping("/init")
    public ResultDto changeMostSimilarityStatus() {
        return codeBaseService.changeMostSimilarityStatus();
    }


    @GetMapping("/getSimilarityContent")
    public ResultDto getSimilarityContent(@RequestHeader("token") String token,
                                          Long eid1,
                                          Long eid2) throws DocumentException {
        Long createId = JwtUtil.getCurrentUser(token).getId();
       return   codeBaseService.getSimilarityContent(eid1,eid2,createId);
    }


    @GetMapping("/getMostSimilarityStudents")
    public  ResultDto getMostSimilarityStudents(Integer [] eids){
        List<Integer> eidList =new ArrayList<>();
        for (Integer eid : eids) {
            eidList.add(eid);
        }
      return   codeBaseService.getMostSimilarityStudents(eidList);
    }


    @PutMapping("/completeResult")
    public  ResultDto  completeResult(){
        return  codeBaseService.completeResult();
    }



    @GetMapping("test")
    public  ResultDto test(){
        return codeBaseService.test();
    }



}