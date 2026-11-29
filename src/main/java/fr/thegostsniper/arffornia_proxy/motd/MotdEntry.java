package fr.thegostsniper.arffornia_proxy.motd;

import java.util.Map;

/**
 * One MOTD candidate: the second line of the server list entry, per language, plus an
 * optional first-line override (for seasonal styling).
 *
 * @param id       a short name, used in logs and in the preview command
 * @param schedule when the entry is active
 * @param priority among active entries, only the highest priority is kept (dated entries
 *                 default to 10, plain quotes to 0)
 * @param weight   relative chance among the kept entries (default 1)
 * @param headers  first line override per language code in MiniMessage, empty for the default header
 * @param lines    second line per language code ({@code en}, {@code fr}), MiniMessage
 */
public record MotdEntry(String id, Schedule schedule, int priority, int weight, Map<String, String> headers,
                        Map<String, String> lines) {

    public MotdEntry {
        headers = Map.copyOf(headers);
        lines = Map.copyOf(lines);
    }

    /** The line for {@code language}, else the fallback language, else any language. */
    public String lineFor(String language, String fallbackLanguage) {
        String line = pick(lines, language, fallbackLanguage);
        return line == null ? "" : line;
    }

    /** The header override for {@code language} (same fallback as {@link #lineFor}), or {@code null}. */
    public String headerFor(String language, String fallbackLanguage) {
        return pick(headers, language, fallbackLanguage);
    }

    static String pick(Map<String, String> byLanguage, String language, String fallbackLanguage) {
        String text = byLanguage.get(language);
        if (text == null) {
            text = byLanguage.get(fallbackLanguage);
        }
        if (text == null && !byLanguage.isEmpty()) {
            text = byLanguage.values().iterator().next();
        }
        return text;
    }
}
