package com.anyview.scheme.service.excel.codequestion;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.alibaba.excel.read.metadata.ReadSheet;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Question;
import com.anyview.scheme.service.excel.codequestion.processor.FileAndXmlProcessorUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.util.*;

/**
 * @author dada
 * @date 2020/11/7-10:43
 * @descrption 以easyExcel做主要api, 以stream api为辅助
 * easyExcel是以每行为单位获取值
 * 若可以直接映射对象就配置映射对象类
 * 若不可以直接映射对象则分开两种情况：
 * 1.不需要在乎其所处列，则用List<Map<Integer, String>>数据结构
 * 2.需要在乎其所处列，则用Map<Integer,Map<Integer, String>>数据结构 （Map<行索引,Map<列索引, String>>）
 * 注：easyExcel会从非空行获取数据而非空行之前的数据不会任何迹象知道（除非用2方式）
 * 而非空行中的空列则不会跳过，空列设定为null
 * 而后根据stream api进行过滤和遍历获取并进行值的可行性判断
 */
@Slf4j
public class CodeQuestionExcelAnalyseUtil {

    /**
     * 设置前置提示，标注当前所处章节
     */
    private String tip = "";

    private final String SUBJECT_SHEET_NAME = "subject";

    private final String HEAD_SHEET_NAME = "head";

    private final String ATTRS_SHEET_NAME = "attrs";

    private final String KNOWLEDGE_POINTS_SHEET_NAME = "knowledgepoints";

    private final String QUESTION_NAME_ATTR_NAME = "题目编号";

    private final String QUESTION_REMARK_ATTR_NAME = "题目简介";

    private final String QUESTION_CHAPTER_ATTR_NAME = "章";

    private final String QUESTION_TYPE_ATTR_NAME = "题型";

    private final String QUESTION_DIFFICULTY_ATTR_NAME = "难度";

    private final String QUESTION_LANGUAGE_ATTR_NAME = "编程语言";

    private final String QUESTION_IS_RECURSION = "是否递归";

    private final int MAX_OF_CHAPTER = 19;

    private final int MIN_OF_CHAPTER = 0;

    private final int MAX_OF_DIFFICULTY = 5;

    private final int MIN_OF_DIFFICULTY = 1;

    // 暂时废弃
    private final int MAX_OF_TYPE = 4;

    private final int MIN_OF_TYPE = 0;


    private final List<Map<Integer, String>> attrs;
    private final List<KnowledgePoint> knowledgePoints;
    private final Map<Integer, Map<Integer, String>> subject;
    private final Map<Integer, Map<Integer, String>> head;
    private final Question question;

    private CodeQuestionExcelAnalyseUtil() {
        question = new Question();
        attrs = new LinkedList<>();
        knowledgePoints = new LinkedList<>();
        subject = new HashMap<>(2);
        head = new HashMap<>(2);
    }

    /**
     * excel文件解析主要函数
     *
     * @param is                 excel文件输入流
     * @param questionFolderName 题目文件名称
     * @return 解析生成的题目内容
     */
    public static Question invoke(InputStream is, String questionFolderName) throws RuntimeException {
        return new CodeQuestionExcelAnalyseUtil().getQuestionFromExcel(is, questionFolderName);
    }

    public static Question invoke(InputStream is) {
        return new CodeQuestionExcelAnalyseUtil().getQuestionFromExcel(is);
    }

    private Question getQuestionFromExcel(InputStream is, String questionFolderName) {
        this.tip = "[" + questionFolderName + "]文件夹的";
        return getQuestionFromExcel(is);
    }

    private Question getQuestionFromExcel(InputStream is) {
        //------读取数据------
        readExcel(is);
        //------逻辑判断，获取值和设值------
        setQuestionAttrsWithOutChecking();
        checkAndSetQuestionChapter();
        checkAndSetQuestionDifficulty();
        checkAndSetQuestionLanguage();
        checkAndSetQuestionType();
        checkAndSetQuestionKnowledgePoints();
        checkAndSetQuestionIsRecursion();
        checkAndSetQuestionStuAnswer();
        return question;
    }

