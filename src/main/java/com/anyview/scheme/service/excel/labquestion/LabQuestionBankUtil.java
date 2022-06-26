package com.anyview.scheme.service.excel.labquestion;

import com.anyview.dto.FileDto;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.excel.labquestion.processor.LabFileAndXmlProcessorUtil;
import com.anyview.scheme.util.ZipFileUtil;
import com.anyview.scheme.util.filter.FileAndXmlProcessor;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 使用zip形式添加实验题库时的解析
 * @author fzw
 * @date 2022-05-25 21:00
 */
public class LabQuestionBankUtil {

    private final QuestionBank questionBank;
    private final File zip;
    private ZipFile zipFile;
    private String questionFolderName;
    private List<Long> schoolIds;

    private LabQuestionBankUtil(File zip, QuestionBank questionBank,List<Long> schoolIds) {
        this.questionBank = questionBank;
        this.zip = zip;
        this.schoolIds = schoolIds;
    }
    /**
     * 实验题目解析主要工具
     * @param zip controller传入的文件
     * @param questionBank 题库对象 用于获取内容
     * @return 该题库下的解析完的所有题目对象
     */
    public static List<LabQuestionDto> getQuestionsFromMultipartFile(File zip, QuestionBank questionBank,List<Long> schoolIds) throws IOException {
        return new LabQuestionBankUtil(zip,questionBank,schoolIds).getQuestionsFromMultipartFile();
    }

    /**
     * 中multipartFile文件中获取question
     */
    private List<LabQuestionDto> getQuestionsFromMultipartFile() throws IOException {
        try {
            transformFileToZipFile();
            return getQuestionsFromZipFile();
        } finally {
            if (zipFile != null) {
                zipFile.close();
            }
        }
    }

    /**
     * 把zip文件装换成zipFile对象
     */
    private void transformFileToZipFile() throws IOException {
        zipFile = new ZipFile(Objects.requireNonNull(zip), Charset.forName("gbk"));
    }


    /**
     * 进行文件的解析
     * 把zipFile对象转换成question对象
     */
    private List<LabQuestionDto> getQuestionsFromZipFile() throws IOException {
        List<LabQuestionDto> questions = new LinkedList<>();

        //遍历键值对
        for (Map.Entry<String, List<ZipEntry>> entry : getFileNameToZipEntriesEntrySetFromZipFile()) {
            //所有文件夹下的第一层就是题目的文件
            questionFolderName = entry.getKey();
            //判断文件名称是否合理
            judgeQuestionFolderNameIfValid();
            //根据entry中的value，来获取labQuestion对象
            LabQuestionDto labQuestion = getQuestionFromZipEntries(entry.getValue());
            //检验题目名称是否和文件夹名称一致
            if (!questionFolderName.equals(labQuestion.getName())) {
                throw new RuntimeException("文件["+questionFolderName+"]中文件名称和题目名称不一致");
            }
            //继承数据的设值
            labQuestion.setBankId(questionBank.getId());
            labQuestion.setPublicLevel(questionBank.getPublicLevel());

            questions.add(labQuestion);
        }
        return questions;
    }

    /**
     * 根据zipEntries中的attrs文件，和程序文件生成question对象
     */
    private LabQuestionDto getQuestionFromZipEntries(List<ZipEntry> zipEntries) throws IOException {
        //从zipEntries中的attr文件中获取question
        LabQuestionDto labQuestion = getQuestionAfterAnalysingTheExcel(zipEntries);

        //检测编程文件和 生成xml字符串
        FileAndXmlProcessor<LabQuestionDto> fileAndXmlProcessor ;
        fileAndXmlProcessor = LabFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(labQuestion.getLanguage());
        zipEntries = fileAndXmlProcessor.firstFilterForZip(zipEntries);
        List<FileDto> fileDtos = fileAndXmlProcessor.checkAndGetValidFileDtos(zipEntries, zipFile, questionFolderName);
        fileAndXmlProcessor.makeXml(labQuestion,fileDtos);

        //检测word文件，并添加到labQuestion
        boolean flag = false;
        for (ZipEntry zipEntry : zipEntries) {
            if (zipEntry.getName().matches("((?!/).)*/所有题目\\.docx")) {
                System.out.println(zipEntry.getName());
                LabWordFileUtil labWordFileUtil = new LabWordFileUtil();
                labWordFileUtil.parseWord(zipFile.getInputStream(zipEntry),labQuestion,questionBank,schoolIds);
                flag = true;
                break;
            }
        }
        if (!flag) {
            throw new RuntimeException("["+questionFolderName + "]文件中不含所有题目.dock");
        }
        return labQuestion;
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
     * 从attr文件中获取question
     */
    private LabQuestionDto getQuestionAfterAnalysingTheExcel(List<ZipEntry> zipEntries) throws IOException {
        for (ZipEntry zipEntry : zipEntries) {
            //通过attr文件生成question对象
            if (isAttrExcel(zipEntry)) {
                return LabQuestionExcelAnalyseUtil.invoke(zipFile.getInputStream(zipEntry),questionFolderName);
            }
        }

        throw new RuntimeException("["+ questionFolderName + "]文件夹中缺少Attr.xls(x)文件");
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
        String regex = "^[A-Za-z0-9_-]+$";
        if (!questionFolderName.matches(regex)) {
            throw new RuntimeException("["+ questionFolderName +"]文件名名称包含除字母，数字以及下划线以外的字符");
        }
    }

    private boolean isAttrExcel(ZipEntry zipEntry) {
        return ZipFileUtil.isTargetFileByEntry(zipEntry,"Attr.xlsx") ||
                ZipFileUtil.isTargetFileByEntry(zipEntry,"Attr.xls");
    }
}
