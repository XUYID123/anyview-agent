package com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.impl;


import com.anyview.dto.FileDto;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.command.CommandForAFile;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.command.CommandForFiles;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.command.EmptyCommand;
import com.anyview.scheme.util.DateFormatTransformUtil;
import com.anyview.scheme.util.ZipFileUtils;
import lombok.SneakyThrows;
import org.dom4j.*;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static com.anyview.scheme.util.ZipFileUtils.*;

/**
 * @author dada
 * @date 2020/11/25-9:45
 */
public class FileAndXmlProcessingUtil {

    /**
     * 获取文件内容
     */
    public static final Boolean FILE_STRING = Boolean.TRUE;
    /**
     * 获取文件的字节数组内容
     */
    public static final Boolean FILE_BYTE_ARRAY_STRING = Boolean.FALSE;
    /**
     * 不包含此文件
     */
    private final Boolean NOT_CONTAIN_THIS_FILE = Boolean.FALSE;
    /**
     * 包含此文件
     */
    private final Boolean CONTAIN_THIS_FILE = Boolean.TRUE;

    /**
     * 必须文件类及对应需要获取到的内容
     */
    private final Map<String, Boolean> includeFileTypeToGetFileContentType;
    /**
     * 必须文件
     */
    private final List<String> includeFileNames;
    /**
     * 不必要文件
     */
    private final List<String> excludeFileNames;
    /**
     * 单独添加的时候对应类所只需要的文件
     * 比如说：py stu.py stus.py 说明py文件只能有这两个
     */
    private final Map<String, List<String>> typeToRequiredFileNames;

    /**
     * 对题目更新添加的时候的特殊过滤或检查操作
     */
    private final CommandForFiles specialCommandForQuestionModify;

    /**
     * 对题目题库添加的时候的特殊过滤或检查操作
     */
    private final CommandForFiles specialCommandForQuestionBankModify;


    /**
     * 对传入的单个文件检测时候的特殊操作（在更新或添加题目界面中的导入题目）
     */
    private final CommandForAFile specialCommandForQuestionCheck;

    /**
     * 构造者模式
     * @param builder
     */
    private FileAndXmlProcessingUtil(Builder builder) {
        this.includeFileTypeToGetFileContentType = builder.includeFileTypeToGetFileContentType;
        this.includeFileNames = builder.includeFileNames;
        this.excludeFileNames = builder.excludeFileNames;
        this.typeToRequiredFileNames = builder.typeToRequiredFileNames;
        this.specialCommandForQuestionCheck = builder.specialCommandForQuestionCheck;
        this.specialCommandForQuestionBankModify = builder.specialCommandForQuestionBankModify;
        this.specialCommandForQuestionModify = builder.specialCommandForQuestionModify;
    }

    /***
     * 构建类
     */
    public static class Builder {

        private final Map<String, Boolean> includeFileTypeToGetFileContentType = new HashMap<>();

        private final List<String> includeFileNames = new LinkedList<>();

        private final List<String> excludeFileNames = new LinkedList<>();

        private final Map<String, List<String>> typeToRequiredFileNames = new HashMap<>();

        private CommandForFiles specialCommandForQuestionModify = new EmptyCommand();
        private CommandForFiles specialCommandForQuestionBankModify = new EmptyCommand();
        private CommandForAFile specialCommandForQuestionCheck = new EmptyCommand();


        public Builder includeFileType(Map<String, Boolean> typeToContentType) {
            includeFileTypeToGetFileContentType.putAll(typeToContentType);
            return this;
        }

        public Builder includeFile(String... fileNames) {
            includeFileNames.addAll(Arrays.asList(fileNames));
            return this;
        }

        public Builder excludeFile(String... fileNames) {
            excludeFileNames.addAll(Arrays.asList(fileNames));
            return this;
        }

        public Builder typeToRequiredFile(String type, String... requiredFileName) {
            typeToRequiredFileNames.put(type, Arrays.asList(requiredFileName));
            return this;
        }

        public Builder typeToRequiredFile(Map<String, List<String>> typeToRequiredFiles) {
            typeToRequiredFileNames.putAll(typeToRequiredFiles);
            return this;
        }

        public Builder specialCommandForQuestionModify(CommandForFiles command) {
            specialCommandForQuestionModify = command;
            return this;
        }

        public Builder specialCommandForQuestionBankModify(CommandForFiles command) {
            specialCommandForQuestionBankModify = command;
            return this;
        }

