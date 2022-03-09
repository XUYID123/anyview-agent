package com.anyview.exercise.controller;

import com.anyview.dto.ResultDto;
import com.anyview.exercise.service.CodeBaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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



    @PostMapping("/batch")
    public ResultDto batchInspection() {
        return codeBaseService.batchInspection();
    }

}