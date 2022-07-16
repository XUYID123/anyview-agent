package com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.command;

import com.anyview.dto.FileDto;

import java.util.List;

/**
 * @author dada
 * @date 2021/7/26-7:44
 * 用于题目填入和
 */
public interface CommandForFiles {

    List<FileDto> invoke(List<FileDto> files);

}
