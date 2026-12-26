package dh13c4.minhduc.backend.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Chu muon hoi gi, va mo nhung gi cho Claude xem trong dung mot lan gui (SRS H9). Khong cong tac nao co gia tri ngam
 * dinh: thieu thi 400, de khong bao gio phai doan chu co cho xem hay khong. Dong het thi Claude chi thay cau hoi va
 * ngay hom nay.
 *
 * @param projectId viec cua Project nao; rong thi moi Project
 * @param openTasks viec chua xong
 * @param finishedTasks viec da xong gan day, de hoi vi sao hay tre
 * @param calendar lich sap toi cua moi Project, de biet luc nao chu ban
 * @param taskDescriptions mo them mo ta cua cac viec tren
 * @param rescheduleReasons mo them ly do doi han cua cac viec tren
 * @param eventDetails mo them dia diem va mo ta cua su kien tren
 * @param memoryIds cac Memory chu chon tung cai
 */
public record ClaudePreviewRequest(
        @NotBlank @Size(max = MAX_QUESTION) String question,
        Long projectId,
        @NotNull Boolean openTasks,
        @NotNull Boolean finishedTasks,
        @NotNull Boolean calendar,
        @NotNull Boolean taskDescriptions,
        @NotNull Boolean rescheduleReasons,
        @NotNull Boolean eventDetails,
        @NotNull List<@NotNull Long> memoryIds) {

    static final int MAX_QUESTION = 2000;
}
