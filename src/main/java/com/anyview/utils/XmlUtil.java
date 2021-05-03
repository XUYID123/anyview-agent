package com.anyview.utils;


import com.anyview.entity.Question;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

public abstract class XmlUtil {
	/**
	 * 创建Exercise的econtent(注意使用{@link Question#getStuAnswer()})
	 * @param stuAnswer
	 * @return
	 */
	public static String createEcontent(String stuAnswer) {
		Document document = DocumentHelper.createDocument();
		document.addElement("econtent").setText(stuAnswer.replace("Allinclude.h", "allinclude.h"));
		return document.asXML();
	}

}
