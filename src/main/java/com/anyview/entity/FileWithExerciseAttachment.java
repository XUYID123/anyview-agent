package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Makonike
 * @date 2022-05-23 20:27
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileWithExerciseAttachment {

    private Long contentId;
    private Long exerciseId;

    private List<FileInformation> fileInfos;
}
