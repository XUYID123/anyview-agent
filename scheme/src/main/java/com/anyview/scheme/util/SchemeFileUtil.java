package com.anyview.scheme.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.web.multipart.MultipartFile;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.Objects;
import java.util.UUID;

/**
 * scheme模块的文件工具类
 * @author pyc fzw
 * @date 2020/11/6 15:36
 */
@Slf4j
public class SchemeFileUtil {

    public final static  String SIZE_B = "B";

    public final static String SIZE_M = "M";

    public final static String SIZE_G = "G";

    public final static String SIZE_K = "K";

    public final static String SIZE_T = "T";

    /**
     * 判断filename是否是fileType类型中的一种
     * @param filename 文件名称
     */
	public static boolean isFileType(String filename, String... fileType) {
	    //判断是否含有.
        int typeBeginIndex = filename.lastIndexOf(".");
        if (typeBeginIndex == -1) {
            return false;
        } else {
            for (String isType : fileType){
                if (filename.substring(typeBeginIndex + 1).equals(isType)){
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * 检查文件大小
     * @param len 文件的len,B为单位的
     * @param size 文件需要的大小
     * @param unit size的单位
     * @return len的大小是否小于size.unit
     */
    public static boolean checkFileSize(Long len,Double size, String unit) {
	    double fileSize = 0.0;
        if (SIZE_G.equals(unit)) {
            fileSize = (double)len / (1024 * 1024 * 1024);
        } else if (SIZE_M.equals(unit)) {
            fileSize = (double)len / (1024 * 1024);
        } else if (SIZE_K.equals(unit)) {
            fileSize = (double)len / 1024 ;
        } else if (SIZE_B.equals(unit)) {
            fileSize = (double)len ;
        }
        return fileSize <= size;
    }

    /**
	 * 删除指定文件 , 不能是文件夹
	 * @param file 是一个文件
	 * @return
	 */
	public static boolean deleteFile(File file) {
		// 如果文件路径所对应的文件存在，并且是一个文件，则直接删除
		if (file.exists() && file.isFile()) {
			return file.delete();
		}
		return false;
	}

	/**
	 * 将MultipartFile上传到服务器
	 * @param request       request用于获取路径
	 * @param multipartFile 用户提交的文件
	 * @return 上传之后的文件
	 */
	@SuppressWarnings("all")
	public static File uploadLocal(
			HttpServletRequest request,
			MultipartFile multipartFile
	) {
		if (multipartFile == null || multipartFile.isEmpty()) {
			return null;
		}
		try {
			// 文件名
			String filename = multipartFile.getOriginalFilename();

			// 文件后缀
			String extension = FilenameUtils.getExtension(filename);

			// 具体上传路径
			String destPath = request.getServletContext().getRealPath(
					File.separator + "upload" +
					File.separator + extension +
					File.separator + UUID.randomUUID() + "." + extension
			);

			// 路径对应的File对象
			File destFile = new File(destPath);

			// 首先确保destFile的父目录存在
			destFile.getParentFile().mkdirs();

			// 用户上传的文件,通过transferTo上传到服务器指定位置 , 如果目标文件存在 , 它将首先被删除
			multipartFile.transferTo(destFile);

			// 返回生成的文件对象
			return destFile;
		} catch (Exception e) {
			e.printStackTrace();
		}
		return null;
	}

    /**
     * 根据文件路径获取文件名称
     * @param path 文件路径
     * @return 文件名称
     */
	public static String getNameByPath(String path) {
	    if (Objects.isNull(path)) {
	        log.warn("输入路径为空，无法解析出文件名称");
	        return null;
        }
        String fileName;
        if (path.lastIndexOf("/") == -1) {
            fileName = path;
        } else {
            fileName = path.substring(path.lastIndexOf("/"));
        }
        return fileName;
    }
    /**
     * 生成文件名称
     * @param filename 原始文件名称或类型
     * @return 生成的文件名称
     */
    public static String getFileName(String filename){
        return getFileName()+filename;
    }

    public static String getFileName() {
        return UUID.randomUUID().toString().replace("-","");
    }

}
