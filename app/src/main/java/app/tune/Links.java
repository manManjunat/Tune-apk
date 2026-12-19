package app.tune;

import java.util.regex.*;

final class Links {
    private static final Pattern VIDEO = Pattern.compile(
        "(?i)^(?:https?://)?(?:(?:www\\.)?youtu\\.be/|(?:(?:www|music|m)\\.)?youtube\\.com/" +
        "(?:watch\\?(?:[^&#\\s]*&)*v=|(?:shorts|live|embed)/))([a-z0-9_-]{11})(?:[?&#/].*)?$");

    static String normalize(String text) {
        if (text.length() > 2048) return null;
        Matcher match = VIDEO.matcher(text.trim());
        return match.matches() ? "https://www.youtube.com/watch?v=" + match.group(1) : null;
    }
}
