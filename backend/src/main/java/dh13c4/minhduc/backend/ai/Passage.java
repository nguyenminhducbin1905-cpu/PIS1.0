package dh13c4.minhduc.backend.ai;

/**
 * Mot doan chu tim duoc: mot Memory, task hoac su kien.
 *
 * @param similarity do giong theo nghia voi tu khoa, toi da la 1; rong khi doan nay chua co vector
 */
record Passage(PassageKind kind, long id, String content, Double similarity) {
}
