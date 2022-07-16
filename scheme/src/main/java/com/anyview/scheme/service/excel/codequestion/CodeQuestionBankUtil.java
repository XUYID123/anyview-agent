package com.anyview.scheme.service.excel.codequestion;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.QuestionDto;
import com.anyview.scheme.service.excel.codequestion.processor.FileAndXmlProcessorUtil;
import com.anyview.scheme.util.filter.FileAndXmlProcessor;
import com.anyview.scheme.util.ZipFileUtil;
import lombok.extern.slf4j.Slf4j;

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
public class CodeQuestionBankUtil {
    private final QuestionBank questionBank;
    private final File zip;
    private ZipFile zipFile;
    private String questionFolderName;
    private File tempFile;

    /**
     * 题库解析主操作函数
     * @param zip controller传入的文件
     * @param questionBank 题库对象 用于获取内容
     * @return 该题库下的解析完的所有题目对象
     */
    public static List<Question> getQuestionsFromMultipartFile(File zip, QuestionBank questionBank) throws IOException {
        return new CodeQuestionBankUtil(zip,questionBank).getQuestionsFromMultipartFile();
    }

    private CodeQuestionBankUtil(File zip, QuestionBank questionBank) {
        this.questionBank = questionBank;
        this.zip = zip;
    }


    /** 中multipartFile文件中获取question*/
    private List<Question> getQuestionsFromMultipartFile() throws IOException {
        try {
            transformFileToZipFile();
            return getQuestionsFromZipFile();
        } finally {
            if (zipFile != null) {
                zipFile.close();
            }
        }
    }

    /** 把zip文件装换成zipFile对象 */
    private void transformFileToZipFile() throws IOException {
        zipFile = new ZipFile(Objects.requireNonNull(zip), Charset.forName("gbk"));
    }

    /**
     * 进行文件的解析
     * 把zipFile对象转换成question对象
     */
    private List<Question> getQuestionsFromZipFile() throws IOException {

        List<Question> questions = new LinkedList<>();

        //遍历键值对
        for (Map.Entry<String, List<ZipEntry>> entry : getFileNameToZipEntriesEntrySetFromZipFile()) {
            questionFolderName = entry.getKey();
            //判断文件名称是否合理
            judgeQuestionFolderNameIfValid();
            //根据entry中的value，来获取question对象
            Question question = getQuestionFromZipEntries(entry.getValue());
            //检验文件名称是否和题目名称一致
            if (!questionFolderName.equals(question.getName())) {
                throw new RuntimeException("文件["+questionFolderName+"]中文件名称和题目名称不一致");
            }
            //继承数据的设值
            question.setBankId(questionBank.getId());
            question.setPublicLevel(questionBank.getPublicLevel());

            questions.add(question);
        }
        return questions;
    }

    /** 获取以最外层文件名做为key，文件夹内的zipEntry的list做为value的map */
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


    /** 获取到文件的最外围文件名 */
    private String getFrontFileName(ZipEntry zipEntry) {
        String file = zipEntry.getName();
        if (file.contains("/")){
            return file.substring(0,file.indexOf("/"));
        }
       return file;
    }

    /** 用正则表达式判断文件名称是否合理 */
    private void judgeQuestionFolderNameIfValid() {
        String regex = "^[A-Za-z0-9_-]+$";
        if (!questionFolderName.matches(regex)) {
            throw new RuntimeException("["+ questionFolderName +"]文件名名称包含除字母，数字以及下划线以外的字符");
        }
    }

    /** 根据zipEntries中的attrs文件，和程序文件生成question对象*/
    private Question getQuestionFromZipEntries(List<ZipEntry> zipEntries) throws IOException {
        //从zipEntries中的attr文件中获取question
        Question question = getQuestionAfterAnalysingTheExcel(zipEntries);

        //检测文件 和 生成xml字符串
        FileAndXmlProcessor<Question> fileAndXmlProcessor ;
        fileAndXmlProcessor = FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(question.getLanguage());


        zipEntries = fileAndXmlProcessor.firstFilterForZip(zipEntries,questionFolderName);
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
                return CodeQuestionExcelAnalyseUtil.invoke(zipFile.getInputStream(zipEntry),questionFolderName);
            }
        }

        throw new RuntimeException("["+ questionFolderName + "]文件夹中缺少Attr.xls(x)文件");
    }


    private boolean isAttrExcel(ZipEntry zipEntry) {
        return ZipFileUtil.isTargetFileByEntry(zipEntry,"Attr.xlsx") ||
                ZipFileUtil.isTargetFileByEntry(zipEntry,"Attr.xls");
    }
}
