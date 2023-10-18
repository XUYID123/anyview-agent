package com.anyview.scheme.service.excel.coursedesign.processor;

import com.anyview.constants.VisualTypeEnum;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.service.excel.labquestion.processor.LabCFileAndXmlProcessor;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessor;

/**
 * @author cjm
 * @date 2023-10-17
 */
public class CourseDesignFileAndXmlProcessorUtil {

    /**
     * 根据语言获取不通的processor
     */
    public static FileAndXmlProcessor<LabQuestionDto> checkLanguageAndGetXmlMaker(Integer language) {
        if (language.equals(VisualTypeEnum.languageEnum.C.getVaule())) {
            return new LabCFileAndXmlProcessor();
        } else {
            throw new RuntimeException("无法处理该语言");
        }
    }
}
