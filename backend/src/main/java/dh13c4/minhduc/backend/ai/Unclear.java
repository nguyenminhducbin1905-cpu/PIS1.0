package dh13c4.minhduc.backend.ai;

/** Cau nho ghi so con thieu hoac mo ho (SRS TG9): hoi lai chu bang chinh thong diep nay, khong doan. */
final class Unclear extends RuntimeException {

    Unclear(String askBack) {
        super(askBack, null, false, false);
    }
}
