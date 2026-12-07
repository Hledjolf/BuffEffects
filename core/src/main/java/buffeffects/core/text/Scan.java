package buffeffects.core.text;

import java.util.ArrayList;
import java.util.List;

/**
 * The core's text checks, written by hand: regular expressions differ from language to language, and these don't.
 * Letters and digits are ASCII only.
 */
public final class Scan {
    private Scan() {
    }

    private static boolean digit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean lower(char c) {
        return c >= 'a' && c <= 'z';
    }

    private static boolean upper(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean mark(char c) {
        return c == '_' || c == '.' || c == '-';
    }

    /** An effect's id, a category or a game's name: one or more lower-case letters, digits, '_', '.', '-'. */
    public static boolean isId(String s) {
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            if (!lower(c) && !digit(c) && !mark(c)) return false;
        }
        return !s.isEmpty();
    }

    /** A mod's id: {@code Group:Name}, each of letters, digits, '_', '.', '-'; or {@code default}. */
    public static boolean isModId(String s) {
        if (s.equals("default")) return true;
        int colon = s.indexOf(':');
        if (colon <= 0 || colon == s.length() - 1) return false;
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            if (k != colon && !lower(c) && !upper(c) && !digit(c) && !mark(c)) return false;
        }
        return true;
    }

    /** A CommandDeck fact's name: a lower-case letter, then lower-case letters, digits and '_'. */
    public static boolean isKey(String s) {
        if (s.isEmpty() || !lower(s.charAt(0))) return false;
        for (int k = 1; k < s.length(); k++) {
            char c = s.charAt(k);
            if (!lower(c) && !digit(c) && c != '_') return false;
        }
        return true;
    }

    /** {@code <namespace>:<name>}, as CommandDeck writes its kinds and groups: lower case, '/' allowed in the name. */
    public static boolean isNamespaced(String s) {
        int colon = s.indexOf(':');
        if (colon <= 0 || colon == s.length() - 1 || !isKey(s.substring(0, colon))) return false;
        for (int k = colon + 1; k < s.length(); k++) {
            char c = s.charAt(k);
            if (!lower(c) && !digit(c) && !mark(c) && c != '/') return false;
        }
        return true;
    }

    /** {@code #RRGGBB}; with {@code shortToo}, {@code #RGB} as well. */
    public static boolean isColor(String s, boolean shortToo) {
        if (!(s.length() == 7 || (shortToo && s.length() == 4)) || s.charAt(0) != '#') return false;
        for (int k = 1; k < s.length(); k++) {
            char c = s.charAt(k);
            if (!digit(c) && !(c >= 'a' && c <= 'f') && !(c >= 'A' && c <= 'F')) return false;
        }
        return true;
    }

    /** {@code MAJOR.MINOR} as two numbers, each of 1 to 9 digits; null for anything else. */
    public static int[] version(String s) {
        int dot = s.indexOf('.');
        if (dot < 0) return null;
        int major = number(s, 0, dot);
        int minor = number(s, dot + 1, s.length());
        return major < 0 || minor < 0 ? null : new int[] {major, minor};
    }

    private static int number(String s, int from, int to) {
        if (to <= from || to - from > 9) return -1;
        int v = 0;
        for (int k = from; k < to; k++) {
            if (!digit(s.charAt(k))) return -1;
            v = v * 10 + (s.charAt(k) - '0');
        }
        return v;
    }

    /** The words of a line, at runs of spaces, tabs and line ends. */
    public static List<String> words(String s) {
        List<String> out = new ArrayList<>();
        int from = -1;
        for (int k = 0; k <= s.length(); k++) {
            boolean gap = k == s.length() || s.charAt(k) == ' ' || (s.charAt(k) >= '\t' && s.charAt(k) <= '\r');
            if (gap && from >= 0) {
                out.add(s.substring(from, k));
                from = -1;
            } else if (!gap && from < 0) {
                from = k;
            }
        }
        return out;
    }

    /** The pieces between each {@code sep}, trimmed, without the blank ones. {@code sep} isn't empty. */
    public static List<String> pieces(String s, String sep) {
        List<String> out = new ArrayList<>();
        int from = 0;
        while (from <= s.length()) {
            int to = s.indexOf(sep, from);
            if (to < 0) to = s.length();
            String piece = s.substring(from, to).trim();
            if (!piece.isBlank()) out.add(piece);
            from = to + sep.length();
        }
        return out;
    }
}
