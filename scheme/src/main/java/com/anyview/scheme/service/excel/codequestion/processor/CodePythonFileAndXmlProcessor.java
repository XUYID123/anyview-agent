package com.anyview.scheme.service.excel.codequestion.processor;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.scheme.service.excel.processorAbstract.AbstractFileAndXmlProcessor;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessingUtil;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;

import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;

/**
 * 用于过滤编程题的python语言类型文件文件，解析文件到xml，并装配到Question中
 * @author dada fzw
 * @date 2020/11/20-21:56
 */
@Slf4j
public class CodePythonFileAndXmlProcessor extends AbstractFileAndXmlProcessor<Question> {


    {
        Map<String,Boolean> fileTypeToContentType = new HashMap<>(2);

        //py获取文件内容
        //pyc获取文件字节码数组字符串
        fileTypeToContentType.put("py", FileAndXmlProcessingUtil.FILE_STRING);
        fileTypeToContentType.put("pyc", FileAndXmlProcessingUtil.FILE_BYTE_ARRAY_STRING);
        //必须文件"Stds.py","Dx.py","Tools.py"
        //排除文件正则婆婆匹配
        // "^Stds\\..+|Stds$.pyc","^Stu\\..+|Stu$.pyc","^Dx\\..+|Dx$.pyc","^Tools\\..+|Stu$.pyc"
        //py文件只要"Stds.py","Tools.py","Dx.py"其他过滤
        super.fileAndXmlProcessingUtil = FileAndXmlProcessingUtil.getFileAndXmlProcessingUtilBuilder()
                .includeFile("Stds.py","Dx.py")
                .includeFileType(fileTypeToContentType)
                .excludeFile("^Stds\\..+|Stds$.pyc","^Stu\\..+|Stu$.pyc","^Dx\\..+|Dx$.pyc"
                        ,"^Tools\\..+|Tools$.pyc")
                .typeToRequiredFile("py","Stds.py","Dx.py", "Tools.py", "Stu.py")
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
     *      |---第一层的文件都保留
     *      |---__pycache__
     *          |--该文件夹的文件都保留
     */
    @Override
    public List<ZipEntry> firstFilterForZip(List<ZipEntry> zipEntries,String questionFolderName) {
        String allowFolderName = "__pycache__";
        return zipEntries.stream().
                filter(zipEntry ->
                        ZipFileUtil.isFile(zipEntry)
                                && (ZipFileUtil.isTargetDepth(zipEntry,1)
                                || (ZipFileUtil.isTargetFatherDirectoryName(zipEntry,allowFolderName)
                                && ZipFileUtil.isTargetDepth(zipEntry,2)))).
                collect(Collectors.toList());
    }


    private void setAndGetSpecificXmlContent(Question question, String xml) {
        try {
            //设置doc中的内容
            xml = fileAndXmlProcessingUtil.setSpecificContentToTarget("doc",question.getSubject(),xml);
            //获取stds.py中的内容
            String stdAns = fileAndXmlProcessingUtil.getSpecificContentById("py-file","Stds.py", xml);
            question.setStdAnswer(stdAns);
        } catch (DocumentException e) {
            log.warn("WARN", e);
            throw new RuntimeException("文件名为[" + question.getName()+ "]解析中出现异常");
        }
        question.setContent(xml);
    }
}
