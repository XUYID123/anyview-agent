package com.anyview.scheme.service.excel.codequestion.processor;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.scheme.service.excel.processorAbstract.AbstractFileAndXmlProcessor;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessingUtil;
import org.dom4j.DocumentException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;


/**
 * 用于过滤编程题的c语言类型文件文件，解析文件到xml，并装配到Question中
 * @author dada fzw
 * @date 2020/11/20-21:55
 */
public class CodeCFileAndXmlProcessor extends AbstractFileAndXmlProcessor<Question> {

    {
        Map<String,Boolean> fileTypeToContentType = new HashMap<>(3);

        //所需文件类o文件 获取字节数组字符串
        // h文件 获取原内容
        // cpp文件 获取原内容
        fileTypeToContentType.put("h", FileAndXmlProcessingUtil.FILE_STRING);
        fileTypeToContentType.put("o", FileAndXmlProcessingUtil.FILE_BYTE_ARRAY_STRING);
        fileTypeToContentType.put("cpp", FileAndXmlProcessingUtil.FILE_STRING);

        //必须文件Dx.o、Tools.o、Stds.cpp、allinclude.h
        //排除文件Stds.o Stu.o
        //单个文件加入的时候 cpp对应仅需的文件Stds.cpp
        super.fileAndXmlProcessingUtil = FileAndXmlProcessingUtil.getFileAndXmlProcessingUtilBuilder()
                .includeFileType(fileTypeToContentType)
                .includeFile("Dx.o","Stds.cpp")
                .excludeFile("Stds.o","Stu.o")
                .typeToRequiredFile("cpp","Stds.cpp")
                .build();
    }

    @Override
    public void makeXml(Question question, List<FileDto> fileDtos){
        String xml = fileAndXmlProcessingUtil.makeXml(fileDtos);
        setAndGetSpecificXmlContent(question, xml);
    }

    /**
     * 初次zip文件过滤
     * 其余位置的文件全部过滤
     *  -------最外层 第0层
     *      |---第1层的文件都保留
     */
    @Override
    public List<ZipEntry> firstFilterForZip(List<ZipEntry> zipEntries,String questionFolderName) {
        int targetDepth = 1;

        return zipEntries.stream().
                filter(zipEntry ->
                        ZipFileUtil.isFile(zipEntry)
                                && ZipFileUtil.isTargetDepth(zipEntry,targetDepth)).
                collect(Collectors.toList());
    }



    /**
     * 设置和获取xml中的特殊内容
     * @param question 题目对象
     * @param xml xml字符串
     */
    private void setAndGetSpecificXmlContent(Question question, String xml) {
        try {
            //设置doc中的内容
            xml = fileAndXmlProcessingUtil.setSpecificContentToTarget("doc",question.getSubject(),xml);
            //获取Stds.cpp的内容
            String stdAns = fileAndXmlProcessingUtil.getSpecificContentById("cpp-file","Stds.cpp", xml);
            question.setStdAnswer(stdAns);
        } catch (DocumentException e) {
            e.printStackTrace();
            throw new RuntimeException("文件名为[" + question.getName()+ "]解析中出现异常");
        }
        question.setContent(xml);
    }

}
