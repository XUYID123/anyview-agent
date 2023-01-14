package com.anyview.exercise.util;

import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;

/**
 * Xml相关的工具类
 * @Author xql
 * @Date 2020.4.3
 */
public class XmlUtil {

    private DocumentBuilderFactory documentBuilderFactory;

    private DocumentBuilder documentBuilder;

    public XmlUtil() {
        // 创建工厂
        documentBuilderFactory = DocumentBuilderFactory.newInstance();
        // 创建builder
        try {
            documentBuilder = documentBuilderFactory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            e.printStackTrace();
        }
    }

    /**
     * 将普通文本转为xml文本
     * @param tagName 标签名称
     * @param str 文本内容
     * @return xml文本
     */
    public String convertToXmlText(String tagName, String str) {
        Document document = documentBuilder.newDocument();
        // standalone用来表示该文件是否呼叫其它外部的文件。若值是 ”yes” 表示没有呼叫外部文件
        document.setXmlStandalone(true);
        // 创建标签
        Element element = document.createElement(tagName);
        // 写入内容
        element.setTextContent(str);
        document.appendChild(element);
        // 把doc内容输出到具体的xml文件或者转化为string
        TransformerFactory formerFactory = TransformerFactory.newInstance();
        Transformer transformer = null;
        try {
            transformer = formerFactory.newTransformer();
        } catch (TransformerConfigurationException e) {
            e.printStackTrace();
            return null;
        }
        // 换行
        transformer.setOutputProperty(OutputKeys.INDENT, "YES");
        // 文档字符编码
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        /* 作用：StreamResult 是将源文件转换为字符流放到file或者其他Result类中*/
        StringWriter writer = new StringWriter();
        try {
            transformer.transform(new DOMSource(document), new StreamResult(writer));
        } catch (TransformerException e) {
            e.printStackTrace();
        }
        return writer.toString();
    }

    //获取exercise表的内容 包含题目和学生答案，更多是获取学生作业的作用
    public static String exerciseContent(String xmlContent) throws DocumentException {
        org.dom4j.Document document;
        if (StringUtils.isEmpty(xmlContent)) {
            return null;
        } else {
            document = DocumentHelper.parseText(xmlContent);
        }
        return document.getRootElement().getText();
    }

}
