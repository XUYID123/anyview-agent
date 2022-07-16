package com.anyview.scheme.service.excel.questionBank.fileandxmlprocessor.command;

import com.anyview.dto.FileDto;

import java.util.Collection;
import java.util.List;

/**
 * @author dada
 * @date 2021/7/26-7:47
 * 空实现
 */
public class EmptyCommand implements CommandForFiles,CommandForAFile {

    @Override
    public void invoke(FileDto file) {

    }
    @Override
    public List<FileDto> invoke(List<FileDto> files) {
        return files;
    }
}
