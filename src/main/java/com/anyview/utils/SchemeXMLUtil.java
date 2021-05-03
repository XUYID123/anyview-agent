package com.anyview.utils;

import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.springframework.util.StringUtils;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SchemeXMLUtil {

    //获取exercise表的内容 包含题目和学生答案，更多是获取学生作业的作用
    public static String exerciseContent(String xmlContent) throws DocumentException {
        return StringUtils.isEmpty(xmlContent) ? null : DocumentHelper.parseText(xmlContent).getRootElement().getText();
    }

}

