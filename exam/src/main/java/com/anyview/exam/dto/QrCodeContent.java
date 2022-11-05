package com.anyview.exam.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Makonike
 * @date 2022-11-05 15:43
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QrCodeContent {

    private String prefixUrl;

    private Long practiceId;
}
