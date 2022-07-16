package com.anyview.scheme.service.excel.labquestion.processor;

import com.anyview.constants.VisualTypeEnum;
import com.anyview.entity.LabQuestion;
import com.anyview.scheme.model.dto.LabQuestionDto;
import com.anyview.scheme.util.filter.FileAndXmlProcessor;

/**
 * @author fzw
 * @date 2022-05-25 21:18
 */
public class LabFileAndXmlProcessorUtil {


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
