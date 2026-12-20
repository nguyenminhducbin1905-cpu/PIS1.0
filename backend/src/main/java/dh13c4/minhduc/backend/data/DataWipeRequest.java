package dh13c4.minhduc.backend.data;

import jakarta.validation.constraints.NotBlank;

/** Xac nhan Xoa toan bo (SRS D8): mat khau tai khoan va ten moi truong go tay (may chu so chinh xac). */
public record DataWipeRequest(
        @NotBlank String password,
        @NotBlank String instanceName) {
}
