package com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.command;

import com.anyview.dto.FileDto;

import java.util.List;

/**
 * @author dada
 * @date 2021/7/26-8:04
 * 用于为一个文件读入的特殊检测
 */
public interface CommandForAFile {

    void invoke(FileDto file);

}
