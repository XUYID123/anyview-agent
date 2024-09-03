package com.anyview.utils;

import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.util.StringUtils;

public class SchemeXMLUtil {

    /** 获取exercise表的内容 包含题目和学生答案，更多是获取学生作业的作用 */
    public static String exerciseContent(String xmlContent) throws DocumentException {
        return StringUtils.isEmpty(xmlContent) ? null : DocumentHelper.parseText(xmlContent).getRootElement().getText();
    }

}

