package com.anyview.scheme.service.excel.coursedesignquestion;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelReader;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.exception.ExcelAnalysisException;
import com.alibaba.excel.read.metadata.ReadSheet;
import com.anyview.entity.KnowledgePoint;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.service.excel.codequestion.AnalysisEventListenerAdapter;
import com.anyview.scheme.service.excel.labquestion.processor.LabFileAndXmlProcessorUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.util.*;

/**
 * @author cjm
 * @date 2023-10-17
 * 以easyExcel做主要api, 以stream api为辅助
 * easyExcel是以每行为单位获取值
 * 从excel中分析出CourseDesignQuestion的工具
 * 这里返回的是CourseDesignQuestionDto
 */
@Slf4j
public class CourseDesignQuestionExcelAnalyseUtil {

    /**
     * 设置前置提示，标注当前所处章节
     */
    private String tip = "";

    private final String ATTRS_SHEET_NAME = "attrs";

    private final String KNOWLEDGE_POINTS_SHEET_NAME = "knowledgepoints";

    private final String COURSEDESSIGN_NAME_ATTR_NAME = "题目编号";

    private final String COURSEDESSIGN_REMARK_ATTR_NAME = "题目简介";

    private final String COURSEDESSIGN_CHAPTER_ATTR_NAME = "章";

    private final String COURSEDESSIGN_TYPE_ATTR_NAME = "题型";

    private final String COURSEDESSIGN_DIFFICULTY_ATTR_NAME = "难度";

    private final String COURSEDESSIGN_LANGUAGE_ATTR_NAME = "编程语言";


    /** 章节的范围 */
    private final int MAX_OF_CHAPTER = 19;
    private final int MIN_OF_CHAPTER = 0;

    /** 难度范围 */
    private final int MAX_OF_DIFFICULTY = 5;
    private final int MIN_OF_DIFFICULTY = 1;

    /** 类型范围 */
    private final int MAX_OF_TYPE = 1;
    private final int MIN_OF_TYPE = 0;


    private final List<Map<Integer, String>> attrs;
    private final List<KnowledgePoint> knowledgePoints;

    /** 用于存储解析出来的题目 */
    private final CourseDesignQuestionDto CourseDesign;

    private CourseDesignQuestionExcelAnalyseUtil() {
        CourseDesign = new CourseDesignQuestionDto();
        attrs = new LinkedList<>();
        knowledgePoints = new LinkedList<>();
    }

    /**
     * excel文件解析主要函数
     * @param is excel文件输入流
     * @param CourseDesignFolderName 题目文件夹名称
     * @return 解析生成的题目内容
     * @throws RuntimeException
     */
    public static CourseDesignQuestionDto invoke(InputStream is, String CourseDesignFolderName) throws RuntimeException {
        return new CourseDesignQuestionExcelAnalyseUtil().getCourseDesignFromExcel(is, CourseDesignFolderName);
    }

    public static CourseDesignQuestionDto invoke(InputStream is) {
        return new CourseDesignQuestionExcelAnalyseUtil().getCourseDesignFromExcel(is);
    }

    private CourseDesignQuestionDto getCourseDesignFromExcel(InputStream is, String CourseDesignFolderName) {
        this.tip = "["+ CourseDesignFolderName + "]文件夹的";
        return getCourseDesignFromExcel(is);
    }

    private CourseDesignQuestionDto getCourseDesignFromExcel(InputStream is) {
        //------读取数据------
        readExcel(is);
        //------逻辑判断，获取值和设值------
        setCourseDesignAttrsWithOutChecking();
        checkAndSetCourseDesignChapter();
        checkAndSetCourseDesignDifficulty();
        checkAndSetCourseDesignLanguage();
        checkAndSetCourseDesignType();
        checkAndSetCourseDesignKnowledgePoints();
        return CourseDesign;
    }

