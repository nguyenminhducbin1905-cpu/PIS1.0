package dh13c4.minhduc.backend.task;

import jakarta.validation.constraints.NotNull;

/** Dat trang thai cua task la (luat R3); Huy va Mo lai co thao tac rieng. */
public record TaskStatusRequest(@NotNull SettableStatus status) {
}
