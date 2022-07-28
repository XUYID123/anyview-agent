package com.anyview.scheme.service.excel.labquestion;

import com.anyview.constants.FileEnum;
import com.anyview.constants.QuestionEnum;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import javafx.scene.LightBase;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.zwobble.mammoth.DocumentConverter;
import org.zwobble.mammoth.Result;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.anyview.scheme.provider.BeanProvider.*;

/**
 * 转换工具2
 * 先转换为html
 * 然后分配到beforeClass,onClass,afterClass
 * 然后添加练习
 * @author fzw
 * @date 2022-06-17 19:58
 */
@Slf4j
public class LabWordFileUtil {
    /** 图片名称 */
    private final String imageName = "实验题图片.jpg";
    /** 实验题中练习题总分 */
    private final Integer pointSum = 100;
    /** 记录解析到的练习题的order */
    private Integer practiceQuestionOrder = 1;
    private LabQuestionDto labQuestionDto;
    /** 检验练习题编号是否重复 */
    private Set<String> practiceQuestionNumberSet = new HashSet<>();
    /** 记录上下文 */
    private String proText;

    /** 解析word 并添加到labQuestion中*/
    public static void parse(InputStream inputStream, LabQuestionDto labQuestionDto) {
        new LabWordFileUtil().parseWord(inputStream,labQuestionDto);
    }

    /** 解析实验题中的beforeClass，onClass,afterClass的练习题*/
    public static void parseWorks(LabQuestionDto labQuestionDto) {
        LabWordFileUtil labWordFileUtil = new LabWordFileUtil();
        labWordFileUtil.labQuestionDto = labQuestionDto;
        labWordFileUtil.parsePracticeQuestions();
    }

    /** 取代实验题中beforeClass，onClass,afterClass中练习题变为标签 */
    public static void practiceQuestionLabelReplace(LabQuestionDto labQuestionDto) {
        LabWordFileUtil labWordFileUtil = new LabWordFileUtil();
        labQuestionDto.setBeforeClass(labWordFileUtil.practiceQuestionLabelReplace(labQuestionDto.getBeforeClass(),
                labQuestionDto.getName(),labQuestionDto.getId()));
        labQuestionDto.setOnClass(labWordFileUtil.practiceQuestionLabelReplace(labQuestionDto.getOnClass(),
                labQuestionDto.getName(),labQuestionDto.getId()));
        labQuestionDto.setAfterClass(labWordFileUtil.practiceQuestionLabelReplace(labQuestionDto.getAfterClass(),
                labQuestionDto.getName(),labQuestionDto.getId()));

    }

    public String practiceQuestionLabelReplace(String html, String labQuestionName,Long labQuestionId) {
        //解析只有一个格子的表格,获取练习题
        String regex = "<h3>(((?!<h3>).)*)</h3><table>(((?!<table>).)*)</table>";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(html);
        //遍历所有进行解析
        while (matcher.find()) {
            PracticeQuestionDto practiceQuestionDto = parsePracticeQuestionNumber(matcher.group(),labQuestionName);
            //获取练习题id
            Long practiceQuestionId = practiceQuestionDao.findIdByNameAndLabQuestionId(practiceQuestionDto.getName(),labQuestionId);
            if (Objects.nonNull(practiceQuestionId)) {
                //添加标签
                html = matcher.replaceFirst("<button class = \"practice_question_button\"  id = \"p_"+practiceQuestionId +"\">" + practiceQuestionDto.getRemark() + "</button>");
                matcher = pattern.matcher(html);
            }
        }
        return html;
    }

    private void parseWord(InputStream inputStream, LabQuestionDto labQuestionDto) {
        DocumentConverter converter = new DocumentConverter()
                .imageConverter(image -> {
                    String src = fileService.saveFile(image.getInputStream(),imageName);
                    Map<String, String> attributes = new HashMap<>();
                    attributes.put("src", src);
                    return attributes;
                });
        try{
            Result<String> result = converter.convertToHtml(inputStream);
            String html = result.getValue();
            //解析html
            parseHtml(html,labQuestionDto);
        }catch (Exception e) {
            log.warn("解析实验题["+labQuestionDto.getName()+"]word文件异常",e);
            throw new RuntimeException("解析实验题["+labQuestionDto.getName()+"]word文件异常:"+e.getMessage());
        }finally {
            try {
                inputStream.close();
            } catch (IOException e) {
                log.warn("worn",e);
            }
        }
    }