    /**
     * 从excel中读取数据
     *
     * @param is
     */
    private void readExcel(InputStream is) {
        ExcelReader excelReader = null;
        try {
            excelReader = EasyExcel.read(is).build();
            //读取
            excelReader.read(getReadSheetOfSubject(), getReadSheetOfHead(),
                    getReadSheetOfAttrs(), getReadSheetOfKnowledgePoints());
        } catch (ExcelAnalysisException e) {
            //捕捉映射到knowledgePoint类的数据不对应的异常
            log.warn("WARN", e);
            throw new RuntimeException(tip + "Attr.xls中knowledgePoint包含异常数据");
        } finally {
            //结束读取
            if (excelReader != null) {
                excelReader.finish();
            }
        }
    }

    private ReadSheet getReadSheetOfSubject() {
        return getReadSheetOfSubjectOrHead(subject, SUBJECT_SHEET_NAME);
    }

    private ReadSheet getReadSheetOfHead() {
        return getReadSheetOfSubjectOrHead(head, HEAD_SHEET_NAME);
    }

    /**
     * 从subject工作簿，或者head工作簿中获取readSheet对象
     */
    private ReadSheet getReadSheetOfSubjectOrHead(Map<Integer, Map<Integer, String>> workBook, String sheetName) {
        return EasyExcel.readSheet(sheetName).registerReadListener(new AnalysisEventListenerAdapter<Map<Integer, String>>() {
            @Override
            public void invoke(Map<Integer, String> integerStringMap, AnalysisContext analysisContext) {
                //将列索引存在map
                Integer nowRow = analysisContext.readRowHolder().getRowIndex();
                workBook.put(nowRow, integerStringMap);
            }
        }).headRowNumber(0).build();
        //headRowNumber(0)指的是没有列头读数据
    }

    /**
     * 从attr工作簿中获取readSheet对象
     */
    private ReadSheet getReadSheetOfAttrs() {
        return EasyExcel.readSheet(ATTRS_SHEET_NAME).
                registerReadListener(new AnalysisEventListenerAdapter<Map<Integer, String>>() {
                    @Override
                    public void invoke(Map<Integer, String> integerStringMap, AnalysisContext analysisContext) {
                        attrs.add(integerStringMap);
                    }
                }).build();
    }

    /**
     * 从knowledgePoints工作簿中获取readSheet对象
     */
    private ReadSheet getReadSheetOfKnowledgePoints() {
        return EasyExcel.readSheet(KNOWLEDGE_POINTS_SHEET_NAME).head(KnowledgePoint.class).
                registerReadListener(new AnalysisEventListenerAdapter<KnowledgePoint>() {
                    @Override
                    public void invoke(KnowledgePoint knowledgePoint, AnalysisContext analysisContext) {
                        knowledgePoints.add(knowledgePoint);
                    }
                }).build();
    }

    /**
     * 从head,subject,attrs,中获取不需要进行检验的数据并配置到question中
     */
    private void setQuestionAttrsWithOutChecking() {
        //设置题目
        question.setSubject(getSubjectOrHeadValue(subject, SUBJECT_SHEET_NAME));
        //设置题目名称
        question.setName(getAttrStringValue(QUESTION_NAME_ATTR_NAME, attrs));
        //设置题目简介
        question.setRemark(getAttrStringValue(QUESTION_REMARK_ATTR_NAME, attrs));
    }

    /**
     * Subject或head数据的获取
     *
     * @param rowIndexToMapOfColIndexToValue excel的行索引->(excel的列索引->单元格中的值)
     * @param sheetName
     * @return
     */
    private String getSubjectOrHeadValue(Map<Integer, Map<Integer, String>> rowIndexToMapOfColIndexToValue, String sheetName) {
        //若得到的map中没有任何值时为null
        Map<Integer, String> firstColumn = rowIndexToMapOfColIndexToValue.get(0);
        String value;
        if (firstColumn == null) {
            throw new RuntimeException(tip + "Attr.xls中" + sheetName + "不能为空");
        } else {
            //获取不到第一行第一列的值也为null
            //全为空格也判错
            value = firstColumn.get(0);
            if (isNullOrBlank(value)) {
                throw new RuntimeException(tip + "Attr.xls中" + sheetName + "不能为空");
            }
        }
        return value;
    }

    private void checkAndSetQuestionChapter() {
        //判断类型的合法性 类型的范围为1-19
        int questionChapter = getAttrIntegerValue(QUESTION_CHAPTER_ATTR_NAME, attrs);

        if (questionChapter > MAX_OF_CHAPTER || questionChapter < MIN_OF_CHAPTER) {
            throw new RuntimeException(getChapterErrorTip());
        }

        //根据属性名获取到对应的值
        question.setChapter(questionChapter);
    }

