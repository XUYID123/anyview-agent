package com.anyview.scheme.service.excel.processorAbstract;

import com.anyview.dto.FileDto;
import org.dom4j.DocumentException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Date;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 文件相关的抽象类
 *  实现抽象AbstractFileAndXmlProcessor<T> 用于过滤文件，解析文件到xml，并装配到T中
 *
 * @author dada fzw
 * @date 2021/3/4-1:03
 */
public abstract class AbstractFileAndXmlProcessor<T> implements FileAndXmlProcessor<T> {

    protected FileAndXmlProcessingUtil fileAndXmlProcessingUtil;

    @Override
    public List<FileDto> checkAndGetValidFileDtos(List<ZipEntry> zipEntries, ZipFile zipFile, String questionName){
        return fileAndXmlProcessingUtil.checkAndGetValidFileDtosWhenQuestionBankModify(zipEntries, zipFile,questionName);
    }

    @Override
    public List<FileDto> checkAndGetValidFileDtos(List<FileDto> fileDtos, String questionName) {
        return fileAndXmlProcessingUtil.checkAndFilterFilesForFileDtosWhenQuestionModify(fileDtos,questionName);
    }

    @Override
    public FileDto getFileValue(String fileName, Date date, InputStream inputStream) throws IOException {
        return fileAndXmlProcessingUtil.getFileDtoFromInputStream(fileName,date,inputStream);
    }

    @Override
    public List<FileDto> getFiles(String xml) throws DocumentException {
        return fileAndXmlProcessingUtil.getFiles(xml);
    }

    @Override
    public abstract void makeXml(T question, List<FileDto> fileDtos);

    @Override
    public abstract List<ZipEntry> firstFilterForZip(List<ZipEntry> zipEntries,String questionFolderName);
}
