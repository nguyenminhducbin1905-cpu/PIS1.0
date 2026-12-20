package dh13c4.minhduc.backend.reminder;

import lombok.extern.slf4j.Slf4j;

/**
 * Che do gui "log": chi ghi tin vao log va coi nhu da gui (SENT). Chi dung cho dev va test; ban that dat telegram,
 * vi o day nhac duoc danh dau SENT ma khong ai nhan duoc (ly do app.notify.sender khong co mac dinh).
 */
@Slf4j
class LogNotificationSender implements NotificationSender {

    @Override
    public SendResult send(String text) {
        log.info("[nhac viec, che do log] {}", text.replace('\n', ' '));
        return SendResult.delivered();
    }
}
