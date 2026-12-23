package dh13c4.minhduc.backend.telegram;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Cu phap lenh Telegram (SRS TG3): ca tin phai dung la mot lenh, khong tham so. */
class TelegramCommandTest {

    @Test
    void theThreeCommandsAreRecognised() {
        assertThat(TelegramCommand.parse("/homnay")).contains(TelegramCommand.TODAY);
        assertThat(TelegramCommand.parse("/tre")).contains(TelegramCommand.OVERDUE);
        assertThat(TelegramCommand.parse("/tuan")).contains(TelegramCommand.NEXT_DAYS);
    }

    @Test
    void caseSpacesAndTheBotNameDoNotMatter() {
        assertThat(TelegramCommand.parse("  /HomNay \n")).contains(TelegramCommand.TODAY);
        assertThat(TelegramCommand.parse("/tuan@PisCuaToi_bot")).contains(TelegramCommand.NEXT_DAYS);
    }

    @Test
    void anythingElseIsNotACommand() {
        assertThat(TelegramCommand.parse("/homnay mai")).isEmpty();
        assertThat(TelegramCommand.parse("homnay")).isEmpty();
        assertThat(TelegramCommand.parse("/start")).isEmpty();
        assertThat(TelegramCommand.parse("xem /tre")).isEmpty();
        assertThat(TelegramCommand.parse("/")).isEmpty();
        assertThat(TelegramCommand.parse("")).isEmpty();
        assertThat(TelegramCommand.parse(null)).isEmpty();
    }
}
