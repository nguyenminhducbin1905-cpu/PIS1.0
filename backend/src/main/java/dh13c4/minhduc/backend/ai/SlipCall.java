package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.QuestionReader.DateSpan;

/**
 * Mot loi goi cua phieu sau khi Java da kiem va dien thoi gian (SRS H1, H3). Truong ham khong dung thi rong; time rong
 * voi ham can thoi gian nghia la cau hoi khong noi ngay nao.
 */
record SlipCall(AiFunction fn, String project, String keyword, DateSpan time) {

    static final SlipCall NONE = new SlipCall(AiFunction.NONE, null, null, null);

    SlipCall at(DateSpan newTime) {
        return new SlipCall(fn, project, keyword, newTime);
    }
}
