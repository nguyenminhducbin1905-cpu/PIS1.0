package dh13c4.minhduc.backend.ai;

import java.util.List;

/**
 * Phieu cua ca cau hoi (SRS H1): cac loi goi da kiem, va dieu duoc hoi 4B viet lai co dau.
 *
 * @param need chi de tro chuyen khi chu nhan khong dau (SRS QG6), khong bao gio de tra so. Rong khi 4B tra loi sai
 *     khuon, hoac cau hoi da cat hai y
 */
record Slip(List<SlipCall> calls, String need) {
}
