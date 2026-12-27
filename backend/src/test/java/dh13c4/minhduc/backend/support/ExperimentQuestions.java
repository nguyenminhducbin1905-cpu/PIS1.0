package dh13c4.minhduc.backend.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Moi cau hoi trong experiment/, ca ban khong dau, cho cac bai kiem "luat moi khong duoc nuot mat cau hoi nao". Chi doc
 * cac file co trong kho: experiment/lab chi co tren may cua chu.
 */
public final class ExperimentQuestions {

    private static final Path ROOT = Path.of("../experiment");

    private ExperimentQuestions() {
    }

    /** Bo qua bai kiem khi thu muc experiment/ khong co (vi du build trong image). */
    public static List<String> all() throws IOException {
        assumeTrue(Files.exists(ROOT));
        List<Path> files = new ArrayList<>(List.of(ROOT.resolve("reader.json")));
        for (String folder : List.of("questions", "asks")) {
            try (Stream<Path> inside = Files.list(ROOT.resolve(folder))) {
                inside.filter(path -> path.toString().endsWith(".json")).sorted().forEach(files::add);
            }
        }
        List<String> asked = new ArrayList<>();
        for (Path file : files) {
            for (String key : List.of("text", "plain", "question", "ask", "q")) {
                List<Object> found = JsonPath.read(Files.readString(file), "$.." + key);
                found.stream().filter(String.class::isInstance).map(String.class::cast).forEach(asked::add);
            }
        }
        assertThat(asked).hasSizeGreaterThan(200);
        return asked;
    }
}
