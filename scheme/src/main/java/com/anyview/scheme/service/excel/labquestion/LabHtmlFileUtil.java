package com.anyview.scheme.service.excel.labquestion;

import com.anyview.constants.QuestionEnum;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static com.anyview.scheme.provider.BeanProvider.*;

/**
 * 转换工具2
 * 先转换为html
 * 然后分配到beforeClass,onClass,afterClass
 * 然后添加练习
 *
 * @author fzw
 * @date 2022-06-17 19:58
 */
@Slf4j
public class LabHtmlFileUtil {

    /**
     * 实验题中练习题总分
     */
    private static final Integer pointSum = 100;
    /**
     * 记录解析到的练习题的order
     */
    private Integer practiceQuestionOrder = 1;
    private LabQuestionDto labQuestionDto;
    /**
     * 检验练习题编号是否重复
     */
    private Set<String> practiceQuestionNumberSet = new HashSet<>();
    /**
     * 记录上下文
     */
    private String proText;
    /**
     * subject,beforeClass等的elements集合
     */
    private List<Elements> workElementsList;

    public LabHtmlFileUtil(LabQuestionDto labQuestionDto) {
        this.labQuestionDto = labQuestionDto;
        this.workElementsList = new ArrayList<>();
        addHtmlToWorkElements(labQuestionDto.getSubject());
        addHtmlToWorkElements(labQuestionDto.getBeforeClass());
        addHtmlToWorkElements(labQuestionDto.getOnClass());
        addHtmlToWorkElements(labQuestionDto.getAfterClass());
    }

    public LabHtmlFileUtil() {

    }

    /**
     * 解析html 并添加到labQuestion中
     */
    public static void parse(List<ZipEntry> zipEntries, ZipFile zipFile, LabQuestionDto labQuestion) throws IOException {
        LabHtmlFileUtil labHtmlFileUtil = new LabHtmlFileUtil();
        //解析出subject,beforeClass，onClass,afterClass到labQuestion中
        List<Elements> elements = parseWorksStringFromZipEntries(zipEntries, zipFile, labQuestion);
        labHtmlFileUtil.labQuestionDto = labQuestion;
        labHtmlFileUtil.workElementsList = elements;
        //解析练习题
        if (labQuestion.getType() == 0) {
            try {
                labHtmlFileUtil.parsePracticeQuestions();
            } catch (Exception e) {
                throw new RuntimeException("解析【" + labQuestion.getName() + "】文件出错：" + e.getMessage());
            }
        }
    }

    /**
     * 解析实验题中的beforeClass，onClass,afterClass的练习题
     */
    public static void parseLabPracticeQuestions(LabQuestionDto labQuestionDto) {
        //解析练习题
        new LabHtmlFileUtil(labQuestionDto).parsePracticeQuestions();
    }

    /**
     * 取代实验题中beforeClass，onClass,afterClass中练习题变为标签
     */
    public static void practiceQuestionLabelReplace(LabQuestionDto labQuestionDto) {
        LabHtmlFileUtil labHtmlFileUtil = new LabHtmlFileUtil();
        labQuestionDto.setBeforeClass(labHtmlFileUtil.practiceQuestionLabelReplace(labQuestionDto.getBeforeClass(),
                labQuestionDto.getName(), labQuestionDto.getId()));
        labQuestionDto.setOnClass(labHtmlFileUtil.practiceQuestionLabelReplace(labQuestionDto.getOnClass(),
                labQuestionDto.getName(), labQuestionDto.getId()));
        labQuestionDto.setAfterClass(labHtmlFileUtil.practiceQuestionLabelReplace(labQuestionDto.getAfterClass(),
                labQuestionDto.getName(), labQuestionDto.getId()));

    }


    private static List<Elements> parseWorksStringFromZipEntries(List<ZipEntry> zipEntries, ZipFile zipFile, LabQuestionDto labQuestion) throws IOException {
        //文件过滤
        ZipEntry htmlZipEntry = filterHtmlFile(zipEntries, labQuestion.getName());
        if (Objects.isNull(htmlZipEntry)) {
            throw new RuntimeException("[" + labQuestion.getName() + "]文件中不含[Quiz_" + labQuestion.getName() + ".html]文件,或者文件位置不对");
        }
        Map<String, ZipEntry> imgZipEntryMap = filterImgFile(zipEntries, labQuestion.getName());
        //获取html
        InputStream inputStream = zipFile.getInputStream(htmlZipEntry);
        String html = IOUtils.toString(inputStream, "gbk");
        Document doc;
        doc = Jsoup.parse(html);
        //去除word的标记
        doc.getElementsByClass("msocomtxt").remove();
        doc.getElementsByClass("msocomoff").remove();
        doc.getElementsByClass("MsoCommentReference").remove();
        //取代图片
        Elements imgElements = doc.select("img");
        for (Element element : imgElements) {
            String imgUrl = element.attr("src");
            String imgName = imgUrl.substring(imgUrl.lastIndexOf("/") + 1);
            ZipEntry imgZipEntry = imgZipEntryMap.get(imgName);
            String newImgUrl = fileService.saveFile(zipFile.getInputStream(imgZipEntry), imgName);
            element.attr("src", newImgUrl);
        }
        //解析出beforeClass,onClass,afterClass
        return parseH1(doc, labQuestion);
    }

