package com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.impl.CFileAndXmlProcessor;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.impl.PythonFileAndXmlProcessor;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dom4j.*;

import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * @author dada
 * @date 2020/11/20-21:49
 */
public interface FileAndXmlProcessor {

    /**
     * 主要函数 生成xml字符串
     * @param question 用于获取或设置题目信息所需传入的题目对象
     * @param fileDtos 文件名称 对应 所解析生成的内容
     */
    void makeXml(Question question, List<FileDto> fileDtos);

    /**
     * 检查文件并获取
     * @param zipEntries 一个题目文件夹下的所有文件对应的zipEntry
     * @param zipFile 用于获取zipEntry对应的inputStream
     * @param questionName 题库名称
     */
    List<FileDto> checkAndGetValidFileDtos(List<ZipEntry> zipEntries, ZipFile zipFile, String questionName);

    /**
     * 在添加题目或修改题目时检查文件
     * @param fileDtos 添加或修改题目时检查文件
     * @param questionName 题库名称
     */
    List<FileDto> checkAndGetValidFileDtos(List<FileDto> fileDtos, String questionName);

    /**
     * 获取流对应生成的字符串
     * @param fileName 文件名称
     * @param last_update_date 文件大小
     * @param inputStream 文件流
     * @return 文件的原内容 或 文件的字节数组字符串
     * @throws IOException
     */
     FileDto getFileValue(String fileName, Date last_update_date, InputStream inputStream) throws IOException;

    @AllArgsConstructor
    @Getter
    enum XmlMaker{
        /** c语言 xml生成*/
        C_PROCESSOR(1,"C",new CFileAndXmlProcessor()),
        /** python xml生成*/
        PYTHON_PROCESSOR(3,"Python",new PythonFileAndXmlProcessor());

        private final Integer language;
        private final String languageName;
        private final FileAndXmlProcessor fileAndXmlProcessor;
    }

    /**
     * 根据语言获取对应策略类
     * @param language
     * @return
     */
    static FileAndXmlProcessor checkLanguageAndGetXmlMaker(Integer language) {
        StringBuilder errorTip = new StringBuilder();
        XmlMaker[] xmlMakers = XmlMaker.values();

        errorTip.append("无法处理[");
        for (XmlMaker xmlMaker : xmlMakers) {
            errorTip.append(" ").append(xmlMaker.getLanguageName()).append(" ");
            if (xmlMaker.getLanguage().equals(language)) {
                return xmlMaker.getFileAndXmlProcessor();
            }
        }
        errorTip.append("]外的语言内容");

        throw new RuntimeException(errorTip.toString());
    }

    /**
     * 根据xml字符串获取filedto列表
     * @param xml xml字符串
     * @return filedto
     * @throws DocumentException xml字符串转换document对象异常
     */
    List<FileDto> getFiles(String xml) throws DocumentException;


    /**
     * 获取该语言的zip过滤机制
     * @return
     */
    List<ZipEntry> firstFilterForZip(List<ZipEntry> zipEntries);
}
