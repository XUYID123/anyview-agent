package com.anyview.gdb.utils;

import com.anyview.gdb.dto.QuestionRes;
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

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-21 22:21
 *
<?xml version="1.0" encoding="UTF-8"?>
<problem>
    <doc>
    //题目描述subject
    </doc>
    <h-files>
        <h-file ID="allinclude.h" filename="allinclude.h" size="2.2">
        //h文件内容
        </h-file>
    </h-files>
    <cpp-files>
        <cpp-file ID="Stds.cpp" filename="Stds.cpp" size="0.7">
        ...
        </cpp-file>
    </cpp-files>
    <o-files>
        <o-file ID="Dx.o" filename="Dx.o" size="89.6">
        o文件的字节数组字符串
        </o-file>
    </o-files>
</problem>

 */
public class XmlUtil {
    private org.w3c.dom.Document doc;
    private DocumentBuilder builder = null;

    public XmlUtil() {
        // 初始化xml解析工厂
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // 创建DocumentBuilder
        try {
            builder = factory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            e.printStackTrace();
        }
        // 创建Document
        doc = builder.newDocument();
        // standalone用来表示该文件是否呼叫其它外部的文件。若值是 ”yes” 表示没有呼叫外部文件
        doc.setXmlStandalone(true);
    }
    public static String createEcontent(String code) {
        Document document = DocumentHelper.createDocument();
        Element root = document.addElement("econtent");
        root.setText(code);
        return document.asXML();
    }

    /**
     * 将code代码转为xml格式，再转为string类型存放。说明: doc.createElement("元素名")、
     * element.setAttribute("属性名","属性值")、element.setTextContent("标签间内容")；
     * @param code 代码
     * @return  xml字符串
     * @throws TransformerConfigurationException
     */
    public String codeToXml(String code) throws TransformerConfigurationException {
        org.w3c.dom.Element myOne = doc.createElement("econtent");
        myOne.setTextContent(code);
        doc.appendChild(myOne);
        // 把doc内容输出到具体的xml文件或者转化为string
        TransformerFactory formerFactory = TransformerFactory.newInstance();
        Transformer transformer = formerFactory.newTransformer();
        // 换行
        transformer.setOutputProperty(OutputKeys.INDENT, "YES");
        // 文档字符编码
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        /* 作用：StreamResult 是将源文件转换为字符流放到file或者其他Result类中*/
        StringWriter writer = new StringWriter();
        try {
            transformer.transform(new DOMSource(doc), new StreamResult(writer));
        } catch (TransformerException e) {
            e.printStackTrace();
        }
        return writer.toString();
    }

    /**
     * 解析作业题目
     * @param fullName 题目全程
     * @param xmlContent
     * @return
     * @throws DocumentException
     */
    public static QuestionRes parseProblemXMLToString(String fullName, String xmlContent) throws DocumentException {
        Document document;
        if (StringUtils.isEmpty(xmlContent)) {
            return null;
        } else {
            document = DocumentHelper.parseText(xmlContent);
        }

        QuestionRes questionRes = new QuestionRes();
        questionRes.setQuestionFullName(fullName);

        //<problem>标签
        Element problem = document.getRootElement();
        List<Element> problemElements = problem.elements();
        for (Element problemChild : problemElements) {
            String problemChildName = problemChild.getName();
            switch (problemChildName) {
                case "doc":
                    questionRes.setDoc(problemChild.getText());
                    break;
                case "cpp-files":
                    List<Element> cppFiles = problemChild.elements();
                    for (Element file : cppFiles) {
                        String fileName = file.attributeValue("filename");
                        if ("Stu.cpp".equals(fileName)) {
                            questionRes.setStuCode(file.getText().replace("Allinclude.h", "allinclude.h"));
                        }
                    }
                    break;

                default:
                    break;
            }

        }

        return questionRes;
    }

    public static Map<String, String> getFiles(String xmlContent) throws DocumentException {
        Document document;
        if (StringUtils.isEmpty(xmlContent)) {
            return null;
        } else {
            document = DocumentHelper.parseText(xmlContent);
        }

        Map<String, String> questionFiles = new HashMap<>();

        //<problem>
        Element problem = document.getRootElement();
        List<Element> problemElements = problem.elements();
        for (Element problemChild : problemElements) {
            String problemChildName = problemChild.getName();
            switch (problemChildName) {
                case "cpp-files":

                case "o-files":

                case "h-files":
                    List<Element> cppFiles = problemChild.elements();
                    for (Element file : cppFiles) {
                        String fileName = file.attributeValue("filename");
                        if ("Stu.cpp".equals(fileName)) {
                            continue;
                        }
                        String content = file.getText();
                        if(!fileName.endsWith(".o")) {
                            String bom = "锘�";
                            String bomt = "锘縯";
                            if (content.startsWith(bom)) {
                                content = content.replace(bom, "");
                            }else if(content.startsWith(bomt)){
                                content = content.replace(bomt, "t");
                            }
                        }
                        questionFiles.put(fileName, content);
                    }
                    break;

                default:
                    break;
            }
        }

        return questionFiles;
    }

    /**
     * 获取exercise表的内容 包含题目和学生答案，更多是获取学生作业的作用
     * @param xmlContent xml字符串
     * @return 获取根元素内容
     * @throws DocumentException
     */
    public static String exerciseContent(String xmlContent) throws DocumentException {
        Document document;
        if (StringUtils.isEmpty(xmlContent)) {
            return null;
        } else {
            document = DocumentHelper.parseText(xmlContent);
        }
        return document.getRootElement().getText();
    }

    public String parseDocument(String xml) {
        /**
         *  @Author: permission
         *  @Description: 解析xml文件
         *  @Date: 2019/9/7 19:53
         *  @Param [xml]
         *  @Return: void
         */
        org.w3c.dom.Element element = null;
        try {
            /* 作用： java.io.ByteArrayInputStream类的作用是将string转化为IS流,因为parse接口接收
            的是xml文件，文件输入的形式都是流，所以将字符串转换为流，一般是可以代替文件的效果的,但是，
            注意的是：xml解析一般是inputSource，而不是inputStream，前者会带着xml的格式化XSD，后者则
            没有，在解析xml格式的时候会报错，解析不了。但是，实际上。没有出现上述问题  */
            doc = builder.parse(new java.io.ByteArrayInputStream(xml.getBytes()));
            // 递归解析Element
            element = doc.getDocumentElement();
        } catch (SAXException | IOException e) {
            e.printStackTrace();
        }
        //这个类被重写了，原本的w3c库中就有一个这样的类了
        return parseElement(element);
    }

    public static String parseElement(org.w3c.dom.Element element) {
        /* 作用：解析根节点   */
        /* 作用：递归解析子节点   */
        NodeList nodeList = element.getChildNodes();/* 作用：根据XSD结构获取子节点列表   */
        Node childNode = null;
        for (int temp = 0; temp < nodeList.getLength(); temp++) {
            childNode = nodeList.item(temp);
            // 判断是否属于节点
            if (childNode.getNodeType() == Node.ELEMENT_NODE) {
                // 判断是否还有子节点
                if (childNode.hasChildNodes()) {
                    parseElement((org.w3c.dom.Element) childNode);
                } else if (childNode.getNodeType() != Node.COMMENT_NODE) {

                }
            }
        }
        return childNode.getTextContent();
    }
}
