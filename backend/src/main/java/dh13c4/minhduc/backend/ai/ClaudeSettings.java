package dh13c4.minhduc.backend.ai;

import java.math.BigDecimal;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Cong tac, cac tran va gia cua nut Hoi Claude (SRS H9); gia tri va giai thich nam trong application.properties. */
@ConfigurationProperties("app.claude")
record ClaudeSettings(
        boolean enabled,
        String model,
        BigDecimal usdPerMillionIn,
        BigDecimal usdPerMillionOut,
        int sendsPerDay,
        int maxTokensIn,
        int maxTokensOut,
        Duration answerWithin,
        Duration previewValid) {

    BigDecimal usd(int tokensIn, int tokensOut) {
        return usdPerMillionIn.multiply(BigDecimal.valueOf(tokensIn))
                .add(usdPerMillionOut.multiply(BigDecimal.valueOf(tokensOut)))
                .movePointLeft(6);
    }
}