        public Builder specialCommandForQuestionCheck(CommandForAFile command) {
            specialCommandForQuestionCheck = command;
            return this;
        }

        public FileAndXmlProcessingUtil build() {
            return new FileAndXmlProcessingUtil(this);
        }
    }

    /**
     * 外部直接获取构造类
     *
     * @return
     */
    public static Builder getFileAndXmlProcessingUtilBuilder() {
        return new Builder();
    }

    /**
     * 获取流对应生成的字符串（用于题目添加修改）
     *
     * @param filename
     * @param lastUpdateDate
     * @param inputStream 文件流
     * @return 文件的原内容 或 文件的字节数组字符串
     * @throws IOException
     */
    public FileDto getFileDtoFromInputStream(String filename, Date lastUpdateDate, InputStream inputStream) throws IOException {
        String fileType = getFileType(filename);

        judgeIfIsNotIncludeFileTypeAndThrowException(filename, fileType);
        judgeIfIsExcludeFileAndThrowException(filename);
        judgeIfIsExcludeFileForOneTypeAndThrowException(filename, fileType);

        FileDto fileDto = new FileDto(filename, lastUpdateDate, getFileValueFromInputStreamAccordingToType(inputStream, fileType), judgeIfIsRequiredFile(filename));

        specialCommandForQuestionCheck.invoke(fileDto);
        return fileDto;
    }


    /**
     * 检测和过滤文件，并返回文件对象（用于题目添加修改）
     * @param fileDtos     文件对象列表
     * @param questionName 题目名称 用于报错
     * @return 过滤过后的zipEntry集合
     */
    public List<FileDto> checkAndFilterFilesForFileDtosWhenQuestionModify(List<FileDto> fileDtos, String questionName) {
        //创建一个map来装文件名，并设置其为不存在
        Map<String, Boolean> ifHasFiles = new HashMap<>(includeFileNames.size());
        includeFileNames.forEach(name -> ifHasFiles.put(name, NOT_CONTAIN_THIS_FILE));

        List<FileDto> files = fileDtos.stream().filter(new Predicate<FileDto>() {
            @Override
            public boolean test(FileDto fileDto) {
                String filename = fileDto.getFilename();
                String fileType = getFileType(filename);

                boolean check = judgeIfIsIncludeFileType(fileType) && judgeIfIsExcludeFile(filename)
                        && judgeIfIsExcludeFileForOneType(filename, fileType);

                //设置该已经找到该必须文件
                for (String includeFileName : includeFileNames) {
                    if (isTargetFile(filename, includeFileName)) {
                        ifHasFiles.put(includeFileName, CONTAIN_THIS_FILE);
                    }
                }

                return check;
            }
        }).collect(Collectors.toList());


        checkIfIncludeFileComplete(questionName, ifHasFiles);

        files = specialCommandForQuestionModify.invoke(files);
        return files;
    }

    /**
     * 检测和过滤文件，并返回文件对象（用于题库添加修改）
     *
     * @param zipEntries   一个题目文件夹下的所有的有效文件对应的zipEntry
     * @param zipFile      用于获取entries对应的inputStream
     * @param questionName 题目名称 用于报错
     * @return 过滤过后的zipEntry集合
     */
    public List<FileDto> checkAndGetValidFileDtosWhenQuestionBankModify(List<ZipEntry> zipEntries, ZipFile zipFile, String questionName) {
        //创建一个map来装文件名，并设置该文件暂且为不存在
        Map<String, Boolean> ifHasFiles = new HashMap<>(includeFileNames.size());
        includeFileNames.forEach(name -> ifHasFiles.put(name, NOT_CONTAIN_THIS_FILE));

        //过滤文件后映射成FileDto类
        List<FileDto> fileDtos = zipEntries.stream().filter(new Predicate<ZipEntry>() {
            @Override
            public boolean test(ZipEntry zipEntry) {
                String filename = getFileName(zipEntry);
                String fileType = getFileType(filename);

                boolean check = judgeIfIsIncludeFileType(fileType) && !judgeIfIsExcludeFile(filename)
                        && judgeIfIsExcludeFileForOneType(filename, fileType);

                for (String includeFileName : includeFileNames) {
                    if (isTargetFile(filename, includeFileName)) {
                        ifHasFiles.put(includeFileName, CONTAIN_THIS_FILE);
                    }
                }

                return check;
            }
        }).map(new Function<ZipEntry, FileDto>() {
            @SneakyThrows
            @Override
            public FileDto apply(ZipEntry zipEntry) {
                String filename = getFileName(zipEntry);
                String fileValue = getFileValueFromZipEntryAccordingToType(zipFile, zipEntry, getFileType(filename));
                return new FileDto(filename,
                        DateFormatTransformUtil.
                            getDateFromFileDateAndAddEightHours(zipEntry.getLastModifiedTime().toString()),
                                fileValue);
            }
        }).collect(Collectors.toList());
        
        checkIfIncludeFileComplete(questionName, ifHasFiles);

        fileDtos = specialCommandForQuestionBankModify.invoke(fileDtos);
        return fileDtos;

    }

