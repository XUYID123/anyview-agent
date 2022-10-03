package com.anyview.scheme.util;

import com.anyview.dto.FileDto;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;

import java.util.*;


/**
 * @author fzw
 * 一个fileDto和xml转换工具
 * 题目xml存储结构为
 * <?xml version="1.0" encoding="UTF-8"?>
 * <problem>
 *     <h-files>
 *          <h-file ID="SqStack.h" filename="SqStack.h" last_update_date="2022-09-15 14:13:19">
 *              文件内容
 *          </h-file>
 *     </h-files>
 *     <cpp-files>
 *          <cpp-file ID="Main.cpp" filename="Main.cpp" last_update_date="2022-09-16 16:09:38">
 *              文件内容
 *          </cpp-file>
 *          <cpp-file ID="SqStack.cpp" filename="SqStack.cpp" last_update_date="2022-08-22 11:04:40">
 *              文件内容
 *          </cpp-file>
 *      </cpp-files>
 * <o-files/>
 * </problem>
 * @date 2022-09-30 9:32
 */
public class FileXmlUtil {


    /**
     * 单个题目生成xml字符串
     * @param fileDtos 文件列表
     * @return xml字符串
     */
    public static String makeXml(List<FileDto> fileDtos) {
        Document document = DocumentHelper.createDocument();

        //构建xml文件结构
        Element problemElem = document.addElement("problem");
        //获取文件所有后缀
        Set<String> fileTypeSet = new HashSet<>();
        for (FileDto fileDto : fileDtos) {
            //检验文件类型获取文件后缀
            if (Objects.isNull(fileDto) || Objects.isNull(fileDto.getFilename()) || "".equals(fileDto.getFilename())) {
                continue;
            }
            String fileName = fileDto.getFilename();
            int suffixIndex = fileName.lastIndexOf(".") + 1;
            if (suffixIndex == 0) {
                continue;
            }
            String suffix = fileName.substring(suffixIndex);
            if ("".equals(suffix)) {
                continue;
            }
            //添加进xml
            if (!fileTypeSet.contains(suffix)) {
                fileTypeSet.add(suffix);
                problemElem.addElement(suffix + "-files");
            }
            Element element = problemElem.element(suffix + "-files").addElement(suffix + "-file");
            setIdAndFileNameAndDate(fileName, fileDto.getLastUpdateDate(), element);
            element.setText(fileDto.getFileValue());
        }
        return document.asXML();
    }

    /**
     * 根据xml字符串获取filedto列表
     *
     * @param xml xml字符串
     * @return filedto
     * @throws DocumentException xml字符串转换document对象异常
     */
    public static List<FileDto> getFiles(String xml) throws DocumentException {
        List<FileDto> fileDtos = new LinkedList<>();

        //根据xml字符串获取文件内容
        Document document = DocumentHelper.parseText(xml);
        Element rootElement = document.getRootElement();

        //获取xml字符串中的根节点
        Iterator rootIterator = rootElement.elementIterator();
        while (rootIterator.hasNext()) {
            //获取文件父节点
            Element filesElem = (Element) rootIterator.next();
            Iterator filesElemIterator = filesElem.elementIterator();
            while (filesElemIterator.hasNext()) {
                FileDto fileDto = new FileDto();
                //获取文件节点
                Element file = (Element) filesElemIterator.next();
                //获取文件名属性
                String filename = file.attributeValue("filename");
                String lastUpdateDate = file.attributeValue("last_update_date");
                //获取到则进行操作
                if (filename != null) {
                    fileDto.setFilename(filename);
                    fileDto.setFileValue(file.getText());
                    if (lastUpdateDate != null) {
                        fileDto.setLastUpdateDate(DateFormatTransformUtil.getDateFromString(lastUpdateDate));
                    }
                    fileDtos.add(fileDto);
                }

            }
        }
        return fileDtos;

    }

    /**
     * 设置ID和fileName属性
     *
     * @param value   ID和fileName属性值
     * @param element 所需设置属性的结点
     */
    public static void setIdAndFileNameAndDate(String value, Date date, Element element) {
        element.addAttribute("ID", value);
        element.addAttribute("filename", value);
        if (date != null) {
            element.addAttribute("last_update_date", DateFormatTransformUtil.getDateFormatStringFromDate(date));
        }

    }
}