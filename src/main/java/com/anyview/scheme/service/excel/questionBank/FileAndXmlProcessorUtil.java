package com.anyview.scheme.service.excel.questionBank;

import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.FileAndXmlProcessor;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.impl.CFileAndXmlProcessor;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.impl.PythonFileAndXmlProcessor;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;

/**
 * 这个工具是用来判断是否支持该语言的处理，用来根据语言的编号的不同来生成不同的FileAndXmlProcessor
 * @author nbzw
 * @date 2021-09-20 13:46
 */
@Slf4j
public class FileAndXmlProcessorUtil {

    @AllArgsConstructor
    @Getter
    enum XmlMaker{
        /** c语言 xml生成*/
        C_PROCESSOR(1,"C", CFileAndXmlProcessor.class),
        /** python xml生成*/
        PYTHON_PROCESSOR(3,"Python", PythonFileAndXmlProcessor.class);

        private final Integer language;
        private final String languageName;
        private final Class fileAndXmlProcessor;
    }


    /**
     * 根据语言获取对应策略类
     * @param language
     * @return
     */
    public static FileAndXmlProcessor checkLanguageAndGetXmlMaker(Integer language) {
        StringBuilder errorTip = new StringBuilder();
        XmlMaker[] xmlMakers = XmlMaker.values();

        errorTip.append("无法处理[");
        for (XmlMaker xmlMaker : xmlMakers) {
            errorTip.append(" ").append(xmlMaker.getLanguageName()).append(" ");
            if (xmlMaker.getLanguage().equals(language)) {
                try {
                    return (FileAndXmlProcessor) xmlMaker.getFileAndXmlProcessor().newInstance();
                } catch (InstantiationException | IllegalAccessException e) {
                    log.error("ERROR", e);
                    throw new RuntimeException("文件处理失败");
                }
            }
        }
        errorTip.append("]外的语言内容");

        throw new RuntimeException(errorTip.toString());
    }
}