    /**
     * 从excel中读取数据
     * @param is
     */
    private void readExcel(InputStream is) {
        ExcelReader excelReader = null;
        try {
            excelReader = EasyExcel.read(is).build();
            //读取
            excelReader.read(getReadSheetOfAttrs(), getReadSheetOfKnowledgePoints());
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
     * 从head,subject,attrs,中获取不需要进行检验的数据并配置到CourseDesign中
     */
    private void setCourseDesignAttrsWithOutChecking() {
        //设置题目名称
        CourseDesign.setName(getAttrStringValue(COURSEDESSIGN_NAME_ATTR_NAME, attrs));
        //设置题目简介
        CourseDesign.setRemark(getAttrStringValue(COURSEDESSIGN_REMARK_ATTR_NAME, attrs));
    }


    private void checkAndSetCourseDesignChapter() {
        //判断类型的合法性 类型的范围为1-19
        int CourseDesignChapter = getAttrIntegerValue(COURSEDESSIGN_CHAPTER_ATTR_NAME, attrs);

        if (CourseDesignChapter > MAX_OF_CHAPTER || CourseDesignChapter < MIN_OF_CHAPTER) {
            throw new RuntimeException(getChapterErrorTip());
        }

        //根据属性名获取到对应的值
        CourseDesign.setChapter(CourseDesignChapter);
    }

    private void checkAndSetCourseDesignType() {
        //判断类型的合法性 类型的范围为0-3
        int CourseDesignType = getAttrIntegerValue(COURSEDESSIGN_TYPE_ATTR_NAME, attrs);

        if (CourseDesignType > MAX_OF_TYPE || CourseDesignType < MIN_OF_TYPE) {
            throw new RuntimeException(getTypeErrorTip());
        }

        CourseDesign.setType(CourseDesignType);
    }

    private void checkAndSetCourseDesignDifficulty() {
        //判断难度的合法性 类型的范围为1-5
        int CourseDesignDifficulty = getAttrIntegerValue(COURSEDESSIGN_DIFFICULTY_ATTR_NAME, attrs);
        if (CourseDesignDifficulty > MAX_OF_DIFFICULTY || CourseDesignDifficulty < MIN_OF_DIFFICULTY) {
            throw new RuntimeException(getDifficultyErrorTip());
        }

        CourseDesign.setDifficulty(CourseDesignDifficulty);
    }

    private void checkAndSetCourseDesignLanguage() {
        Integer language = getAttrIntegerValue(COURSEDESSIGN_LANGUAGE_ATTR_NAME, attrs);
        // 暂时复用了实验题的工具类
        // TODO 抽取此工具类作为实验题和课程设计题的公用工具类
        LabFileAndXmlProcessorUtil.checkLanguageAndGetXmlMaker(language);
        CourseDesign.setLanguage(language);
    }



    private String getChapterErrorTip() {
        return getErrorTip(MIN_OF_CHAPTER, MAX_OF_CHAPTER, COURSEDESSIGN_CHAPTER_ATTR_NAME);
    }

    private String getTypeErrorTip() {
        return getErrorTip(MIN_OF_TYPE, MAX_OF_TYPE, COURSEDESSIGN_TYPE_ATTR_NAME);
    }

    private String getDifficultyErrorTip() {
        return getErrorTip(MIN_OF_DIFFICULTY, MAX_OF_DIFFICULTY, COURSEDESSIGN_DIFFICULTY_ATTR_NAME);
    }

    private String getErrorTip(int from, int to, String attrName) {
        if (from == to) {
            return tip +
                    "Attr.xls名为attrs的sheet中的[" +
                    attrName +
                    "]只能为" +
                    from;
        } else {
            return tip +
                    "Attr.xls名为attrs的sheet中的[" +
                    attrName +
                    "]必须在" +
                    from +
                    "~" +
                    to;
        }
    }

    /**
     * 获取到各属性名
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
        return Objects.isNull(s) || "".equals(s.trim());
    }

    private void checkAndSetCourseDesignKnowledgePoints() {
        checkKnowledgePointsIsEmpty();
        double count = 0.0;
        for (KnowledgePoint knowledgePoint : knowledgePoints) {
            checkKnowledgePointWeight(knowledgePoint.getWeight());
            checkKnowledgePointIfContainNullValue(knowledgePoint);
            checkKnowledgePointNumber(knowledgePoint.getNumber());
            //乘以10000是防止小数点所带来的数据不准确
            count += knowledgePoint.getWeight() * 10000;
        }
        checkKnowledgePointWeightSum(count);
        CourseDesign.setKnowledgePointList(knowledgePoints);
    }

    private void checkKnowledgePointIfContainNullValue(KnowledgePoint knowledgePoint) {
        boolean checkNull = knowledgePoint.getNumber() == null &&
                knowledgePoint.getWeight() == null &&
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

    private void checkKnowledgePointWeight(double weight) {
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
        if (!new Double(oneWeight).equals(weightSum)) {
            throw new RuntimeException(tip + "Attr.xls中知识点权重和必须为1");
        }
    }
}
