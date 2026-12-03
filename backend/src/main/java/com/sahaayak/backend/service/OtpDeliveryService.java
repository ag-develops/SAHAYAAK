package com.sahaayak.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
public class OtpDeliveryService {
    private static final Logger log = LoggerFactory.getLogger(OtpDeliveryService.class);

    @Value("${sahaayak.otp.delivery:console}")
    private String deliveryMode;

    public void send(String phone, String otp) {
        if ("console".equalsIgnoreCase(deliveryMode)) {
            log.warn("DEVELOPMENT ONLY — OTP for {} is {}", mask(phone), otp);
            return;
        }
        throw new IllegalStateException("No production SMS provider is configured. Configure one before enabling production OTP delivery.");
    }

    private String mask(String phone) {
        return phone.length() < 4 ? "****" : "******" + phone.substring(phone.length() - 4);
    }
}
