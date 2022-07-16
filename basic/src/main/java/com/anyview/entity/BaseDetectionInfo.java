package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * @Author hwy
 * @Date 2021/4/8
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BaseDetectionInfo {

    /** 文档输入路径 */
    private File inputPath;

    /** 结果输出路径 */
    private File outputPath;

    /** 每个文档路径与内容 */
    private List<FileText> fileTexts;

    public BaseDetectionInfo(File inputPath, File outputPath) {
        this.inputPath = inputPath;
        this.outputPath = outputPath;
        this.fileTexts = new ArrayList<>();
    }

    public void initFileTexts() {
        this.fileTexts = new ArrayList<>();
    }

    public void addFileText(FileText fileText) {
        this.fileTexts.add(fileText);
    }

    public boolean equals(final Object o) {
        if (o == this) return true;
        if (!(o instanceof BaseDetectionInfo)) return false;
        final BaseDetectionInfo other = (BaseDetectionInfo) o;
        if (!other.canEqual((Object) this)) return false;
        final Object this$inputPath = this.getInputPath();
        final Object other$inputPath = other.getInputPath();
        if (this$inputPath == null ? other$inputPath != null : !this$inputPath.equals(other$inputPath)) return false;
        final Object this$outputPath = this.getOutputPath();
        final Object other$outputPath = other.getOutputPath();
        if (this$outputPath == null ? other$outputPath != null : !this$outputPath.equals(other$outputPath))
            return false;
        final Object this$fileTexts = this.getFileTexts();
        final Object other$fileTexts = other.getFileTexts();
        if (this$fileTexts == null ? other$fileTexts != null : !this$fileTexts.equals(other$fileTexts)) return false;
        return true;
    }

    protected boolean canEqual(final Object other) {
        return other instanceof BaseDetectionInfo;
    }

    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final Object $inputPath = this.getInputPath();
        result = result * PRIME + ($inputPath == null ? 43 : $inputPath.hashCode());
        final Object $outputPath = this.getOutputPath();
        result = result * PRIME + ($outputPath == null ? 43 : $outputPath.hashCode());
        final Object $fileTexts = this.getFileTexts();
        result = result * PRIME + ($fileTexts == null ? 43 : $fileTexts.hashCode());
        return result;
    }

    public String toString() {
        return "BaseDetectionInfo(inputPath=" + this.getInputPath() + ", outputPath=" + this.getOutputPath() + ", fileTexts=" + this.getFileTexts() + ")";
    }

}
