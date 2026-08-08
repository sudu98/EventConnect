package com.project.eventconnect.modules.payment.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

@Component
@Slf4j
public class EsewaSignatureUtil {

    public String generateSignature(
            LinkedHashMap<String, Object> signedFields,
            String accessKey
    ) {
        try {
            String message = signedFields.entrySet()
                    .stream()
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.joining(","));

            // The access key is the shared secret this whole integration rests
            // on — anyone who reads it from a log file can forge callbacks and
            // mark unpaid bookings as paid. The signed message is safe to show
            // (eSewa sees it too) and is what you actually need for debugging.
            log.debug("Generating eSewa signature over message: [{}]", message);

            Mac hmacSha256 = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    accessKey.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
                );

            hmacSha256.init(secretKey);

            byte[] hash = hmacSha256.doFinal(
                    message.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder().encodeToString(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to generate eSewa signature",
                    exception
            );
        }
    }

    public boolean verifySignature(
            LinkedHashMap<String, Object> signedFields,
            String receivedSignature,
            String accessKey
    ) {
        String expectedSignature =
                generateSignature(signedFields, accessKey);

        if (receivedSignature == null) {
            log.error("eSewa payload carried no signature — rejecting");
            return false;
        }

        // Constant-time comparison. String.equals() bails out at the first
        // differing byte, so how long it takes leaks how many leading bytes the
        // attacker guessed right — enough to brute-force a signature one byte
        // at a time.
        boolean matches = java.security.MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                receivedSignature.getBytes(StandardCharsets.UTF_8)
        );
        if (!matches) {
            log.error("eSewa signature mismatch — payload rejected");
        }
        return matches;
    }
}
