package dh13c4.minhduc.backend.ai;

/** Mot lan Hoi Claude dang o buoc nao (SRS H9). */
public enum ClaudeStatus {
    /** Ban xem truoc, chua gui gi. Luc nao cung chi co toi da mot ban. */
    DRAFT,
    /** Da giao cho worker, dang doi Claude. */
    SENDING,
    DONE,
    FAILED
}
