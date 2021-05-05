package com.anyview.scheme.dto;

import com.anyview.dto.FileDto;
import com.anyview.entity.KnowledgePoint;
import com.anyview.entity.Question;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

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
