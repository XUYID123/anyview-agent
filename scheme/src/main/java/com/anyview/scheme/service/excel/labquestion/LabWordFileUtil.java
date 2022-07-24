package com.anyview.scheme.service.excel.labquestion;

import com.anyview.constants.FileEnum;
import com.anyview.constants.QuestionEnum;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.fasterxml.jackson.core.JsonProcessingException;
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

    private String beforeClassStr;
    private String afterClassStr;
    private String onClassStr;
    private String subjectStr;
    /** 记录解析到的练习题数目 */
    private Integer practiceQuestionIndex = 1;
    private LabQuestionDto labQuestionDto;
    private QuestionBank questionBank;
    private List<Long> schoolIds;
    /** 记录上下文 */
    private String proText;

    public static void parse(InputStream inputStream, LabQuestionDto labQuestionDto, QuestionBank questionBank,List<Long> schoolIds) {
        new LabWordFileUtil().parseWord(inputStream,labQuestionDto,questionBank,schoolIds);
    }

    /** 解析word文档，并添加到labQuestion中 */
    private void parseWord(InputStream inputStream, LabQuestionDto labQuestionDto, QuestionBank questionBank,List<Long> schoolIds) {
        this.labQuestionDto = labQuestionDto;
        this.questionBank = questionBank;
        this.schoolIds = schoolIds;
        DocumentConverter converter = new DocumentConverter()
                .imageConverter(image -> {
                    String src = fileService.saveFile(image.getInputStream(),"实验题文件.jpg");
                    Map<String, String> attributes = new HashMap<>();
                    attributes.put("src", src);
                    return attributes;
                });
        try{
            Result<String> result = converter.convertToHtml(inputStream);
            //解析出html
            String html = result.getValue();
            //解析h1
            parseH1(html);
            //解析练习题
            labQuestionDto.setPracticeQuestions(new ArrayList<>());
            beforeClassStr = parsePracticeQuestions(beforeClassStr);
            onClassStr = parsePracticeQuestions(onClassStr);
            afterClassStr = parsePracticeQuestions(afterClassStr);
            labQuestionDto.setSubject(subjectStr);
            labQuestionDto.setBeforeClass(beforeClassStr);
            labQuestionDto.setOnClass(onClassStr);
            labQuestionDto.setAfterClass(afterClassStr);
            //检验选择题分数是否合法
            float sum = 0F;
            for (PracticeQuestionDto practiceQuestionDto : labQuestionDto.getPracticeQuestions()) {
                sum += practiceQuestionDto.getPoint() * 100;
            }
            if (sum != 10000F) {
                throw new RuntimeException("练习题分值之和不为100");
            }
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

    /** 解析html中的所有h1，分配到beforeClass,onClass,afterClass*/
    private void parseH1(String html) {
        //解析一个h1到下一个h1
        String regex = "<h1>(((?!<h1>).)*)</h1>(((?!<h1>).)*)";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(html);
        String headRagex = "<h1>(((?!<h1>).)*)</h1>";
        while (matcher.find()) {
            if ("课前预习".equals(matcher.group(1).trim())) {
                //添加到beforeClass
                beforeClassStr = matcher.group().replaceAll(headRagex,"");
            }
            if ("课堂学习".equals(matcher.group(1).trim())) {
                onClassStr = matcher.group().replaceAll(headRagex,"");
            }
            if ("课后复习".equals(matcher.group(1).trim())) {
                afterClassStr = matcher.group().replaceAll(headRagex,"");
            }
            if ("实验目的".equals(matcher.group(1).trim())) {
                subjectStr = matcher.group().replaceAll(headRagex,"");
            }
        }
    }

    /** 解析练习题<table><tr><td>*/
    private String parsePracticeQuestions(String html)  {
        //解析只有一个格子的表格,获取练习题
        String regex = "<h3>(((?!<h3>).)*)</h3><table>(((?!<table>).)*)</table>";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(html);
        //遍历所有进行解析
        while (matcher.find()) {
            proText = matcher.group(1);
            PracticeQuestionDto practiceQuestion;
            //解析练习题
            practiceQuestion = parsePracticeQuestion(matcher.group().replaceAll("<h3>(((?!<h3>).)*)</h3>",""));
            try {
                insertInLabQuestion(practiceQuestion,labQuestionDto,questionBank,schoolIds);
            } catch (Exception e) {
                throw new RuntimeException("[" + proText + "]中" + e.getMessage());
            }
            labQuestionDto.getPracticeQuestions().add(practiceQuestion);
            //添加标签
            html = matcher.replaceFirst("<button id = p_"+practiceQuestion.getId()+">" + practiceQuestion.getRemark() + "</button>");
            matcher = pattern.matcher(html);
        }
        return html;
    }


    /** 解析练习题
     * \ 题目名称  \   \
     * \ 题型      \   \
     * \ 上传附件  \   \
     * \ 分值      \   \
     * \ 题干      \   \
     * \  选择题或填空题答案\  \
     */
    private PracticeQuestionDto parsePracticeQuestion(String html) {
        PracticeQuestionDto practiceQuestion = new PracticeQuestionDto();
        Document doc = Jsoup.parse(html);
        Elements trList = doc.select("tr");
        //添加名称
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
        int canSubmitArchive = Integer.parseInt(trList.get(2).select("td").get(1).text());
        if (canSubmitArchive==0 || canSubmitArchive == 1) {
            practiceQuestion.setCanSubmitArchive(canSubmitArchive);
        } else {
            throw new RuntimeException("[" + proText + "]附近解析[上传附件]出错");
        }
        //分值
        double point =  Double.parseDouble(trList.get(3).select("td").get(1).text());
        if (point > 100) {
            throw new RuntimeException("[" + proText + "]附近[分值]范围不可超过100");
        }
        practiceQuestion.setPoint(point);
        //题干
        practiceQuestion.setQuestionStem(trList.get(4).select("td").get(1).html());
        //选择题选项
        if (practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())
                || practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue())) {
            int index = 5;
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
            practiceQuestion.setSolutionContent(trList.get(5).select("td").get(1).html());
        }
        return practiceQuestion;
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

    private void insertInLabQuestion(PracticeQuestionDto practiceQuestionDto, LabQuestionDto labQuestion, QuestionBank questionBank,List<Long> schoolIds) throws JsonProcessingException {
        //生成名称
        String practiceQuestionName = labQuestion.getName()+ "_" + String.format("%04d",practiceQuestionIndex);
        practiceQuestionIndex++;
        practiceQuestionDto.setName(practiceQuestionName);
        //添加必要信息
        practiceQuestionDto.setBankId(questionBank.getId());
        practiceQuestionDto.setChapter(labQuestion.getChapter());
        practiceQuestionDto.setDifficulty(labQuestion.getDifficulty());
        practiceQuestionDto.setPublicLevel(questionBank.getPublicLevel());
        practiceQuestionDto.setSpecificSchoolIds(schoolIds);
        //添加练习题
        practiceQuestionService.updateOrInsert(practiceQuestionDto);

    }





}





