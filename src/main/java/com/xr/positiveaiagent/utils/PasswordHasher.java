package com.xr.positiveaiagent.utils;

import cn.hutool.crypto.digest.BCrypt;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;

/**
 * 用户密码哈希：新密码用 BCrypt，兼容历史 MD5+固定盐。
 */
public final class PasswordHasher {

    private static final String LEGACY_SALT = "Positive";
    private static final int BCRYPT_MAX_BYTES = 72;

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        if (rawPassword == null) {
            throw new IllegalArgumentException("password is null");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new IllegalArgumentException("password too long");
        }
        return BCrypt.hashpw(rawPassword);
    }

    public static boolean matches(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null || storedPassword.isEmpty()) {
            return false;
        }
        if (isBcryptHash(storedPassword)) {
            return BCrypt.checkpw(rawPassword, storedPassword);
        }
        return storedPassword.equals(legacyMd5(rawPassword));
    }

    public static boolean needsRehash(String storedPassword) {
        return storedPassword != null && !isBcryptHash(storedPassword);
    }

    public static boolean isBcryptHash(String storedPassword) {
        return storedPassword != null
                && (storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$2b$")
                || storedPassword.startsWith("$2y$"));
    }

    static String legacyMd5(String rawPassword) {
        return DigestUtils.md5DigestAsHex((LEGACY_SALT + rawPassword).getBytes());
    }
}
