package dh13c4.minhduc.backend.reminder;

import jakarta.validation.constraints.NotNull;

/** Ket qua mot thao tac hang loat tren nhac viec: so nhac da duoc xu ly. */
public record ReminderBulkResponse(@NotNull Integer count) {
}
