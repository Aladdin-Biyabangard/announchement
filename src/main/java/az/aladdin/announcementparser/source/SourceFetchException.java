package az.aladdin.announcementparser.source;

public class SourceFetchException extends RuntimeException {

    private final String url;
    private final int statusCode;
    private final boolean cloudflareBlock;

    public SourceFetchException(String url, int statusCode, boolean cloudflareBlock, String message) {
        super(message);
        this.url = url;
        this.statusCode = statusCode;
        this.cloudflareBlock = cloudflareBlock;
    }

    public String url() {
        return url;
    }

    public int statusCode() {
        return statusCode;
    }

    public boolean cloudflareBlock() {
        return cloudflareBlock;
    }
}
