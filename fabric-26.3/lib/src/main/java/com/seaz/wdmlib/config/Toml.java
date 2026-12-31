package com.seaz.wdmlib.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of TOML that Forge's config files use: tables, comments, strings, numbers, booleans and lists. Keys come
 * out as full paths ("round.minutes"), so files written by the Forge versions of the mods can be read as they are.
 */
public final class Toml {

    private final String text;
    private int at;

    private Toml(String text) {
        this.text = text;
    }

    /** Every value under its full path; throws IllegalArgumentException with the line of the first mistake. */
    public static Map<String, Object> parse(String text) {
        return new Toml(text).readAll();
    }

    /** The same, table by table; what stands before the first table is under "". */
    public static Map<String, Map<String, Object>> parseTables(String text) {
        Map<String, Map<String, Object>> tables = new LinkedHashMap<>();

        for (Map.Entry<String, Object> entry : parse(text).entrySet()) {
            int dot = entry.getKey().lastIndexOf('.');
            String table = dot < 0 ? "" : entry.getKey().substring(0, dot);
            tables.computeIfAbsent(table, name -> new LinkedHashMap<>())
                    .put(entry.getKey().substring(dot + 1), entry.getValue());
        }

        return tables;
    }

    private Map<String, Object> readAll() {
        Map<String, Object> values = new LinkedHashMap<>();
        String table = "";

        while (skipToContent()) {
            if (peek() == '[') {
                at++;
                table = readPath(']') + ".";
                expect(']');
            } else {
                readEntry(table, values);
            }
        }

        return values;
    }

    /** One "key = value"; the entries of a table on one line, { a = 1, b = 2 }, get the names they have in a [table]. */
    private void readEntry(String table, Map<String, Object> values) {
        String key = table + readPath('=');
        expect('=');
        skipBlanks();

        if (peek() != '{') {
            values.put(key, readValue());
            return;
        }

        expect('{');

        while (true) {
            skipBlanks();
            char c = peek();

            if (c == '}') {
                at++;
                return;
            }

            if (c == ',') {
                at++;
            } else {
                readEntry(key + ".", values);
            }
        }
    }

    /** Moves past spaces, line ends and comments; false at the end of the text. */
    private boolean skipToContent() {
        while (at < text.length()) {
            char c = text.charAt(at);

            if (c == '#') {
                skipLine();
            } else if (Character.isWhitespace(c) || c == '\uFEFF') {
                at++;
            } else {
                return true;
            }
        }

        return false;
    }

    private void skipLine() {
        while (at < text.length() && text.charAt(at) != '\n') {
            at++;
        }
    }

    private void skipBlanks() {
        while (at < text.length() && (text.charAt(at) == ' ' || text.charAt(at) == '\t')) {
            at++;
        }
    }

    private String readPath(char end) {
        StringBuilder path = new StringBuilder();

        while (true) {
            skipBlanks();
            char c = peek();

            if (c == end) {
                return path.toString();
            }

            if (c == '"' || c == '\'') {
                path.append(readString());
            } else if (c == '\n') {
                throw error("a key without a value");
            } else {
                path.append(c);
                at++;
            }
        }
    }

    private Object readValue() {
        char c = peek();

        if (c == '"' || c == '\'') {
            return readString();
        }

        if (c == '[') {
            return readList();
        }

        int start = at;

        while (at < text.length() && ",]}#\r\n".indexOf(text.charAt(at)) < 0) {
            at++;
        }

        return readPlain(text.substring(start, at).trim());
    }

    private Object readPlain(String word) {
        if (word.equals("true") || word.equals("false")) {
            return Boolean.valueOf(word);
        }

        String number = word.replace("_", "");

        try {
            long whole = Long.parseLong(number);

            if (whole == (int) whole) {
                return (int) whole;
            }

            return whole;
        } catch (NumberFormatException notWhole) {
            try {
                return Double.parseDouble(number);
            } catch (NumberFormatException notNumber) {
                throw error("cannot read the value " + word);
            }
        }
    }

    private List<Object> readList() {
        List<Object> list = new ArrayList<>();
        expect('[');

        while (true) {
            if (!skipToContent()) {
                throw error("a list without an end");
            }

            char c = peek();

            if (c == ']') {
                at++;
                return list;
            }

            if (c == ',') {
                at++;
            } else {
                list.add(readValue());
            }
        }
    }

    private String readString() {
        char quote = peek();
        at++;
        StringBuilder result = new StringBuilder();

        while (true) {
            char c = peek();
            at++;

            if (c == quote) {
                return result.toString();
            }

            if (c == '\\' && quote == '"') {
                result.append(readEscape());
            } else {
                result.append(c);
            }
        }
    }

    private char readEscape() {
        char c = peek();
        at++;

        return switch (c) {
            case 'n' -> '\n';
            case 't' -> '\t';
            case 'r' -> '\r';
            case 'u' -> {
                char code = (char) Integer.parseInt(text.substring(at, at + 4), 16);
                at += 4;
                yield code;
            }
            default -> c;
        };
    }

    private char peek() {
        if (at >= text.length()) {
            throw error("the file ends too early");
        }

        return text.charAt(at);
    }

    private void expect(char wanted) {
        if (peek() != wanted) {
            throw error("expected " + wanted);
        }

        at++;
    }

    private IllegalArgumentException error(String what) {
        long line = text.substring(0, Math.min(at, text.length())).chars().filter(c -> c == '\n').count() + 1;
        return new IllegalArgumentException("line " + line + ": " + what);
    }

    /** One value as it stands in a file. */
    public static String write(Object value) {
        if (value instanceof List<?> list) {
            return "[" + String.join(", ", list.stream().map(Toml::write).toList()) + "]";
        }

        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }

        String escaped = String.valueOf(value).replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                .replace("\r", "\\r").replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }
}