    private void checkAndSetQuestionType() {
        //判断类型的合法性 类型的范围为>0
        int questionType = getAttrIntegerValue(QUESTION_TYPE_ATTR_NAME, attrs);

        if (questionType < MIN_OF_TYPE) {
            throw new RuntimeException(getTypeErrorTip());
        }

        question.setType(questionType);
    }

    private void checkAndSetQuestionDifficulty() {
        //判断难度的合法性 类型的范围为1-5
        int questionDifficulty = getAttrIntegerValue(QUESTION_DIFFICULTY_ATTR_NAME, attrs);
        if (questionDifficulty > MAX_OF_DIFFICULTY || questionDifficulty < MIN_OF_DIFFICULTY) {
            throw new RuntimeException(getDifficultyErrorTip());
        }

        question.setDifficulty(questionDifficulty);
    }

    private void checkAndSetQuestionLanguage() {
        Integer language = getAttrIntegerValue(QUESTION_LANGUAGE_ATTR_NAME, attrs);
        FileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(language);

        question.setLanguage(language);
    }

    private void checkAndSetQuestionIsRecursion() {
        Integer isRecursion = getAttrIntegerValue(QUESTION_IS_RECURSION, attrs);
        if (isRecursion != 1 && isRecursion != 0) {
            throw new RuntimeException(getIsRecursionErrorTip());
        }
        question.setIsRecursion(isRecursion);
    }

    /**
     * 检查和设置学生答题模板
     * 注意，检查规则为，判断是否含有匹配
     * 还有只有python语言有这个模块，只有python要判断
     * ####AV_DisplayArea_BEGIN
     * ####AV_DisplayArea_END
     */
    private void checkAndSetQuestionStuAnswer() {
        //判断是何种语言
        Integer language = getAttrIntegerValue(QUESTION_LANGUAGE_ATTR_NAME, attrs);
        if (!language.equals(FileAndXmlProcessorUtil.XmlMaker.PYTHON_PROCESSOR.getLanguage())) {
            //设置学生答题模板
            question.setStuAnswer(getSubjectOrHeadValue(head, HEAD_SHEET_NAME));
        } else {
            checkHeadIsPythonType();
            question.setStuAnswer(getSubjectOrHeadValue(head, HEAD_SHEET_NAME));
        }

    }

    /**
     * 判断head的格式是否是python专有的格式
     */
    private void checkHeadIsPythonType() {
        String headValue = getSubjectOrHeadValue(head, HEAD_SHEET_NAME);
        int beginIndex = headValue.indexOf("####AV_DisplayArea_BEGIN");
        int endIndex = headValue.indexOf("####AV_DisplayArea_END");
        if (beginIndex == -1) {
            throw new RuntimeException(tip + "文件中的head内容中" + "不含有####AV_DisplayArea_BEGIN");
        }
        if (endIndex == -1) {
            throw new RuntimeException(tip + "文件中的head内容中" + "不含有####AV_DisplayArea_END");
        }
        //判断是否在一行的开头
        if (beginIndex != 0 && headValue.charAt(beginIndex - 1) != '\n') {
            throw new RuntimeException(tip + "文件中的head内容中" + "####AV_DisplayArea_BEGIN不在一行的开头");
        }
        if (headValue.charAt(endIndex - 1) != '\n') {
            throw new RuntimeException(tip + "文件中的head内容中" + "####AV_DisplayArea_END不在一行的开头");
        }
        //判断####AV_DisplayArea_BEGIN是否在不含有####AV_DisplayArea_END之前
        if (beginIndex >= endIndex) {
            throw new RuntimeException(tip + "文件中的head内容中" + "####AV_DisplayArea_END不应该在####AV_DisplayArea_BEGIN之前");
        }
    }

    private String getChapterErrorTip() {
        return getErrorTip(MIN_OF_CHAPTER, MAX_OF_CHAPTER, QUESTION_CHAPTER_ATTR_NAME);
    }

    private String getTypeErrorTip() {
        return getErrorTip(MIN_OF_TYPE, true, QUESTION_TYPE_ATTR_NAME);
    }

    private String getDifficultyErrorTip() {
        return getErrorTip(MIN_OF_DIFFICULTY, MAX_OF_DIFFICULTY, QUESTION_DIFFICULTY_ATTR_NAME);
    }

    private String getIsRecursionErrorTip() {
        return getErrorTip(0, 1, QUESTION_IS_RECURSION);
    }

