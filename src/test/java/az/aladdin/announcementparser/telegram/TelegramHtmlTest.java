package az.aladdin.announcementparser.telegram;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TelegramHtmlTest {

    @Test
    void escape_escapesAngleBracketsAndAmpersand() {
        assertThat(TelegramHtml.escape("İstifadə: /sil <id> & mətn"))
                .isEqualTo("İstifadə: /sil &lt;id&gt; &amp; mətn");
    }

    @Test
    void escapeHref_escapesAmpersandInUrl() {
        assertThat(TelegramHtml.escapeHref("https://example.com?a=1&b=2"))
                .isEqualTo("https://example.com?a=1&amp;b=2");
    }
}
