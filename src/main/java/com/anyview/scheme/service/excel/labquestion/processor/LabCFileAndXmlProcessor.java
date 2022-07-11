package com.anyview.scheme.service.excel.labquestion.processor;

import com.anyview.dto.FileDto;
import com.anyview.entity.LabQuestion;
import com.anyview.entity.Question;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.scheme.util.filter.AbstractFileAndXmlProcessor;
import com.anyview.scheme.util.filter.FileAndXmlProcessingUtil;
import org.dom4j.DocumentException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;


/**
 * @author dada fzw
 * @date 2020/11/20-21:55
 */
public class LabCFileAndXmlProcessor extends AbstractFileAndXmlProcessor<LabQuestionDto> {
    private String questionFolderName;

    {
        Map<String,Boolean> fileTypeToContentType = new HashMap<>(3);

        //所需文件类o文件 获取字节数组字符串
        // h文件 获取原内容
        // cpp文件 获取原内容
        fileTypeToContentType.put("h", FileAndXmlProcessingUtil.FILE_STRING);
        fileTypeToContentType.put("o", FileAndXmlProcessingUtil.FILE_BYTE_ARRAY_STRING);
        fileTypeToContentType.put("cpp", FileAndXmlProcessingUtil.FILE_STRING);

        //必须文件Main.cpp
        super.fileAndXmlProcessingUtil = FileAndXmlProcessingUtil.getFileAndXmlProcessingUtilBuilder()
                .includeFileType(fileTypeToContentType)
                .includeFile("Main.cpp")
                .build();
    }

    @Override
    public void makeXml(LabQuestionDto question, List<FileDto> fileDtos){
        String xml = fileAndXmlProcessingUtil.makeXml(fileDtos);
        question.setQuestionContent(xml);
    }

    /**
     * 初次zip文件过滤
     * 其余位置的文件全部过滤
     *  -------最外层 第0层
     *      |---Src_{题目名称}
     *          |--第2层文件
     */
    @Override
    public List<ZipEntry> firstFilterForZip(List<ZipEntry> zipEntries,String questionFolderName) {
        return zipEntries.stream().
                filter(zipEntry ->
                        ZipFileUtil.isFile(zipEntry)
                                && zipEntry.getName().matches(questionFolderName + "/Src_" + questionFolderName+"/.*")).
                collect(Collectors.toList());
    }



}