    private boolean judgeIfIsIncludeFileType(String fileType) {
        Set<String> types = includeFileTypeToGetFileContentType.keySet();
        for (String type : types) {
            if (type.equals(fileType)) {
                return true;
            }
        }
        return false;
    }

    private void judgeIfIsNotIncludeFileTypeAndThrowException(String filename, String fileType) {
        if (!judgeIfIsIncludeFileType(fileType)) {
            throw new RuntimeException(filename + "文件为无效文件");
        }
    }

    private boolean judgeIfIsExcludeFile(String filename) {
        for (String excludeFileName : excludeFileNames) {
            if (ZipFileUtils.isTargetFile(filename,excludeFileName)) {
                return true;
            }
        }
        return false;
    }

    private void judgeIfIsExcludeFileAndThrowException(String filename) {
        if (judgeIfIsExcludeFile(filename)) {
            throw new RuntimeException(filename + "将在编译时由后端生成，无需上传");
        }
    }

    private void judgeIfIsExcludeFileForOneTypeAndThrowException(String filename, String fileType) {
        List<String> excludeFilesForOneType = typeToRequiredFileNames.get(fileType);

        if (!judgeIfIsExcludeFileForOneType(filename, fileType)) {
            throw new RuntimeException("无需上传" + excludeFilesForOneType + "之外的" + fileType + "文件");
        }
    }

    private boolean judgeIfIsExcludeFileForOneType(String filename, String fileType) {
        for (Map.Entry<String, List<String>> typeToRequiredFileName : typeToRequiredFileNames.entrySet()) {
            String type = typeToRequiredFileName.getKey();
            //找到对应文件类型 找到后操作完退出外循环
            if (type.equals(fileType)) {
                //获取必须文件列表
                return judgeIfFileNameContainsInFileNames(filename, typeToRequiredFileName.getValue());
            }
        }
        //找不到文件对应类说明该类没有做特别限制，返回true作为有效文件
        return true;
    }

    private boolean judgeIfFileNameContainsInFileNames(String filename, List<String> fileNames) {
        for (String requiredFileName : fileNames) {
            if (requiredFileName.equals(filename)) {
                return true;
            }
        }
        return false;
    }

    private String getFileValueFromInputStreamAccordingToType(InputStream inputStreamOfFile, String fileType) throws IOException {
        for (Map.Entry<String, Boolean> entry : includeFileTypeToGetFileContentType.entrySet()) {
            if (entry.getKey().equals(fileType)) {
                boolean valueOfValueType = entry.getValue();
                if (isGetFileString(valueOfValueType)) {
                    return getFileString(inputStreamOfFile);
                }

                if (isGetFileByteArrayString(valueOfValueType)) {
                    return getFileByteArrayString(inputStreamOfFile);
                }
                return "";
            }
        }
        return "";
    }

    private String getFileValueFromZipEntryAccordingToType(ZipFile zipFile, ZipEntry zipEntry, String fileType) throws IOException {
        return getFileValueFromInputStreamAccordingToType(zipFile.getInputStream(zipEntry), fileType);
    }

    private boolean isGetFileString(Boolean value) {
        return FILE_STRING.equals(value);
    }

    private boolean isGetFileByteArrayString(Boolean value) {
        return FILE_BYTE_ARRAY_STRING.equals(value);
    }

    /**
     * 检测是否包含必要文件
     */
    private void checkIfIncludeFileComplete(String questionName, Map<String, Boolean> ifHasFiles) {
        //遍历检测是否缺失文件 若有缺失则报异常
        StringBuilder errorMessage = new StringBuilder();
        for (Map.Entry<String, Boolean> ifHasFile : ifHasFiles.entrySet()) {

            if (ifHasFile.getValue().equals(NOT_CONTAIN_THIS_FILE)) {
                errorMessage.append("\t").append(ifHasFile.getKey()).append("\n");
            }
        }
        if (errorMessage.length() != 0) {
            throw new RuntimeException("[" + questionName + "]中缺乏以下文件:\n" + errorMessage.toString());
        }
    }