    private void parseHtml(String html, LabQuestionDto labQuestionDto) {
        this.labQuestionDto = labQuestionDto;
        //解析出beforeClass,onClass,afterClass
        parseH1(html);
        //解析练习题
        parsePracticeQuestions();
    }

    /** 解析html中的所有h1，分配到beforeClass,onClass,afterClass*/
    private void parseH1(String html) {
        //解析一个h1到下一个h1
        String regex = "<h1>(((?!<h1>).)*)</h1>(((?!<h1>).)*)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(html);
        String headRegex = "<h1>(((?!<h1>).)*)</h1>";
        while (matcher.find()) {
            String title = matcher.group(1).trim();
            if ("课前预习".equals(title)) {
                //添加到beforeClass
                labQuestionDto.setBeforeClass(matcher.group().replaceAll(headRegex,""));
            }
            if ("课堂学习".equals(title)) {
                labQuestionDto.setOnClass(matcher.group().replaceAll(headRegex,""));
            }
            if ("课后复习".equals(title)) {
                labQuestionDto.setAfterClass(matcher.group().replaceAll(headRegex,""));
            }
            if ("实验目的".equals(title)) {
                labQuestionDto.setSubject(matcher.group().replaceAll(headRegex,""));
            }
        }
    }

    private void parsePracticeQuestions() {
        labQuestionDto.setPracticeQuestions(new ArrayList<>());
        parsePracticeQuestions(labQuestionDto.getBeforeClass(),1);
        parsePracticeQuestions(labQuestionDto.getOnClass(),2);
        parsePracticeQuestions(labQuestionDto.getAfterClass(),3);
        //检验选择题分数是否合法
        float sum = 0F;
        for (PracticeQuestionDto practiceQuestionDto : labQuestionDto.getPracticeQuestions()) {
            sum += practiceQuestionDto.getPoint() * 100;
        }
        if (sum != pointSum * 100F) {
            throw new RuntimeException("练习题分值之和不为["+pointSum+"]");
        }
    }
    /** 解析练习题*/
    private void parsePracticeQuestions(String html,Integer flag)  {
        //解析只有一个格子的表格,获取练习题
        String regex = "<h3>(((?!<h3>).)*)</h3><table>(((?!<table>).)*)</table>";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(html);
        //遍历所有进行解析
        while (matcher.find()) {
            proText = matcher.group(1);
            PracticeQuestionDto practiceQuestion;
            //解析练习题
            practiceQuestion = parsePracticeQuestion(matcher.group(),flag);
            practiceQuestion.setOrder(practiceQuestionOrder);
            practiceQuestionOrder++;

//            try {
//                insertInLabQuestion(practiceQuestion,labQuestionDto,questionBank,schoolIds);
//            } catch (Exception e) {
//                throw new RuntimeException("[" + proText + "]中" + e.getMessage());
//            }
            labQuestionDto.getPracticeQuestions().add(practiceQuestion);
//            //添加标签
//            html = matcher.replaceFirst("<button id = p_"+practiceQuestion.getId()+">" + practiceQuestion.getRemark() + "</button>");
//            matcher = pattern.matcher(html);
        }
    }


