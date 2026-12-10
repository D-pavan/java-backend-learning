package com.userhub.users.security.password.impl;

import com.userhub.users.constants.AppConstants.PasswordHash;
import com.userhub.users.security.password.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

public class Pbkdf2PasswordHasher implements PasswordHasher {

    private static final Logger log = LoggerFactory.getLogger(Pbkdf2PasswordHasher.class);

    private static final Base64.Encoder B64 = Base64.getEncoder().withoutPadding();
    private static final Base64.Decoder B64_DECODE = Base64.getDecoder();

    private final int iterations;
    private final SecureRandom random = new SecureRandom();

    public Pbkdf2PasswordHasher(int iterations) {
        if (iterations < 1) {
            throw new IllegalArgumentException("iterations must be positive, was " + iterations);
        }
        this.iterations = iterations;
    }

    @Override
    public String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("password is required");
        }
        byte[] salt = new byte[PasswordHash.SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = pbkdf2(rawPassword, salt, iterations);
        return String.join(PasswordHash.SEPARATOR,
                PasswordHash.ALGORITHM_ID, String.valueOf(iterations), B64.encodeToString(salt), B64.encodeToString(hash));
    }

    @Override
    public boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            return false;
        }
        Parsed stored = parse(storedHash);
        if (stored == null) {
            log.warn("Stored password hash has an unknown format; treating as no match");
            return false;
        }
        byte[] attempt = pbkdf2(rawPassword, stored.salt, stored.iterations);
        return MessageDigest.isEqual(attempt, stored.hash);
    }

    @Override
    public boolean needsRehash(String storedHash) {
        Parsed stored = parse(storedHash);
        return stored == null || stored.iterations < iterations;
    }

    public int getIterations() {
        return iterations;
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, PasswordHash.HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(PasswordHash.JCA_ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(PasswordHash.JCA_ALGORITHM + " is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static Parsed parse(String storedHash) {
        if (storedHash == null) {
            return null;
        }
        String[] parts = storedHash.split(Pattern.quote(PasswordHash.SEPARATOR));
        if (parts.length != 4 || !PasswordHash.ALGORITHM_ID.equals(parts[0])) {
            return null;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = B64_DECODE.decode(parts[2]);
            byte[] hash = B64_DECODE.decode(parts[3]);
            return iterations > 0 && salt.length > 0 && hash.length > 0 ? new Parsed(iterations, salt, hash) : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private record Parsed(int iterations, byte[] salt, byte[] hash) {
    }
}
