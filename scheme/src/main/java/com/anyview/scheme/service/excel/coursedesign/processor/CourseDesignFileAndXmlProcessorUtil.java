package com.anyview.scheme.service.excel.coursedesign.processor;

import com.anyview.constants.VisualTypeEnum;
import com.anyview.scheme.model.dto.CourseDesignQuestionDto;
import com.anyview.scheme.service.excel.processorAbstract.FileAndXmlProcessor;

/**
 * @author cjm
 * @date 2023-10-25 10:40
 */
public class CourseDesignFileAndXmlProcessorUtil {

    /**
     * 根据语言获取不通的processor
     */
    public static FileAndXmlProcessor<CourseDesignQuestionDto> checkLanguageAndGetXmlMaker(Integer language) {
        if (language.equals(VisualTypeEnum.languageEnum.C.getVaule())) {
            return new CourseDesignCFileAndXmlProcessor();
        } else {
            throw new RuntimeException("无法处理该语言");
        }
    }
}
