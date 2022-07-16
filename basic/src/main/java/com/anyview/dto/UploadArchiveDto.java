package com.anyview.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Makonike
 * @date 2022-05-26 20:57
 **/
@AllArgsConstructor
@NoArgsConstructor
@Data
public class UploadArchiveDto {

    private Long fileInfoId;

    private String fileRealName;
}
