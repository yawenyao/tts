package com.tts.util;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 路径工具类
 */
public class PathUtils {

    /**
     * 解析相对路径为绝对路径
     */
    public static String resolvePath(String path, String baseDir) {
        if (path == null) {
            return null;
        }
        
        File file = new File(path);
        if (file.isAbsolute()) {
            return path;
        }
        
        return new File(baseDir, path).getAbsolutePath();
    }

    /**
     * 规范化路径
     */
    public static String normalizePath(String path) {
        if (path == null) {
            return null;
        }
        
        try {
            Path normalized = Paths.get(path).normalize();
            return normalized.toString();
        } catch (Exception e) {
            return path;
        }
    }
}
