package com.anyview.scheme.utils.questionBank.fileandxmlprocessor.impl;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import com.anyview.scheme.utils.questionBank.fileandxmlprocessor.FileAndXmlProcessor;
import com.anyview.scheme.utils.questionBank.FileAndXmlProcessingUtil;
import org.dom4j.DocumentException;

import java.io.IOException;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * @author dada
 * @date 2020/11/20-21:56
 */
public class PythonFileAndXmlProcessor extends FileAndXmlProcessorImpl implements FileAndXmlProcessor {


    {
        Map<String,Boolean> fileTypeToContentType = new HashMap<>(2);

        //py获取文件内容
        //pyc获取文件字节码数组字符串
        fileTypeToContentType.put("py", FileAndXmlProcessingUtil.FILE_STRING);
        fileTypeToContentType.put("pyc", FileAndXmlProcessingUtil.FILE_BYTE_ARRAY_STRING);
        //必须文件"Dx.pyc","Tools.pyc","Stds.py"
        //排除文件"Stds.pyc","Stu.pyc"
        //单个添加时的py类型文件所需文件名Stds.py"
        super.fileAndXmlProcessingUtil = FileAndXmlProcessingUtil.getFileAndXmlProcessingUtilBuilder()
                .includeFile("Dx.pyc","Tools.pyc","Stds.py")
                .includeFileType(fileTypeToContentType)
                .excludeFile("Stds.pyc","Stu.pyc")
                .typeToRequiredFile("py","Stds.py")
                .build();
    }

    @Override
    public void makeXml(Question question, List<FileDto> fileDtos){
        String xml = fileAndXmlProcessingUtil.makeXml(fileDtos);
        setAndGetSpecificXmlContent(question, xml);
    }

    private void setAndGetSpecificXmlContent(Question question, String xml) {
        try {
            //设置doc中的内容
            xml = fileAndXmlProcessingUtil.setSpecificContentToTarget("doc",question.getSubject(),xml);
            //获取stds.py中的内容
            String stdAns = fileAndXmlProcessingUtil.getSpecificContentById("py-file","Stds.py", xml);
            question.setStdAnswer(stdAns);
        } catch (DocumentException e) {
            e.printStackTrace();
            throw new RuntimeException("文件名为[" + question.getName()+ "]解析中出现异常");
        }
        question.setContent(xml);
    }
}
