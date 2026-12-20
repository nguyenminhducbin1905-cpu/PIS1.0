package dh13c4.minhduc.backend.data;

import jakarta.validation.constraints.NotNull;

/**
 * So dong cua mot bang. group cho giao dien biet bang nao bi Xoa toan bo (DATA) va bang nao duoc giu (ACCOUNT) ma
 * khong phai tu ghi lai danh sach o frontend: nguon duy nhat van la {@link DataTables}.
 */
public record TableCount(
        @NotNull String name,
        @NotNull DataTables.Group group,
        @NotNull Integer count) {
}
