package dh13c4.minhduc.backend.telegram;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Tin co mot phan gap lai duoc (SRS TG8): ban gui cho Claude co the dai vai tram dong, ma nhom chat thi can gon.
 *
 * @param before cac dong o tren; dong dau in dam
 * @param title chu tren phan gap
 * @param folded chu trong phan gap, rong thi khong co phan nay; hien dung tung chu, vi chu phai doc truoc khi dong y
 * @param after cac dong o duoi
 */
public record FoldedText(List<String> before, String title, String folded, List<String> after) {

    /** Tin mot dong, khong co phan gap. */
    public static FoldedText line(String text) {
        return new FoldedText(List.of(text), "", "", List.of());
    }

    /** HTML cua tin giau dinh dang (sendRichMessage). */
    String html(String heading) {
        List<String> blocks = new ArrayList<>();
        blocks.add("<p><b>" + escape(heading + before.getFirst()) + "</b></p>");
        before.stream().skip(1).forEach(line -> blocks.add(paragraph(line)));
        if (!folded.isEmpty()) {
            blocks.add("<details><summary>" + escape(title) + "</summary>"
                    + folded.lines().filter(line -> !line.isBlank()).map(FoldedText::paragraph)
                            .collect(Collectors.joining())
                    + "</details>");
        }
        after.forEach(line -> blocks.add(paragraph(line)));
        return String.join("", blocks);
    }

    /** Cung noi dung, chu thuong: de phong Telegram khong nhan ban HTML. */
    String plain() {
        Stream<String> middle = folded.isEmpty() ? Stream.of() : Stream.of("", title + ":", folded, "");
        return Stream.of(before.stream(), middle, after.stream())
                .flatMap(lines -> lines)
                .collect(Collectors.joining("\n"));
    }

    /** Khoang trang dau dong cho biet viec con, nen phai giu; HTML thi bo khoang trang thuong. */
    private static String paragraph(String line) {
        String text = line.stripLeading();
        return "<p>" + "&nbsp;".repeat(line.length() - text.length()) + escape(text) + "</p>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
