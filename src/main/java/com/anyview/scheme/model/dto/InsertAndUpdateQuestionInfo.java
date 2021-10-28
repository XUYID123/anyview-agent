package com.anyview.scheme.model.dto;

import com.anyview.dto.FileDto;
import com.anyview.entity.Question;
import lombok.Data;

import java.util.List;

/**
 * @author dada
 * @date 2021/2/19-0:15
 * 用于接收添加或更新时的对象信息
 */
@Data
public class InsertAndUpdateQuestionInfo {
    Question question;
    List<FileDto> files;
    List<Long> schoolIds;
}
