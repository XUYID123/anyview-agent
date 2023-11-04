package com.anyview.scheme.service.excel.coursedesignquestion;

import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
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
 * @author hxj
 * @date 2023-10-23
 */
@Slf4j
public class CourseDesignQuestionHtmlFileUtil {

    private CourseDesignQuestionDto courseDesignQuestionDto;
    /**
     * 记录上下文
     */
    private String proText;
    /**
     * subject,beforeClass等的elements集合
     */
    private List<Elements> workElementsList;

    public CourseDesignQuestionHtmlFileUtil(CourseDesignQuestionDto courseDesignQuestionDto) {
        this.courseDesignQuestionDto = courseDesignQuestionDto;
        this.workElementsList = new ArrayList<>();
        addHtmlToWorkElements(courseDesignQuestionDto.getSubject());
        addHtmlToWorkElements(courseDesignQuestionDto.getBeforeClass());
        addHtmlToWorkElements(courseDesignQuestionDto.getOnClass());
        addHtmlToWorkElements(courseDesignQuestionDto.getAfterClass());
    }

    public CourseDesignQuestionHtmlFileUtil() {

    }

    /**
     * 解析html 并添加到labQuestion中
     */
    public static void parse(List<ZipEntry> zipEntries, ZipFile zipFile, CourseDesignQuestionDto courseDesignQuestionDto) throws IOException {
        CourseDesignQuestionHtmlFileUtil labHtmlFileUtil = new CourseDesignQuestionHtmlFileUtil();
        //解析出subject,beforeClass，onClass,afterClass到labQuestion中
        List<Elements> elements = parseWorksStringFromZipEntries(zipEntries, zipFile, courseDesignQuestionDto);
        labHtmlFileUtil.courseDesignQuestionDto = courseDesignQuestionDto;
        labHtmlFileUtil.workElementsList = elements;
        // 暂时不用解析练习题
    }


    private static List<Elements> parseWorksStringFromZipEntries(List<ZipEntry> zipEntries, ZipFile zipFile, CourseDesignQuestionDto courseDesignQuestionDto) throws IOException {
        //文件过滤
        ZipEntry htmlZipEntry = filterHtmlFile(zipEntries, courseDesignQuestionDto.getName());
        if (Objects.isNull(htmlZipEntry)) {
            throw new RuntimeException("[" + courseDesignQuestionDto.getName() + "]文件中不含[Quiz_" + courseDesignQuestionDto.getName() + ".html]文件,或者文件位置不对");
        }
        Map<String, ZipEntry> imgZipEntryMap = filterImgFile(zipEntries, courseDesignQuestionDto.getName());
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
        return parseH1(doc, courseDesignQuestionDto);
    }

    /**
     * 解析html中的所有h1，分配到beforeClass,onClass,afterClass,
     * 返回解析出的subject,beforeClass,onClass,afterClass的elements
     */
    private static List<Elements> parseH1(Document doc, CourseDesignQuestionDto courseDesignQuestionDto) {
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
                if (courseDesignQuestionDto.getType() == 1) {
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
        courseDesignQuestionDto.setSubject(workElementsList.get(0).toString());
        courseDesignQuestionDto.setBeforeClass(workElementsList.get(1).toString());
        courseDesignQuestionDto.setOnClass(workElementsList.get(2).toString());
        courseDesignQuestionDto.setAfterClass(workElementsList.get(3).toString());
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





