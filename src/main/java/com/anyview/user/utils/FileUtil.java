package com.anyview.user.utils;

import org.apache.commons.io.IOUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.Assert;
import org.springframework.web.multipart.MultipartFile;

/**
 * user模块的文件工具类
 * @author pyc
 */
public abstract class FileUtil {

	/**
	 * 判断是否为excel文件
	 * @param file
	 * @return
	 */
	public static boolean isExcelFile(MultipartFile file) {
		String filename = file.getOriginalFilename();
		Assert.isTrue(filename != null, "filename为null");
		return filename.endsWith(".xlsx") || filename.endsWith(".xls");
	}

	/**
	 * 将服务器上的文件转为ResponseEntity(注意,文件名并不需要我们去设置)
	 * @param classPathFilename 相对于类路径的文件路径
	 * @return
	 * @throws Exception
	 */
	public static ResponseEntity<?> getClassPathFileToResponseEntity(String classPathFilename) throws Exception {
		// 使用Spring的ClassPathResource读取
		ClassPathResource classPathResource = new ClassPathResource(classPathFilename);

		// 使用建造者模式
		return classPathResource.exists() ?
				// 如果存在 , 设置Content-Type(application/octet-stream) 和 响应体(文件的字节数组)
				ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(IOUtils.toByteArray(classPathResource.getInputStream())) :
				ResponseEntity.notFound().build();
	}

}
