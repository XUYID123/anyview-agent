package com.anyview.scheme.model.dto;

import com.anyview.entity.LabPracticeContent;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-08-05 11:33
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LabPracticeContentDto {

    private List<LabPracticeContent> contentList;
}
