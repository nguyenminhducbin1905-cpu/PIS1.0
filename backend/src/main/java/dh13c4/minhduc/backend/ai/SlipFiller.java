package dh13c4.minhduc.backend.ai;

import dh13c4.minhduc.backend.ai.AiWorker.Routed;
import dh13c4.minhduc.backend.ai.AiWorker.RoutedCall;
import dh13c4.minhduc.backend.ai.QuestionReader.DateSpan;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Dien phieu cho mot cau hoi (SRS H1 den H3): Java viet du chu viet tat va cat cau hai y, 4B chon ham, Java kiem lai,
 * dien thoi gian roi ghep.
 *
 * <p>Tung buoc giong het fill, with_time va one_by_one trong experiment/spike.py, cach da do (experiment/README.md).
 */
@Component
class SlipFiller {

    private static final int MAX_CALLS = 2;

    private final AiWorker worker;

    SlipFiller(AiWorker worker) {
        this.worker = worker;
    }

    /** Mot hoac hai loi goi; 4B tra loi sai khuon thi la {@link SlipCall#NONE}. */
    Slip fill(String question, List<String> projects, LocalDate today, AiRun run) {
        String expanded = QuestionReader.expand(question);
        List<String> parts = QuestionReader.parts(expanded);
        if (parts.size() > 1) {
            List<SlipCall> each = parts.stream()
                    .flatMap(part -> route(part, projects, today, run).calls().stream())
                    .toList();
            if (joinable(each)) {
                return new Slip(each, null);
            }
        }
        Slip whole = route(expanded, projects, today, run);
        if (whole.calls().size() > 1) {
            // Hai y ma Java khong cat duoc: dua ca cau cho 4B viet cau tra loi thi no hay lan sang y kia.
            return new Slip(whole.calls().stream().map(SlipCall::askedByKeyword).toList(), whole.need());
        }
        return whole.calls().isEmpty() ? new Slip(List.of(SlipCall.NONE), whole.need()) : whole;
    }

    /** Chi ghep khi mot y ra SEARCH va y kia ra du lieu cong viec; con lai dung phieu cua ca cau. */
    private static boolean joinable(List<SlipCall> calls) {
        return calls.size() == 2
                && calls.stream().filter(call -> call.fn() == AiFunction.SEARCH).count() == 1
                && calls.stream().noneMatch(call -> call.fn() == AiFunction.NONE);
    }

    private Slip route(String question, List<String> projects, LocalDate today, AiRun run) {
        Routed reply = worker.route(question, projects, run.remaining());
        run.add(reply.model(), reply.tokensIn(), reply.tokensOut());
        return new Slip(withTime(checked(reply.calls(), projects, question), question, today), reply.need());
    }

    /** Phieu sai khuon o mot cho la bo ca phieu, khong doan phan con lai. */
    private static List<SlipCall> checked(List<RoutedCall> routed, List<String> projects, String question) {
        List<SlipCall> calls = new ArrayList<>();
        for (RoutedCall call : routed) {
            AiFunction fn = Arrays.stream(AiFunction.values())
                    .filter(known -> known.name().equals(call.fn()))
                    .findFirst()
                    .orElse(null);
            if (fn == null
                    || fn.usesProject() && call.project() != null && !projects.contains(call.project())
                    || fn == AiFunction.SEARCH && (call.keyword() == null || call.keyword().isBlank())) {
                return List.of();
            }
            boolean searching = fn == AiFunction.SEARCH;
            calls.add(new SlipCall(
                    fn,
                    fn.usesProject() ? call.project() : null,
                    searching ? call.keyword() : null,
                    null,
                    searching ? question : null));
        }
        return calls.size() > MAX_CALLS ? List.of() : calls;
    }

    /** Dien khoang ngay doc duoc trong cau hoi vao cac loi goi can thoi gian, theo thu tu (SRS H3). */
    private static List<SlipCall> withTime(List<SlipCall> routed, String question, LocalDate today) {
        List<SlipCall> calls = routed;
        if (calls.stream().noneMatch(call -> call.fn().usesTime())) {
            // "Mai mình học gì" ma 4B chon TODAY: la AGENDA cua ngay do.
            List<DateSpan> found = QuestionReader.times(question, today, false);
            if (!found.isEmpty() && !found.getFirst().contains(today)) {
                calls = calls.stream()
                        .map(call -> call.fn() == AiFunction.TODAY
                                ? new SlipCall(AiFunction.AGENDA, null, null, null, null)
                                : call)
                        .toList();
            }
        }
        List<SlipCall> filled = new ArrayList<>();
        int timed = 0;
        for (int index = 0; index < calls.size(); index++) {
            SlipCall call = calls.get(index);
            if (call.fn().usesTime()) {
                List<DateSpan> found = QuestionReader.times(question, today, call.fn() == AiFunction.STATS);
                int place = found.size() >= calls.size() ? index : Math.min(timed, found.size() - 1);
                call = call.at(found.isEmpty() ? null : found.get(place));
                timed++;
            }
            filled.add(call);
        }
        return filled;
    }
}
