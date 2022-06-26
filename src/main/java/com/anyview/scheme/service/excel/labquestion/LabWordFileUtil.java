package com.anyview.scheme.service.excel.labquestion;

import com.anyview.constants.FileEnum;
import com.anyview.constants.QuestionEnum;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.model.dto.PracticeQuestionDto;
import com.anyview.scheme.util.StringUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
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

    /** 解析word文档，并添加到labQuestion中 */
    public void parseWord(InputStream inputStream, LabQuestionDto labQuestionDto, QuestionBank questionBank,List<Long> schoolIds) {
        this.labQuestionDto = labQuestionDto;
        this.questionBank = questionBank;
        this.schoolIds = schoolIds;
        DocumentConverter converter = new DocumentConverter()
                .imageConverter(image -> {
                    String src = fileService.saveFile(image.getInputStream(),"实验题文件");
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
            beforeClassStr = parsePracticeQuestions(beforeClassStr);
            onClassStr = parsePracticeQuestions(onClassStr);
            afterClassStr = parsePracticeQuestions(afterClassStr);
            subjectStr = parsePracticeQuestions(subjectStr);
            //添加到labQuestionDto
            labQuestionDto.setSubject(subjectStr);
            labQuestionDto.setBeforeClass(beforeClassStr);
            labQuestionDto.setOnClass(onClassStr);
            labQuestionDto.setAfterClass(afterClassStr);
        }catch (Exception e) {
            log.warn("解析实验题["+labQuestionDto.getName()+"]word文件异常",e);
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
            if ("课前预习".equals(matcher.group(1))) {
                //添加到beforeClass
                beforeClassStr = matcher.group().replaceAll(headRagex,"");
            }
            if ("课堂学习".equals(matcher.group(1))) {
                onClassStr = matcher.group().replaceAll(headRagex,"");
            }
            if ("课后复习".equals(matcher.group(1))) {
                afterClassStr = matcher.group().replaceAll(headRagex,"");
            }
            if ("实验目的".equals(matcher.group(1))) {
                subjectStr = matcher.group().replaceAll(headRagex,"");
            }
        }
    }

    /** 解析练习题<table><tr><td>*/
    private String parsePracticeQuestions(String html) throws JsonProcessingException {
        //解析只有一个格子的表格,获取练习题
        String regex = "<table><tr><td>(<p>((?!<table>).)*：【(解答题|单选题|多选题)】</p>(((?!<table>).)*))</td></tr></table>";
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(html);
        //遍历所有进行解析
        while (matcher.find()) {
            PracticeQuestionDto practiceQuestion;
            //解析练习题
            practiceQuestion = parsePracticeQuestion(matcher.group(1));
            insertInLabQuestion(practiceQuestion,labQuestionDto,questionBank,schoolIds);
            //添加标签
            html = matcher.replaceFirst("<div id = p_"+practiceQuestion.getId()+">" + practiceQuestion.getRemark() + "</div>");
            matcher = pattern.matcher(html);
        }
        return html;
    }


    /** 解析练习题*/
    private PracticeQuestionDto parsePracticeQuestion(String html) {
        PracticeQuestionDto practiceQuestion = new PracticeQuestionDto();
        String typeRegex = "<p>(.*)：【(解答题|单选题|多选题)】 *</p>";
        Pattern pattern = Pattern.compile(typeRegex);
        Matcher matcher = pattern.matcher(html);
        //解析类型和名称，名称添加到subject上
        if (matcher.find()) {
            if ("解答题".equals(matcher.group(2))) {
                practiceQuestion.setType(QuestionEnum.practiceQuestionTypeEnum.FILL_THE_BLANKS.getValue());
            }
            if ("单选题".equals(matcher.group(2))) {
                practiceQuestion.setType(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue());
            }
            if ("多选题".equals(matcher.group(2))) {
                practiceQuestion.setType(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue());
            }
            practiceQuestion.setRemark(matcher.group(1));
            html = matcher.replaceAll("");
        } else {
            throw new RuntimeException("第"+practiceQuestionIndex+"道练习题格式错误");
        }
        //解析选项
        if (practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.SINGLE_CHOICE.getValue())
                || practiceQuestion.getType().equals(QuestionEnum.practiceQuestionTypeEnum.MULTIPLE_CHOICE.getValue())) {
            List<OptionSelect> optionSelects = new ArrayList<>();
            List<Boolean> optionSolution = new ArrayList<>();
            String optionRegex = "<li>(((?!<li>|√).)*) *√? *</li>";
            pattern = Pattern.compile(optionRegex);
            matcher = pattern.matcher(html);
            int i = 0;
            while (matcher.find()) {
                OptionSelect optionSelect = parseOptionSelect(matcher.group(1));
                //检验是否是选项
                if (Pattern.matches(".*√ *</li>",matcher.group())) {
                    optionSolution.add(true);
                } else{
                    optionSolution.add(false);
                }
                optionSelect.setOrder(i);
                optionSelects.add(optionSelect);
                i++;
            }
            if (i < 2) {
                throw new RuntimeException("选项不足");
            }
            practiceQuestion.setOptionSolution(optionSolution);
            practiceQuestion.setOptionSelects(optionSelects);
        }
        html = html.replaceFirst("<ul>.*</ul>","");

        //解析答案
        String solutionRegex = "<p> *【答案】(.*)</p>";
        pattern = Pattern.compile(solutionRegex);
        matcher = pattern.matcher(html);
        if (matcher.find()) {
            //添加答案
            practiceQuestion.setSolutionContent(matcher.group(1));
            html = matcher.replaceAll("");
        }

        //最后添加内容
        practiceQuestion.setQuestionStem(html);

        practiceQuestionIndex++;
        return practiceQuestion;
    }

    /** 解析一个选项 */
    private OptionSelect parseOptionSelect(String html) {
        OptionSelect optionSelect = new OptionSelect();
        String indexRegex = "（ *([a-zA-Z]) *）";
        String pRegex = "<p>(((?!<p>).)*)</p>";
        String imgRegex = "<img.*src=\"(.*)\".*/>";
        String contentPartRegex = "(（ *[a-zA-Z] *）)|(<p>((?!<p>).)*</p>)|(<img((?!<img>).)*/>)";
        //分割
        List<String> contentPartStrs = StringUtil.keepLabelSplit(html,contentPartRegex);
        List<ContentPart> contentParts = new ArrayList<>();
        //遍历解析
        for (String contentPartString : contentPartStrs) {
            //检验是否是图片
            Matcher pictureMatcher = Pattern.compile(imgRegex).matcher(contentPartString);
            //检验是是否是索引
            Matcher indexMatcher = Pattern.compile(indexRegex).matcher(contentPartString);
            //检验是否是段落
            Matcher pMatcher = Pattern.compile(pRegex).matcher(contentPartString);
            ContentPart contentPart = new ContentPart();
            if (indexMatcher.find()) {
                //索引
                String index = indexMatcher.group(1);
                contentPart.setType(FileEnum.contentKind.STRING.getValue());
                contentPart.setValue(index);
                optionSelect.setIndex(Collections.singletonList(contentPart));
            } else if (pMatcher.find()) {
                //段落
                String content = pMatcher.group(1) + "\n";
                contentPart.setType(FileEnum.contentKind.STRING.getValue());
                contentPart.setValue(content);
                contentParts.add(contentPart);
            } else if (pictureMatcher.find()) {
                //图片
                String url = pictureMatcher.group(1);
                contentPart.setType(FileEnum.contentKind.PICTURE.getValue());
                contentPart.setValue(url);
                contentParts.add(contentPart);
            } else {
                //普通文本
                contentPart.setType(FileEnum.contentKind.STRING.getValue());
                contentPart.setValue(contentPartString);
                contentParts.add(contentPart);
            }
        }
        optionSelect.setContent(contentParts);
        return optionSelect;
    }

    private void insertInLabQuestion(PracticeQuestionDto practiceQuestionDto, LabQuestionDto labQuestion, QuestionBank questionBank,List<Long> schoolIds) throws JsonProcessingException {
        //生成名称
        int lastNum = getLabPracticeQuestionLastNum(labQuestion.getName());
        practiceQuestionDto.setName(labQuestion.getName() + "P"+ String.format("%04d", lastNum+1));
        //添加必要信息
        practiceQuestionDto.setBankId(questionBank.getId());
        practiceQuestionDto.setChapter(labQuestion.getChapter());
        practiceQuestionDto.setDifficulty(labQuestion.getDifficulty());
        practiceQuestionDto.setPublicLevel(questionBank.getPublicLevel());
        practiceQuestionDto.setSpecificSchoolIds(schoolIds);
        //添加练习题
        practiceQuestionService.updateOrInsert(practiceQuestionDto);
    }




    private int getLabPracticeQuestionLastNum(String labQuestionName) {
        List<String> names = practiceQuestionDao.findNames(labQuestionName+"P");
        if (names.size() == 0 ){
            return 0;
        }
        int max = 0;
        for (String name : names) {
            int index = name.lastIndexOf(labQuestionName + "P") + labQuestionName.length() + 1;
            int num = Integer.parseInt(name.substring(index+1));
            if (num > max) {
                max = num;
            }
        }
        return max;
    }
}





