package com.anyview.scheme.controller;

import com.anyview.constants.CommonOperation;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.scheme.service.LabQuestionService;
import com.anyview.scheme.service.PracticeQuestionService;
import com.anyview.scheme.util.SchemeApplicationHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 实验题controller
 * @author fzw
 * @date 2022-05-10 14:58
 */

@Slf4j
@RestController
@RequestMapping("/labQuestion")
public class LabQuestionController {

    @Autowired
    private LabQuestionService labQuestionService;

    /**
     * 传入zip获取实验题对象
     * @param zip zip文件
     */
    @PostMapping("/getFromZip")
    public ResultDto<LabQuestion> getQuestionFromExcel(@RequestParam("zip") MultipartFile zip,
                                                       Integer language) {
        return null;
    }


    /**
     * 删除实验题
     * @param ids 题目id数组
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public ResultDto deleteQuestions(@RequestParam("ids") List<Long> ids) {
        Long deleteNum = labQuestionService.deleteAll(ids);
        return ResultDto.buildSuccessData("删除成功," + "共删除了" + deleteNum + "条数据");
    }


    /**
     * 添加题目进去作业表时，题目列表查询
     */
    @GetMapping("/homework" + CommonOperation.LIST)
    public ResultDto<PageInfo<LabQuestion>> list(
            Integer pageNumber,
            Integer pageSize,
            String sortPropertyName,
            String sortRule,
            String questionBankName,
            String schemeName,
            Long schemeId
    ) {
        Map<String, Object> params = new HashMap<>();
        params.put("user", SchemeApplicationHelper.getCurrentUserInfo());
        params.put("sortPropertyName", sortPropertyName);
        params.put("sortRule", sortRule);
        params.put("questionBankName", questionBankName);
        params.put("schemeName", schemeName);
        if (questionBankName != null && !"".equals(questionBankName)) {
            params.put("schemeId", schemeId);
        }
        return ResultDto.buildSuccessData(labQuestionService.findPageAnother(pageNumber, pageSize, params));
    }



}
