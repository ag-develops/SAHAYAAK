package com.sahaayak.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OtpService {
    private record Challenge(String digest, Instant expiresAt, int attempts) {}
    private final Map<String, Challenge> challenges = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    @Value("${sahaayak.otp.hmac-secret:}")
    private String secret;

    @Value("${sahaayak.otp.ttl-seconds:300}")
    private long ttlSeconds;

    public String issue(String phone) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("Configure SAHAAYAK_OTP_HMAC_SECRET (at least 32 characters).");
        }
        int value = 100000 + random.nextInt(900000);
        String otp = Integer.toString(value);
        challenges.put(phone, new Challenge(digest(phone, otp), Instant.now().plusSeconds(ttlSeconds), 0));
        return otp;
    }

    public boolean verify(String phone, String otp) {
        Challenge challenge = challenges.get(phone);
        if (challenge == null || Instant.now().isAfter(challenge.expiresAt()) || challenge.attempts() >= 5) {
            challenges.remove(phone);
            return false;
        }
        boolean matches = MessageDigest.isEqual(
            challenge.digest().getBytes(StandardCharsets.UTF_8),
            digest(phone, otp).getBytes(StandardCharsets.UTF_8));
        if (matches) challenges.remove(phone);
        else challenges.put(phone, new Challenge(challenge.digest(), challenge.expiresAt(), challenge.attempts() + 1));
        return matches;
    }

    private String digest(String phone, String otp) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal((phone + ":" + otp).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to protect OTP challenge", ex);
        }
    }
}
