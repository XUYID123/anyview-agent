package com.anyview.scheme.util;

import org.springframework.stereotype.Component;


import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;

/**
 * @author cjm
 * @date 2024-1-18
 */
@Component
public class CodeVersionsUtil {

    /**
     * 通用的下载前对response的封装
     * @param response
     * @throws IOException
     */
    public void downloadPrepared(HttpServletResponse response, String fileName) throws IOException {
        response.setContentType("application/vnd.ms-excel");
        response.setCharacterEncoding("utf-8");
        // 防止中文乱码
        String finalFileName1 = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + finalFileName1 + ".xlsx");
    }

}
