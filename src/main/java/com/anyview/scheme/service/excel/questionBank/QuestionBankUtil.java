package com.anyview.scheme.service.excel.questionBank;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import com.anyview.entity.QuestionBank;
import com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.FileAndXmlProcessor;
import com.anyview.scheme.util.ZipFileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public class QuestionBankUtil {
    private final static Logger LOGGER = LoggerFactory.getLogger(QuestionBankUtil.class);
    private final static String ZIP_TYPE = "zip";
    private final QuestionBank questionBank;
    private final MultipartFile zip;
    private ZipFile zipFile;
    private String questionFolderName;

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

    public List<Question> getQuestionsFromMultipartFile() throws IOException {
        LOGGER.info("开始解析{}文件", zip.getOriginalFilename());

        judgeIfValidZip();
        transformMultipartFileToZipFile();
        return getQuestionsFromZipFile();
    }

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

    private void transformMultipartFileToZipFile() {
        try {
            String originalFile = zip.getOriginalFilename();
            String[] filename = Objects.requireNonNull(originalFile).split("\\.");
            File file = File.createTempFile("temp", filename[1]);
            zip.transferTo(file);
            zipFile = new ZipFile(Objects.requireNonNull(file), Charset.forName("gbk"));
            file.deleteOnExit();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private List<Question> getQuestionsFromZipFile() throws IOException {
        LOGGER.info("开始解析{}文件", zip.getOriginalFilename());

        List<Question> questions = new LinkedList<>();

        //遍历键值对
        for (Map.Entry<String, List<ZipEntry>> entry : getFileNameToZipEntriesEntrySetFromZipFile()) {
            questionFolderName = entry.getKey();

            judgeQuestionFolderNameIfValid();

            Question question = getQuestionFromZipEntries(entry.getValue());
            //继承数据的设值
            question.setBankId(questionBank.getId());
            question.setPublicLevel(questionBank.getPublicLevel());

            questions.add(question);
        }
        return questions;
    }

    private Set<Map.Entry<String, List<ZipEntry>>> getFileNameToZipEntriesEntrySetFromZipFile() {
        //过滤掉不是在zip文件中最外一层的文件夹内的文件，并以文件夹名称分组
        Map<String, List<ZipEntry>> questionFileNameToZipEntries =
                zipFile.stream().filter(this::filterQuestionFileInOutermostFolder).
                        collect(Collectors.groupingBy(this::getFrontFileName));

        if (questionFileNameToZipEntries.size() == 0) {
            throw new RuntimeException("导入的题库文件为空，导入失败");
        }

        //获取文件名与文件集合的键值对集合
        return questionFileNameToZipEntries.entrySet();
    }

    /**
     * 排除掉对应为题目文件夹的zipEntry
     */
    private boolean filterQuestionFileInOutermostFolder(ZipEntry zipEntry) {
        String name = zipEntry.getName();
        return name.split("/").length == 2 && name.lastIndexOf("/") != name.length() - 1;
    }

    /**
     * 获取到文件的最外围文件名
     */
    private String getFrontFileName(ZipEntry zipEntry) {
        String file = zipEntry.getName();
        return file.substring(0,file.indexOf('/'));
    }

    private void judgeQuestionFolderNameIfValid() {
        String REGEX_OF_FOLDER = "^[A-Za-z0-9_-]+$";
        if (!questionFolderName.matches(REGEX_OF_FOLDER)) {
            throw new RuntimeException("["+ questionFolderName +"]文件名名称包含除字母，数字以及下划线以外的字符");
        }
    }

    private Question getQuestionFromZipEntries(List<ZipEntry> zipEntries) throws IOException {
        Question question = getQuestionAfterAnalysingTheExcel(zipEntries);

        //检测文件 和 生成xml字符串
        FileAndXmlProcessor fileAndXmlProcessor = FileAndXmlProcessor.checkLanguageAndGetXmlMaker(question.getLanguage());
        List<FileDto> fileDtos = fileAndXmlProcessor.checkAndGetValidFileDtos(zipEntries, zipFile, questionFolderName);
        fileAndXmlProcessor.makeXml(question,fileDtos);

        return question;
    }

    private Question getQuestionAfterAnalysingTheExcel(List<ZipEntry> zipEntries) throws IOException {
        for (ZipEntry zipEntry : zipEntries) {
            if (isAttrExcel(zipEntry)) {
                return ExcelAnalyseUtil.invoke((zipFile.getInputStream(zipEntry)),questionFolderName);
            }
        }

        throw new RuntimeException("["+ questionFolderName + "]文件夹中缺少Attr.xls(x)文件");
    }


    private boolean isAttrExcel(ZipEntry zipEntry) {
        return ZipFileUtils.isTargetFileByEntry(zipEntry,"Attr.xlsx") ||
                ZipFileUtils.isTargetFileByEntry(zipEntry,"Attr.xls");
    }
}