    /** 解析练习题
     * \ 题目编号  \   \
     * \ 题目名称  \   \
     * \ 题型      \   \
     * \ 上传附件  \   \
     * \ 分值      \   \
     * \ 题干      \   \
     * \  选择题或填空题答案\  \
     */
    private PracticeQuestionDto parsePracticeQuestion(String html,Integer flag) {
        PracticeQuestionDto practiceQuestion = new PracticeQuestionDto();
        Document doc = Jsoup.parse(html);
        Elements trList = doc.select("tr");
        //编号
        String number = trList.get(0).select("td").get(0).text();
        String beforeClassNumberRegex = "^YX(0[1-9]|[1-9][0-9])$";
        String onClassNumberRegex = "^KT(0[1-9]|[1-9][0-9])$";
        String afterClassNumberRegex = "^FX(0[1-9]|[1-9][0-9])$";
        switch (flag) {
            case 1:
                if (!number.matches(beforeClassNumberRegex)) {
                    throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，课前预习题编号格式:[YX01-YX99]");
                }
                break;
            case 2:
                if (!number.matches(onClassNumberRegex)) {
                    throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，课前预习题编号格式:[KT01-KT99]");
                }
                break;
            case 3:
                if (!number.matches(afterClassNumberRegex)) {
                    throw new RuntimeException("[" + proText + "]附近解析[练习题编号]出错，课前预习题编号格式:[FX01-FX99]");
                }
                break;
            default:
                throw new RuntimeException("系统错误");
        }
        if (practiceQuestionNumberSet.contains(number)) {
            throw new RuntimeException("[" + proText + "]附近解析[练习题编号]["+ number +"]重复");
        }
        practiceQuestionNumberSet.add(number);
        practiceQuestion.setName(getPracticeQuestionName(labQuestionDto.getName(),number));
        //添加remark
        practiceQuestion.setRemark(trList.get(0).select("td").get(1).text());
        //类型
        Integer type = Integer.parseInt(trList.get(1).select("td").get(1).text());
        for (QuestionEnum.practiceQuestionTypeEnum typeEnum : QuestionEnum.practiceQuestionTypeEnum.values()) {
            if (typeEnum.getValue().equals(type)) {
                practiceQuestion.setType(type);
                break;
            }
        }
        if (Objects.isNull(practiceQuestion.getType())) {
            throw new RuntimeException("[" + proText + "]附近解析[题目类型]出错");
        }
        //是否上传附件
        int canSubmitArchive = Integer.parseInt(trList.get(3).select("td").get(1).text());
        if (canSubmitArchive==0 || canSubmitArchive == 1) {
            practiceQuestion.setCanSubmitArchive(canSubmitArchive);
        } else {
            throw new RuntimeException("[" + proText + "]附近解析[上传附件]出错");
        }
        //分值
        double point =  Double.parseDouble(trList.get(4).select("td").get(1).text());
        if (point > pointSum) {
            throw new RuntimeException("[" + proText + "]附近[分值]范围不可超过[" + pointSum +"]");
        }
        practiceQuestion.setPoint(point);
        //题干
        practiceQuestion.setQuestionStem(trList.get(5).select("td").get(1).html());
        //选择题选项
        if (practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())
                || practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue())) {
            int index = 6;
            //解析选择题
            List<OptionSelect> optionSelects = new ArrayList<>();
            List<Boolean> optionSolution = new ArrayList<>();
            int order = 0;
            while (index < trList.size()) {
                OptionSelect optionSelect = parseOptionSelect(trList.get(index).select("td").get(1));
                //检验是否是正确选项
                if ("√".equals(trList.get(index).select("td").get(0).text().trim())) {
                    optionSolution.add(true);
                } else{
                    optionSolution.add(false);
                }
                optionSelect.setOrder(order);
                optionSelects.add(optionSelect);
                order++;
                index++;
            }
            practiceQuestion.setOptionSolution(optionSolution);
            practiceQuestion.setOptionSelects(optionSelects);
        } else {
            //解析填空题答案
            practiceQuestion.setSolutionContent(trList.get(6).select("td").get(1).html());
        }
        return practiceQuestion;
    }

    private String getPracticeQuestionName(String labQuestionName, String practiceQuestionNumber) {
        return labQuestionName + "-" + practiceQuestionNumber;
    }

    /** 解析练习题，仅仅解析出练习题的题内名称和remark */
    private PracticeQuestionDto parsePracticeQuestionNumber(String practiceQuestionHtml,String labQuestionName) {
        PracticeQuestionDto practiceQuestionDto = new PracticeQuestionDto();
        Document doc = Jsoup.parse(practiceQuestionHtml);
        Elements trList = doc.select("tr");
        //编号
        String number = trList.get(0).select("td").get(0).text();
        practiceQuestionDto.setName(getPracticeQuestionName(labQuestionName,number));
        practiceQuestionDto.setRemark(trList.get(0).select("td").get(1).text());
        return practiceQuestionDto;
    }

    /** 解析一个选项 */
    private OptionSelect parseOptionSelect(Element element) {
        Elements elements = element.children();
        OptionSelect optionSelect = new OptionSelect();
        //遍历解析
        List<ContentPart> contentParts = new ArrayList<>();
        for (Element e : elements) {
            ContentPart contentPart = new ContentPart();
            if ("p".equals(e.tagName())) {
                contentPart.setType(FileEnum.contentKind.STRING.getValue());
                contentPart.setValue(e.text()+ "\n");
                contentParts.add(contentPart );
            } else if ("img".equals(e.tagName())) {
                contentPart.setType(FileEnum.contentKind.PICTURE.getValue());
                contentPart.setValue(e.attr("src"));
                contentParts.add(contentPart);
            } else {
                //普通文本
                contentPart.setType(FileEnum.contentKind.STRING.getValue());
                contentPart.setValue(e.text());
                contentParts.add(contentPart);
            }
        }
        optionSelect.setContent(contentParts);
        return optionSelect;
    }





}





