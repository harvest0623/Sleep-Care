package com.sleep.system;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * 助眠服务管理系统服务端启动类
 */
@SpringBootApplication
@MapperScan("com.sleep.system.mapper")
public class SleepSystemApplication {

    public static void main(String[] args) {
        loadEnvFile();
        SpringApplication.run(SleepSystemApplication.class, args);
    }

    /**
     * 读取项目根目录的 .env.local，注入系统属性，避免密钥写入代码仓库
     */
    private static void loadEnvFile() {
        List<Path> candidates = List.of(
                Paths.get(".env.local"),
                Paths.get("..", ".env.local"),
                Paths.get("server", ".env.local")
        );
        for (Path path : candidates) {
            if (!Files.isRegularFile(path)) {
                continue;
            }
            try {
                for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                    String text = line.trim();
                    if (text.isEmpty() || text.startsWith("#") || !text.contains("=")) {
                        continue;
                    }
                    int index = text.indexOf('=');
                    String key = text.substring(0, index).trim();
                    String value = text.substring(index + 1).trim();
                    if (value.length() >= 2
                            && ((value.startsWith("\"") && value.endsWith("\""))
                            || (value.startsWith("'") && value.endsWith("'")))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    if (!key.isEmpty() && System.getProperty(key) == null && System.getenv(key) == null) {
                        System.setProperty(key, value);
                    }
                }
                return;
            } catch (IOException exception) {
                System.err.println("读取 .env.local 失败: " + exception.getMessage());
            }
        }
    }
}
