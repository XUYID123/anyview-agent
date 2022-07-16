package com.anyview.scheme.util;

import org.springframework.util.ResourceUtils;
import java.io.*;

/**
 * 对象文件工具类，用于存储文件用的
 * @author nbzw
 * @date 2021-10-12 21:55
 */
public class ObjectFileUtil<T> {

    private static String classPath;

    static{
        try {
            classPath = ResourceUtils.getFile("classpath:").getPath();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
    }

    public static<T> T readObjectInClassPath(String filePath) throws IOException, ClassNotFoundException {
        FileInputStream fileInputStream = new FileInputStream(classPath + "/" + filePath);
        ObjectInputStream objectInputStream = new ObjectInputStream(fileInputStream);
        T object = (T) objectInputStream.readObject();
        objectInputStream.close();
        return object;
    }

    public static void writeObject(String filePath, Object object) throws IOException {
        FileOutputStream fileOutputStream = new FileOutputStream(filePath);
        ObjectOutputStream objectOutputStream = new ObjectOutputStream(fileOutputStream);
        objectOutputStream.writeObject(object);
        objectOutputStream.close();
    }

}