    private String getErrorTip(int from, int to, String attrName) {
        return new StringBuilder()
                .append(tip)
                .append("Attr.xls名为attrs的sheet中的[")
                .append(attrName)
                .append("]必须在")
                .append(from)
                .append("~")
                .append(to)
                .toString();
    }

    private String getErrorTip(int num, boolean moreOrLess, String attrName) {
        // moreOrLess为true是大于，false是小于
        return new StringBuilder()
                .append(tip)
                .append("Attr.xls名为attrs的sheet中的[")
                .append(attrName)
                .append("]必须")
                .append(moreOrLess ? "大于" : "小于")
                .append(num)
                .toString();
    }

    /**
     * 获取到各属性名
     *
     * @throws RuntimeException
     */
    private String getAttrStringValue(String attrName, List<Map<Integer, String>> colIndexToValue) {
        Optional<Map<Integer, String>> targetMap = colIndexToValue.stream().
                filter(integerStringMap -> attrName.equals(integerStringMap.get(0))).findFirst();
        if (!targetMap.isPresent() || isNullOrBlank(targetMap.get().get(1))) {
            throw new RuntimeException(tip + "Attr.xls中名为attrs的sheet找不到属性'" + attrName + "'或该属性内容为空");
        }

        return targetMap.get().get(1);

    }

    /**
     * 获取整型数据
     *
     * @throws RuntimeException
     */
    private Integer getAttrIntegerValue(String attrName, List<Map<Integer, String>> colIndexToValue) {
        try {
            return Integer.valueOf(getAttrStringValue(attrName, colIndexToValue));
        } catch (NumberFormatException e) {
            throw new RuntimeException(tip + "Attr.xls中名为attrs中'" + attrName + "'为数据异常");
        }
    }

    /**
     * 判空
     */
    private boolean isNullOrBlank(String s) {
        return StringUtils.isEmpty(s) || StringUtils.isEmpty(s.trim());
    }

    private void checkAndSetQuestionKnowledgePoints() {
        //用来判重
        HashMap<String, Boolean> map = new HashMap<>();
        checkKnowledgePointsIsEmpty();

        double count = 0.0;
        for (KnowledgePoint knowledgePoint : knowledgePoints) {
            checkKnowledgePointIfContainNullValue(knowledgePoint);
            checkKnowledgePointWeight(knowledgePoint.getWeight());
            checkKnowledgePointNumber(knowledgePoint.getNumber());
            if (Objects.isNull(map.get(knowledgePoint.getNumber()))) {
                map.put(knowledgePoint.getNumber(), true);
            } else {
                //如果有重复
                throw new RuntimeException(tip + "中知识点有重复");
            }
            //乘以10000是防止小数点所带来的数据不准确
            count += knowledgePoint.getWeight() * 10000;
        }
        checkKnowledgePointWeightSum(count);
        question.setKnowledgePointList(knowledgePoints);
    }


    private void checkKnowledgePointIfContainNullValue(KnowledgePoint knowledgePoint) {
        boolean checkNull = knowledgePoint.getNumber() == null ||
                knowledgePoint.getWeight() == null ||
                knowledgePoint.getName() == null;
        if (checkNull) {
            throw new RuntimeException(tip + "Attr.xls中知识点的各属性不能为空");
        }
    }

    private void checkKnowledgePointsIsEmpty() {
        if (knowledgePoints.size() == 0) {
            throw new RuntimeException(tip + "Attr.xls中知识点个数不能为零");
        }
    }

    private void checkKnowledgePointWeight(Double weight) {
        if (weight == null) {
            throw new RuntimeException(tip + "Attr.xls中单个知识点权重为空");
        }
        if (weight < 0 || weight > 1) {
            throw new RuntimeException(tip + "Attr.xls中单个知识点权重值不能大于1或小于0");
        }
    }

    private void checkKnowledgePointNumber(String number) {
        String numberRegex = "^[0-9]*$";
        if (number != null && !number.matches(numberRegex)) {
            throw new RuntimeException(tip + "Attr.xls中知识点编号必须为数字");
        }
    }

    private void checkKnowledgePointWeightSum(double weightSum) {
        //判断权重和是否是1
        double oneWeight = 10000.0;
        if (weightSum != oneWeight) {
            throw new RuntimeException(tip + "Attr.xls中知识点权重和必须为1");
        }
    }
}
