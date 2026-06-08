package az.aladdin.announcementparser.telegram;

public final class TelegramHtml {

    private TelegramHtml() {}

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    public static String escapeHref(String url) {
        if (url == null) {
            return "";
        }
        return url.replace("&", "&amp;");
    }
}
