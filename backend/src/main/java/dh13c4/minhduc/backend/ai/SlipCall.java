package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.QuestionReader.DateSpan;

/**
 * Mot loi goi cua phieu sau khi Java da kiem va dien thoi gian (SRS H1, H3). Truong ham khong dung thi rong; time rong
 * voi ham can thoi gian nghia la cau hoi khong noi ngay nao.
 *
 * @param question dieu can tra loi, chi co voi SEARCH: 4B doc no lan nua khi viet cau tra loi (SRS H6)
 */
record SlipCall(AiFunction fn, String project, String keyword, DateSpan time, String question) {

    static final SlipCall NONE = new SlipCall(AiFunction.NONE, null, null, null, null);

    SlipCall at(DateSpan newTime) {
        return new SlipCall(fn, project, keyword, newTime, question);
    }

    /** Tu khoa la dung phan duoc hoi cua loi goi nay, khong kem y con lai cua cau hoi. */
    SlipCall askedByKeyword() {
        return new SlipCall(fn, project, keyword, time, keyword);
    }
}
