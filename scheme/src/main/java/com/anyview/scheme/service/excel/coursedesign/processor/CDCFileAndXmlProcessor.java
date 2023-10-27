package com.anyview.scheme.service.excel.coursedesign.processor;

import com.anyview.dto.FileDto;
import com.anyview.scheme.model.dto.CourseDesignDto;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.excel.processorAbstract.AbstractFileAndXmlProcessor;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessingUtil;
import com.anyview.scheme.util.ZipFileUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;

/**
 * @author cjm
 * @date 2023-10-25 10:50
 */
public class CDCFileAndXmlProcessor extends AbstractFileAndXmlProcessor<CourseDesignDto> {
    {
        Map<String,Boolean> fileTypeToContentType = new HashMap<>(3);

        //所需文件类o文件 获取字节数组字符串
        // h文件 获取原内容
        // cpp文件 获取原内容
        fileTypeToContentType.put("h", FileAndXmlProcessingUtil.FILE_STRING);
        fileTypeToContentType.put("o", FileAndXmlProcessingUtil.FILE_BYTE_ARRAY_STRING);
        fileTypeToContentType.put("cpp", FileAndXmlProcessingUtil.FILE_STRING);

        //必须文件Main.cpp
        // 生成xml处理器，并指定一些属性
        super.fileAndXmlProcessingUtil = FileAndXmlProcessingUtil.getFileAndXmlProcessingUtilBuilder()
                .includeFileType(fileTypeToContentType)
                .includeFile("Main.cpp")
                .build();
    }


    @Override
    public void makeXml(CourseDesignDto question, List<FileDto> fileDtos) {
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
