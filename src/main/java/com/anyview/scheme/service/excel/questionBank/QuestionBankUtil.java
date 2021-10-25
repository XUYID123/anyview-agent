package com.anyview.scheme.service.excel.questionBank;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.FileAndXmlProcessor;
import com.anyview.scheme.util.SchemeFileUtil;
import com.anyview.scheme.util.ZipFileUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * @author dada
 * @date 2020/11/7-19:21
 */
@Slf4j
public class QuestionBankUtil {
    private final static String ZIP_TYPE = "zip";
    private final QuestionBank questionBank;
    private final MultipartFile zip;
    private ZipFile zipFile;
    private String questionFolderName;
    private File tempFile;

    /**
     * 题库解析主操作函数
     * @param zip controller传入的文件
     * @param questionBank 题库对象 用于获取内容
     * @return 该题库下的解析完的所有题目对象
     */
    public static List<Question> getQuestionsFromMultipartFile(MultipartFile zip, QuestionBank questionBank) throws IOException {
        return new QuestionBankUtil(zip,questionBank).getQuestionsFromMultipartFile();
    }

    private QuestionBankUtil(MultipartFile zip, QuestionBank questionBank) {
        this.questionBank = questionBank;
        this.zip = zip;
    }


    /**
     * 中multipartFile文件中获取question
     */
    private List<Question> getQuestionsFromMultipartFile() throws IOException {
        log.info("开始解析{}文件", zip.getOriginalFilename());

        try {
            judgeIfValidZip();
            transformMultipartFileToZipFile();
            return getQuestionsFromZipFile();
        } finally {
            if (zipFile != null) {
                zipFile.close();
                FileUtils.deleteQuietly(tempFile);
            }
        }
    }

    /**
     * 用于判断文件是否是一个合理的文件
     */
    private void judgeIfValidZip() {
        //判断文件是否为空
        if (zip.getSize() <= 0) {
            throw new RuntimeException("导入题库文件大小为0，导入失败");
        }

        //判断上传文件类型合理性
        if (!ZipFileUtils.isType(Objects.requireNonNull(zip.getOriginalFilename()),ZIP_TYPE)) {
            throw new RuntimeException("上传的文件类型需为zip文件");
        }
    }

    /**
     * 把zip文件装换成zipFile对象
     */
    private void transformMultipartFileToZipFile() throws IOException {
        try {
            String originalFile = zip.getOriginalFilename();
            //获取无.zip的文件名称
            String[] filename = Objects.requireNonNull(originalFile).split("\\.");
            //这里有问题，文件名称会出现重复的情况，如果在同一时间出现两个人
            tempFile = File.createTempFile("temp", SchemeFileUtil.getFileName(filename[1]));
            zip.transferTo(tempFile);
            zipFile = new ZipFile(Objects.requireNonNull(tempFile), Charset.forName("gbk"));
        } catch (IOException e) {
            //这里如果出现lo异常，先打印然后新整一个抛出
            log.error("ERROR", e);
            throw new IOException();
        }
    }

    /**
     * 进行文件的解析
     * 把zipFile对象转换成question对象
     */
    private List<Question> getQuestionsFromZipFile() throws IOException {
        log.info("开始解析{}文件", zip.getOriginalFilename());

        List<Question> questions = new LinkedList<>();

        //遍历键值对
        for (Map.Entry<String, List<ZipEntry>> entry : getFileNameToZipEntriesEntrySetFromZipFile()) {
            questionFolderName = entry.getKey();
            //判断文件名称是否合理
            judgeQuestionFolderNameIfValid();
            //根据entry中的value，来获取question对象
            Question question = getQuestionFromZipEntries(entry.getValue());
            //继承数据的设值
            question.setBankId(questionBank.getId());
            question.setPublicLevel(questionBank.getPublicLevel());

            questions.add(question);
        }
        return questions;
    }

    /**
     * 获取以最外层文件名做为key，文件夹内的zipEntry的list做为value的map
     */
    private Set<Map.Entry<String, List<ZipEntry>>> getFileNameToZipEntriesEntrySetFromZipFile() {
        //过滤掉不是在zip文件中最外一层的文件夹内的文件，并以文件夹名称分组
        Map<String, List<ZipEntry>> questionFileNameToZipEntries =
                zipFile.stream().collect(Collectors.groupingBy(this::getFrontFileName));

        if (questionFileNameToZipEntries.size() == 0) {
            throw new RuntimeException("导入的题库文件为空，导入失败");
        }

        //获取文件名与文件集合的键值对集合
        return questionFileNameToZipEntries.entrySet();
    }


    /**
     * 获取到文件的最外围文件名
     */
    private String getFrontFileName(ZipEntry zipEntry) {
        String file = zipEntry.getName();
        if (file.contains("/")){
            return file.substring(0,file.indexOf("/"));
        }
       return file;
    }

    /**
     * 用正则表达式判断文件名称是否合理
     */
    private void judgeQuestionFolderNameIfValid() {
        String REGEX_OF_FOLDER = "^[A-Za-z0-9_-]+$";
        if (!questionFolderName.matches(REGEX_OF_FOLDER)) {
            throw new RuntimeException("["+ questionFolderName +"]文件名名称包含除字母，数字以及下划线以外的字符");
        }
    }

    /**
     * 根据zipEntries中的attrs文件，和程序文件生成question对象
     */
    private Question getQuestionFromZipEntries(List<ZipEntry> zipEntries) throws IOException {
        //从zipEntries中的attr文件中获取question
        Question question = getQuestionAfterAnalysingTheExcel(zipEntries);

        //检测文件 和 生成xml字符串
        FileAndXmlProcessor fileAndXmlProcessor ;
        fileAndXmlProcessor = FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(question.getLanguage());


        zipEntries = fileAndXmlProcessor.firstFilterForZip(zipEntries);
        List<FileDto> fileDtos = fileAndXmlProcessor.checkAndGetValidFileDtos(zipEntries, zipFile, questionFolderName);
        fileAndXmlProcessor.makeXml(question,fileDtos);

        return question;
    }

    /**
     * 从attr文件中获取question
     */
    private Question getQuestionAfterAnalysingTheExcel(List<ZipEntry> zipEntries) throws IOException {
        for (ZipEntry zipEntry : zipEntries) {
            //通过attr文件生成question对象
            if (isAttrExcel(zipEntry)) {
                return ExcelAnalyseUtil.invoke(zipFile.getInputStream(zipEntry),questionFolderName);
            }
        }

        throw new RuntimeException("["+ questionFolderName + "]文件夹中缺少Attr.xls(x)文件");
    }


    private boolean isAttrExcel(ZipEntry zipEntry) {
        return ZipFileUtils.isTargetFileByEntry(zipEntry,"Attr.xlsx") ||
                ZipFileUtils.isTargetFileByEntry(zipEntry,"Attr.xls");
    }
}
