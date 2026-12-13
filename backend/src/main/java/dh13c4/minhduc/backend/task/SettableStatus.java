package dh13c4.minhduc.backend.task;

/**
 * Trang thai ma nguoi dung duoc phep dat truc tiep cho task la (PUT /{id}/status).
 * CANCELLED di qua thao tac Huy rieng (lat B2).
 */
public enum SettableStatus {
    TODO,
    IN_PROGRESS,
    DONE
}
