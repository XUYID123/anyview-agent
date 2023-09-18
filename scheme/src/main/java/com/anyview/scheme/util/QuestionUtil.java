package com.anyview.scheme.util;

import com.anyview.entity.QuestionBank;
import com.anyview.scheme.service.QuestionBankService;
import com.anyview.scheme.service.QuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;

/**
 * 题目和实验题和练习题相同的代码封装一下
 * @author hxj
 * @date 2023-9-16
 */
@Component
public class QuestionUtil {

    @Resource
    QuestionBankService questionBankService;

    /**
     * 下载题目前对response的封装
     * @param bankId
     * @param response
     * @throws IOException
     */
    public void downloadPrepared(Long bankId, HttpServletResponse response) throws IOException {
        QuestionBank questionBank = questionBankService.find(bankId);
        String fileName = questionBank.getName() +
                new SimpleDateFormat("yyyyMMddHHmmss").format(questionBank.getUpdatedDate());

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String finalFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + finalFileName + ".xlsx");
    }
}