    /**
     * 解析html中的所有h1，分配到beforeClass,onClass,afterClass,
     * 返回解析出的subject,beforeClass,onClass,afterClass的elements
     */
    private static List<Elements> parseH1(Document doc, LabQuestionDto labQuestionDto) {
        List<Elements> workElementsList = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            workElementsList.add(new Elements());
        }
        //获取所有页的内容
        Elements wordSectionElements = doc.select("div[class^=WordSection]");
        Elements elements = new Elements();
        for (Element element : wordSectionElements) {
            elements.addAll(element.children());
        }
        //用于标记加下来的标签是beforeClass,还是onClass等
        int flag = -1;
        for (Element element : elements) {
            if ("h1".equals(element.tagName())) {
                if (labQuestionDto.getType() == 0) {
                    if ("实验目的".equals(element.text())) {
                        flag = 0;
                    } else if ("课前预习".equals(element.text())) {
                        flag = 1;
                    } else if ("课堂学习".equals(element.text())) {
                        flag = 2;
                    } else if ("课后复习".equals(element.text())) {
                        flag = 3;
                    }
                } else if (labQuestionDto.getType() == 1) {
                    if ("问题描述".equals(element.text())) {
                        flag = 0;
                    } else if ("基本要求".equals(element.text())) {
                        flag = 1;
                    } else if ("测试数据".equals(element.text())) {
                        flag = 2;
                    } else if ("选做内容".equals(element.text())) {
                        flag = 3;
                    }
                }
            } else {
                if (flag != -1) {
                    workElementsList.get(flag).add(element);
                }
            }
        }
        //添加head中的type
        for (Elements es : workElementsList) {
            es.addAll(doc.select("head").select("style"));
        }
        labQuestionDto.setSubject(workElementsList.get(0).toString());
        labQuestionDto.setBeforeClass(workElementsList.get(1).toString());
        labQuestionDto.setOnClass(workElementsList.get(2).toString());
        labQuestionDto.setAfterClass(workElementsList.get(3).toString());
        return workElementsList;
    }

    private static ZipEntry filterHtmlFile(List<ZipEntry> zipEntries, String questionFolderName) {
        for (ZipEntry zipEntry : zipEntries) {
            if (zipEntry.getName().matches(questionFolderName + "/Quiz_" + questionFolderName + "\\.(html|htm)")) {
                return zipEntry;
            }
        }
        return null;
    }

    private static Map<String, ZipEntry> filterImgFile(List<ZipEntry> zipEntries, String questionFolderName) {
        Map<String, ZipEntry> imgZipEntryMap = new HashMap<>();
        for (ZipEntry zipEntry : zipEntries) {
            Pattern pattern = Pattern.compile("^" + questionFolderName + "/Quiz_" + questionFolderName + "\\.files/(.*)$");
            Matcher matcher = pattern.matcher(zipEntry.getName());
            if (matcher.find()) {
                imgZipEntryMap.put(matcher.group(1), zipEntry);
            }
        }
        return imgZipEntryMap;
    }

    /**
     * 如果字符串不为空，这获取html中body部分，如果为空，直接新建一个element
     */
    private void addHtmlToWorkElements(String html) {
        if (Objects.nonNull(html) && !"".equals(html)) {
            this.workElementsList.add(Jsoup.parse(html).body().children());
        } else {
            this.workElementsList.add(new Elements());
        }
    }

    private String practiceQuestionLabelReplace(String html, String labQuestionName, Long labQuestionId) {
        //去除所有h3标签
        Document doc = Jsoup.parse(html);
        doc.select("h3").remove();
        //取代练习题的标签
        for (Element element : doc.select("table")) {
            //通过第一个格子来判断是否是练习题的表格
            String text = element.select("tr").get(0).select("td").get(0).text();
            if (text.contains("题目编号")) {
                PracticeQuestionDto practiceQuestionDto = parsePracticeQuestionNumberAndRemark(element, labQuestionName);
                //获取练习题id
                Long practiceQuestionId = practiceQuestionDao.findIdByNameAndLabQuestionId(practiceQuestionDto.getName(), labQuestionId);
                Element newElement = new Element("p");
                Element newElementChild = new Element("button");
                newElementChild.attr("id", "p_" + practiceQuestionId);
                newElementChild.attr("class", "practice_question_button");
                newElementChild.text(practiceQuestionDto.getRemark());
                newElement.appendChild(newElementChild);
                element.replaceWith(newElement);
            }
        }
        return doc.body().children().toString();
    }

    private void parsePracticeQuestions() {
        labQuestionDto.setPracticeQuestions(new ArrayList<>());
        for (int i = 1; i < workElementsList.size(); i++) {
            //遍历每一个beforeClass,onClass,afterClass，一个h3标签并且下一个标签为table则为练习题
            for (Element element : workElementsList.get(i).select("table")) {
                //通过第一个格子来判断是否是练习题的表格
                String text = element.select("tr").get(0).select("td").get(0).text();
                if (text.contains("题目编号")) {
                    PracticeQuestionDto practiceQuestion = parsePracticeQuestion(element, i);
                    practiceQuestion.setOrder(practiceQuestionOrder);
                    practiceQuestionOrder++;
                    labQuestionDto.getPracticeQuestions().add(practiceQuestion);
                }
            }
        }
        //检验选择题分数是否合法
        float sum = 0F;
        for (PracticeQuestionDto practiceQuestionDto : labQuestionDto.getPracticeQuestions()) {
            sum += practiceQuestionDto.getPoint() * 100;
        }
        if (sum != pointSum * 100F) {
            throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，练习题分值之和不为[" + pointSum + "]");
        }
    }


    /**
     * 解析练习题
     * \ 题目编号  \   \
     * \ 题目名称  \   \
     * \ 题型      \   \
     * \ 上传附件  \   \
     * \ 分值      \   \
     * \ 题干      \   \
     * \  选择题或填空题答案\  \
     */
    private PracticeQuestionDto parsePracticeQuestion(Element tableElement, Integer flag) {
        proText = tableElement.text();
        PracticeQuestionDto practiceQuestion = new PracticeQuestionDto();
        Elements trList = tableElement.select("tr");
        int index = 0;
        //编号
        String number = trList.get(index++).select("td").get(1).text();
        proText = number;
        String beforeClassNumberRegex = "^YX(0[1-9]|[1-9][0-9])$";
        String onClassNumberRegex = "^KT(0[1-9]|[1-9][0-9])$";
        String afterClassNumberRegex = "^FX(0[1-9]|[1-9][0-9])$";
        switch (flag) {
            case 1:
                if (!number.matches(beforeClassNumberRegex)) {
                    throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，课前预习题编号格式:[YX01-YX99],请检查docx文件，并且确认是否已把最新文件导出为html");
                }
                break;
            case 2:
                if (!number.matches(onClassNumberRegex)) {
                    throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，课堂学习编号格式:[KT01-KT99],请检查docx文件，并且确认是否已把最新文件导出为html");
                }
                break;
            case 3:
                if (!number.matches(afterClassNumberRegex)) {
                    throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，课后复习题编号格式:[FX01-FX99],请检查docx文件，并且确认是否已把最新文件导出为html");
                }
                break;
            default:
                throw new RuntimeException("系统错误");
        }
        if (practiceQuestionNumberSet.contains(number)) {
            throw new RuntimeException("[" + proText + "]附近解析[练习题编号][" + number + "]重复,请检查docx文件，并且确认是否已把最新文件导出为html");
        }
        practiceQuestionNumberSet.add(number);
        practiceQuestion.setName(getPracticeQuestionName(labQuestionDto.getName(), number));
        //添加remark
        practiceQuestion.setRemark(trList.get(index++).select("td").get(1).text());
        //类型
        Integer type = checkAndGetNumber(trList.get(index++).select("td").get(1).text());
        practiceQuestion.setType(type);
        //是否上传附件
        int canSubmitArchive = checkAndGetCanSubmitArchive(trList.get(index++).select("td").get(1).text());
        practiceQuestion.setCanSubmitArchive(canSubmitArchive);
        //难度
        int difficulty = checkAndGetDifficulty(trList.get(index++).select("td").get(1).text());
        practiceQuestion.setDifficulty(difficulty);
        //分值
        double point = checkAndGetPoint(trList.get(index++).select("td").get(1).text());
        practiceQuestion.setPoint(point);
        //题干
        practiceQuestion.setQuestionStem(trList.get(index++).select("td").get(1).html());
        //选择题选项,如果是练习题，那么接下来都是选项
        if (practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())
                || practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue())) {
            //解析选择题
            List<OptionSelect> optionSelects = new ArrayList<>();
            List<Boolean> optionSolution = new ArrayList<>();
            int order = 0;
            while (index < trList.size()) {
                OptionSelect optionSelect = new OptionSelect();
                optionSelect.setContent(trList.get(index).select("td").get(1).html());
                //检验是否是正确选项
                if ("√".equals(trList.get(index).select("td").get(0).text().trim())) {
                    optionSolution.add(true);
                } else {
                    optionSolution.add(false);
                }
                optionSelect.setOrder(order);
                optionSelects.add(optionSelect);
                order++;
                index++;
            }
            practiceQuestion.setOptionSolution(optionSolution);
            practiceQuestion.setOptionSelects(optionSelects);
            //进行检验
            String s = practiceQuestionService.checkPracticeQuestionOptionSelect(practiceQuestion);
            if (s != null) {
                throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，" + s + "，请检查docx文件，并且确认是否已把最新文件导出为html");
            }
        } else {
            //如果是解答题，则获取答案
            practiceQuestion.setSolutionContent(trList.get(7).select("td").get(1).html());
        }
        return practiceQuestion;
    }

    private Integer checkAndGetNumber(String s) {
        String message = "[" + proText + "]附近解析[题目类型]出错,题目类型必须是[1-5]的数字，请检查docx文件，并且确认是否已把最新文件导出为html";
        //检验是否是int
        if (!s.trim().matches("\\d+")) {
            throw new RuntimeException(message);
        }
        Integer type = Integer.parseInt(s);
        for (QuestionEnum.practiceQuestionTypeEnum typeEnum : QuestionEnum.practiceQuestionTypeEnum.values()) {
            if (typeEnum.getValue().equals(type)) {
                return type;
            }
        }
        throw new RuntimeException(message);
    }

    private Integer checkAndGetCanSubmitArchive(String s) {
        String message = "[" + proText + "]附近解析[上传附件]出错,必须是[0-1]的数字，请检查docx文件，并且确认是否已把最新文件导出为html";
        //检验是否是int
        if (!s.trim().matches("\\d+")) {
            throw new RuntimeException(message);
        }
        int canSubmitArchive = Integer.parseInt(s);
        if (canSubmitArchive == 0 || canSubmitArchive == 1) {
            return canSubmitArchive;
        } else {
            throw new RuntimeException(message);
        }
    }

    private Integer checkAndGetDifficulty(String s) {
        String message = "[" + proText + "]附近解析[难度]出错,必须是[1-5]的数字，请检查docx文件，并且确认是否已把最新文件导出为html";
        if (!s.trim().matches("\\d+")) {
            throw new RuntimeException(message);
        }
        int difficulty = Integer.parseInt(s);
        if (difficulty > 5 || difficulty < 1) {
            throw new RuntimeException(message);
        }
        return difficulty;
    }

    private Double checkAndGetPoint(String s) {
        if (!s.trim().matches("[0-9]*\\.?[0-9]+")) {
            throw new RuntimeException("[" + proText + "]附近[分值]必须是数字，请检查docx文件，并且确认是否已把最新文件导出为html");
        }
        double point = Double.parseDouble(s);
        if (point > pointSum) {
            throw new RuntimeException("[" + proText + "]附近[分值]范围不可超过[" + pointSum + "]，请检查docx文件，并且确认是否已把最新文件导出为html");
        }
        return point;
    }


    private String getPracticeQuestionName(String labQuestionName, String practiceQuestionNumber) {
        return labQuestionName + "-" + practiceQuestionNumber;
    }

    /**
     * 解析练习题，仅仅解析出练习题的题内名称和remark
     */
    private PracticeQuestionDto parsePracticeQuestionNumberAndRemark(Element tableElement, String labQuestionName) {
        PracticeQuestionDto practiceQuestionDto = new PracticeQuestionDto();
        Elements trList = tableElement.select("tr");
        //编号
        String number = trList.get(0).select("td").get(1).text();
        practiceQuestionDto.setName(getPracticeQuestionName(labQuestionName, number));
        practiceQuestionDto.setRemark(trList.get(1).select("td").get(1).text());
        return practiceQuestionDto;
    }


}





