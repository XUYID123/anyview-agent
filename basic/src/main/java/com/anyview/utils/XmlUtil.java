package com.anyview.utils;

import com.anyview.entity.Question;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;

@Slf4j
public abstract class XmlUtil {
	/**
	 * 创建Exercise的econtent(注意使用{@link Question#getStuAnswer()})
	 * 
	 * @param stuAnswer
	 * @return
	 */
	public static String createEcontent(String stuAnswer) {
		Document document = DocumentHelper.createDocument();
		document.addElement("econtent").setText(stuAnswer.replace("Allinclude.h", "allinclude.h"));
		return document.asXML();
	}

	/**
	 * 创建只有根节点的xml，返回字符串
	 * 
	 * @param text 文本
	 * @param tag  标签
	 * @return xml字符串
	 */
	public static String asXml(String text, String tag) {
		Document document = DocumentHelper.createDocument();
		document.addElement(tag).setText(text);
		return document.asXML();
	}

	/**
	 * 解析只有根节点xml字符串，返回内容
	 * 
	 * @param xml xml字符串
	 * @return 内容
	 */
	public static String getText(String xml) {
		Document document = null;
		try {
			document = DocumentHelper.parseText(xml);
			Element rootElement = document.getRootElement();
			return rootElement.getText();
		} catch (DocumentException e) {
			log.error("xml解析异常：{}, {}", xml, e.getMessage());
		}
		return null;
	}

	/**
	 * 创建Xml字符串
	 * 
	 * @param xmlTag  标签名
	 * @param content 内容
	 * @return xml字符串
	 */
	public static String createXmlString(String xmlTag, String content) {
		Document document = DocumentHelper.createDocument();
		document.addElement(xmlTag).setText(content);
		return document.asXML();
	}

	/**
	 * 只解析一层xml
	 * 
	 * @param xmlString xml字符串
	 * @param xmlTag    标签
	 * @return xml内容
	 */
	public static String getContent(String xmlString, String xmlTag) {
		if (xmlString == null || xmlTag == null) {
			return xmlString;
		}
		try {
			return DocumentHelper.parseText(xmlString).selectSingleNode(xmlTag).getText();
		} catch (DocumentException e) {
			log.error("Xml转化错误: {}, {}", e.getClass().getName(), e.getMessage());
		}
		return null;
	}
}