    /**
     * 单个题目生成xml字符串
     * @param fileDtos 文件列表
     * @return xml字符串
     */
    public String makeXml(List<FileDto> fileDtos) {
        Document document = DocumentHelper.createDocument();

        //构建xml文件结构
        Element problemElem = document.addElement("problem");
        Element doc = problemElem.addElement("doc");
        Set<Map.Entry<String, Boolean>> fileTypeToContentTypes = includeFileTypeToGetFileContentType.entrySet();
        //根据传入的需要的文件类型创建xml结构
        Set<String> includeTypes = includeFileTypeToGetFileContentType.keySet();
        for (String type : includeTypes) {
            problemElem.addElement(type + "-files");
        }

        //添加内容
        for (FileDto fileDto : fileDtos) {
            for (Map.Entry<String, Boolean> fileTypeToContentType : fileTypeToContentTypes) {
                String type = fileTypeToContentType.getKey();
                String fileName = fileDto.getFilename();
                //匹配到对应类型时添加元素
                if (isType(fileName, type)) {
                    //创建结点并赋值属性
                    Element element = problemElem.element(type + "-files").addElement(type + "-file");
                    setIdAndFileNameAndDate(fileName, fileDto.getLastUpdateDate(), element);
                    //设置结点内的值
                    element.setText(fileDto.getFileValue());
                    break;
                }
            }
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
    public List<FileDto> getFiles(String xml) throws DocumentException {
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
                    fileDto.setRequiredFile(judgeIfIsRequiredFile(filename));

                    if(lastUpdateDate != null) {
                        fileDto.setLastUpdateDate(DateFormatTransformUtil.getDateFromString(lastUpdateDate));
                    }
                    fileDtos.add(fileDto);
                }

            }
        }
        return fileDtos;
    }

    private boolean judgeIfIsRequiredFile(String filename) {
        for (String includeFileName : includeFileNames) {
            if (includeFileName.equals(filename)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 在某节点写赋值内容
     *
     * @param targetElemName 对应目标结点的名称
     * @param value          所创建结点中的内容
     * @param xml            新节点加入到的xml字符串
     * @throws DocumentException
     */
    public String setSpecificContentToTarget(String targetElemName, String value, String xml) throws DocumentException {
        //value为null不能赋值
        if (value == null) {
            return xml;
        }
        Document document = DocumentHelper.parseText(xml);
        Element element = document.getRootElement().element(targetElemName);
        element.setText(value);
        return document.asXML();
    }

    /**
     * 根据id值从xml字符串中获取结点内容
     *
     * @param id  结点id
     * @param xml xml字符串
     * @return
     * @throws DocumentException
     */
    public String getSpecificContentById(String name, String id, String xml) throws DocumentException {
        Document document = DocumentHelper.parseText(xml);
        try {
            Node node = document.selectSingleNode(String.format("/problem/%ss/%s[@ID='%s']", name, name, id));
            if (node == null) {
                return null;
            }
            return node.getText();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("xml解析出现异常");
        }
    }

    /**
     * 在某父节点下创建子节点 并赋值内容
     *
     * @param fatherElemName 父节点名称（会通过该名称去除其父节点名称的s做字节点名称）
     * @param value          所创建结点中的内容
     * @param xml            新节点加入到的xml字符串
     * @throws DocumentException
     */
    public String setSpecificContentUnderFather(String fatherElemName, String idAndFileName, String value, Date lastUpdateDate, String xml) throws DocumentException {
        //value为null不能赋值
        if (value == null) {
            return xml;
        }
        Document document = DocumentHelper.parseText(xml);
        Element fatherElem = document.getRootElement().element(fatherElemName);
        String sonElemName = fatherElemName.substring(0, fatherElemName.length() - 1);
        Element sonElement = fatherElem.addElement(sonElemName);
        setIdAndFileNameAndDate(idAndFileName, lastUpdateDate, sonElement);
        sonElement.setText(value);
        return document.asXML();
    }

    /**
     * 设置ID和fileName属性
     *
     * @param value   ID和fileName属性值
     * @param element 所需设置属性的结点
     */
    public void setIdAndFileNameAndDate(String value, Date date, Element element) {
        element.addAttribute("ID", value);
        element.addAttribute("filename", value);
        if (date != null) {
            element.addAttribute("last_update_date", DateFormatTransformUtil.getDateFormatStringFromDate(date));
        }
    }

}
