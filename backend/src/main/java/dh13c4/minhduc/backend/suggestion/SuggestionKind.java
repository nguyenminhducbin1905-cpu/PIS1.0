package dh13c4.minhduc.backend.suggestion;

/** Bon luat phat hien (SRS P4). Thu tu khai bao cung la thu tu chon moi sang (P5). */
public enum SuggestionKind {
    /** Hai su kien trung gio. */
    CLASH,
    /** Mot ngay co qua nhieu viec cung den han. */
    BUSY_DAY,
    /** Viec con mo da doi han nhieu lan. */
    POSTPONED,
    /** Viec qua han da lau. */
    OVERDUE
}
