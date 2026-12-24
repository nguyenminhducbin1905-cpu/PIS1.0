package dh13c4.minhduc.backend.ai;

import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cac doan chu tim duoc va vector cua chung (SRS H5). Doan chu luon doc tu bang goc. ai.embedding chi giu vector kem ma
 * bam cua doan chu luc doi: khac ma bam hien tai thi vector da cu, coi nhu chua co.
 *
 * <p>Viet bang SQL vi Hibernate khong biet kieu vector. Khong tao chi muc HNSW hay IVFFlat: so het thi ket qua chinh
 * xac, va vai nghin doan van nhanh.
 */
@Repository
class PassageStore {

    /** Mot doan chua co vector dung, kem ma bam luc doc. */
    record Waiting(PassageKind kind, long id, String content, String hash) {
    }

    /** So doan tim duoc va so doan da co vector dung. */
    record Progress(int total, int ready) {
    }

    /**
     * Moi doan chu, vector rong khi chua co hoac da cu. Mo ta dai thi lay 1.000 ky tu dau, bang mot Memory dai nhat, de
     * nam doan luon vua cua so ngu canh cua 4B (SRS H7).
     */
    private static final String PASSAGES = """
            with source as (
                select 'MEMORY' as kind, m.memory_id as id, m.content, e.content_hash as embedded_hash, e.embedding
                from ai.memory m left join ai.embedding e on e.memory_id = m.memory_id
                union all
                select 'TASK', t.task_id, left(concat_ws('. ', t.title, nullif(btrim(t.description), '')), 1000),
                    e.content_hash, e.embedding
                from core.task t left join ai.embedding e on e.task_id = t.task_id
                union all
                select 'EVENT', c.event_id,
                    left(concat_ws('. ', c.title, nullif(btrim(c.location), ''),
                        nullif(btrim(c.description), '')), 1000),
                    e.content_hash, e.embedding
                from core.calendar_event c left join ai.embedding e on e.event_id = c.event_id
            ), hashed as (
                select kind, id, content, embedded_hash, embedding,
                    encode(sha256(convert_to(content, 'UTF8')), 'hex') as content_hash
                from source
            ), passage as (
                select kind, id, content, content_hash,
                    case when embedded_hash = content_hash then embedding end as embedding
                from hashed
            )
            """;

    private final JdbcTemplate jdbc;

    PassageStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Moi doan cua cac nguon duoc phep, kem do giong voi vector cua cau tim. */
    List<Passage> all(Set<PassageKind> kinds, float[] query) {
        return jdbc.query(
                PASSAGES + """
                        select kind, id, content, 1 - (embedding <=> ?::vector) as similarity
                        from passage where kind = any(?) order by kind, id
                        """,
                (row, number) -> new Passage(
                        PassageKind.valueOf(row.getString("kind")),
                        row.getLong("id"),
                        row.getString("content"),
                        row.getObject("similarity", Double.class)),
                literal(query),
                kinds.stream().map(PassageKind::name).toArray(String[]::new));
    }

    List<Waiting> waiting() {
        return jdbc.query(
                PASSAGES + "select kind, id, content, content_hash from passage where embedding is null"
                        + " order by kind, id",
                (row, number) -> new Waiting(
                        PassageKind.valueOf(row.getString("kind")),
                        row.getLong("id"),
                        row.getString("content"),
                        row.getString("content_hash")));
    }

    Progress progress() {
        return jdbc.queryForObject(
                PASSAGES + "select count(*) as total, count(embedding) as ready from passage",
                (row, number) -> new Progress(row.getInt("total"), row.getInt("ready")));
    }

    /** Ghi vector cua mot me. Doan nao da doi hoac da xoa trong luc cho worker thi bo qua, vong quet sau lam lai. */
    @Transactional
    void save(List<Waiting> passages, List<float[]> vectors) {
        for (int index = 0; index < passages.size(); index++) {
            Waiting passage = passages.get(index);
            String column = passage.kind().column;
            jdbc.update("delete from ai.embedding where " + column + " = ?", passage.id());
            jdbc.update(
                    PASSAGES + "insert into ai.embedding (" + column + ", content_hash, embedding) "
                            + "select id, content_hash, ?::vector from passage"
                            + " where kind = ? and id = ? and content_hash = ?",
                    literal(vectors.get(index)), passage.kind().name(), passage.id(), passage.hash());
        }
    }

    void deleteVectors() {
        jdbc.update("delete from ai.embedding");
    }

    /** Dang chu cua kieu vector, vi du [0.1,-0.2]. */
    private static String literal(float[] vector) {
        StringBuilder text = new StringBuilder("[");
        for (int index = 0; index < vector.length; index++) {
            text.append(index == 0 ? "" : ",").append(vector[index]);
        }
        return text.append(']').toString();
    }
}
