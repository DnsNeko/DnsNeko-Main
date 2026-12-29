package com.dnsneko.backend;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 生成与 {@link com.dnsneko.backend.config.PasswordConfig} 一致的 BCrypt 密文。
 * <p>
 * 命令行：{@code mvn -Dtest=PasswordCipherGeneratorTest -Dpassword=明文 test}
 * 或直接运行 {@link #main(String[])}，参数为明文密码。
 */
class PasswordCipherGeneratorTest {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    public static void main(String[] args) {
        if (args.length == 0) {
            System.err.println("用法: PasswordCipherGeneratorTest <明文密码> [明文密码...]");
            return;
        }
        for (String raw : args) {
            System.out.println(encode(raw));
        }
    }

    @Test
    void generateCipherPassword() {
        String raw = System.getProperty("password");
        String cipher = encode(raw);
        System.out.println("plain: " + raw);
        System.out.println("cipher: " + cipher);
        assertTrue(ENCODER.matches(raw, cipher));
    }

    private static String encode(String raw) {
        return ENCODER.encode(raw);
    }
}
