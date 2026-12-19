// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A very small JSON reader/writer (no libraries, same code on the phone and in the tests). Numbers are Double. */
public final class Json {
    private final String s;
    private int i;

    private Json(String s) {
        this.s = s;
    }

    public static Object parse(String text) {
        Json j = new Json(text == null ? "" : text);
        j.ws();
        Object v = j.value();
        j.ws();
        if (j.i != j.s.length()) throw new IllegalArgumentException("extra text at " + j.i);
        return v;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> obj(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : new LinkedHashMap<String, Object>();
    }

    @SuppressWarnings("unchecked")
    public static List<Object> arr(Object o) {
        return o instanceof List ? (List<Object>) o : new ArrayList<Object>();
    }

    public static String str(Map<String, Object> m, String k, String d) {
        Object o = m.get(k);
        return o instanceof String ? (String) o : d;
    }

    public static double num(Map<String, Object> m, String k, double d) {
        Object o = m.get(k);
        return o instanceof Number ? ((Number) o).doubleValue() : d;
    }

    public static boolean bool(Map<String, Object> m, String k, boolean d) {
        Object o = m.get(k);
        return o instanceof Boolean ? (Boolean) o : d;
    }

    private void ws() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    private char peek() {
        if (i >= s.length()) throw new IllegalArgumentException("unexpected end");
        return s.charAt(i);
    }

    private Object value() {
        char c = peek();
        if (c == '{') return object();
        if (c == '[') return array();
        if (c == '"') return string();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        return number();
    }

    private Map<String, Object> object() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        i++;
        ws();
        if (peek() == '}') { i++; return m; }
        while (true) {
            ws();
            String k = string();
            ws();
            if (peek() != ':') throw new IllegalArgumentException("':' expected at " + i);
            i++;
            ws();
            m.put(k, value());
            ws();
            char c = peek();
            i++;
            if (c == '}') return m;
            if (c != ',') throw new IllegalArgumentException("',' or '}' expected at " + (i - 1));
        }
    }

    private List<Object> array() {
        List<Object> a = new ArrayList<Object>();
        i++;
        ws();
        if (peek() == ']') { i++; return a; }
        while (true) {
            ws();
            a.add(value());
            ws();
            char c = peek();
            i++;
            if (c == ']') return a;
            if (c != ',') throw new IllegalArgumentException("',' or ']' expected at " + (i - 1));
        }
    }

    private String string() {
        if (peek() != '"') throw new IllegalArgumentException("string expected at " + i);
        i++;
        StringBuilder b = new StringBuilder();
        while (true) {
            char c = peek();
            i++;
            if (c == '"') return b.toString();
            if (c != '\\') { b.append(c); continue; }
            char e = peek();
            i++;
            switch (e) {
                case 'n': b.append('\n'); break;
                case 't': b.append('\t'); break;
                case 'r': b.append('\r'); break;
                case 'b': b.append('\b'); break;
                case 'f': b.append('\f'); break;
                case 'u':
                    if (i + 4 > s.length()) throw new IllegalArgumentException("bad \\u escape");
                    b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    i += 4;
                    break;
                default: b.append(e);
            }
        }
    }

    private Double number() {
        int st = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (st == i) throw new IllegalArgumentException("value expected at " + i);
        return Double.valueOf(s.substring(st, i));
    }

    public static String write(Object v) {
        StringBuilder b = new StringBuilder();
        w(b, v, 0, false);
        return b.toString();
    }

    public static String pretty(Object v) {
        StringBuilder b = new StringBuilder();
        w(b, v, 0, true);
        return b.toString();
    }

    private static void nl(StringBuilder b, int d, boolean p) {
        if (!p) return;
        b.append('\n');
        for (int k = 0; k < d; k++) b.append("  ");
    }

    @SuppressWarnings("unchecked")
    private static void w(StringBuilder b, Object v, int d, boolean p) {
        if (v == null) b.append("null");
        else if (v instanceof String) q(b, (String) v);
        else if (v instanceof Boolean) b.append(v.toString());
        else if (v instanceof Number) {
            double x = ((Number) v).doubleValue();
            if (x == Math.rint(x) && Math.abs(x) < 1e15) b.append((long) x);
            else b.append(Double.toString(Math.round(x * 100000.0) / 100000.0));
        } else if (v instanceof Map) {
            Map<String, Object> m = (Map<String, Object>) v;
            if (m.isEmpty()) { b.append("{}"); return; }
            b.append('{');
            boolean first = true;
            for (Map.Entry<String, Object> e : m.entrySet()) {
                if (!first) b.append(',');
                first = false;
                nl(b, d + 1, p);
                q(b, e.getKey());
                b.append(p ? ": " : ":");
                w(b, e.getValue(), d + 1, p);
            }
            nl(b, d, p);
            b.append('}');
        } else if (v instanceof List) {
            List<Object> a = (List<Object>) v;
            if (a.isEmpty()) { b.append("[]"); return; }
            b.append('[');
            for (int k = 0; k < a.size(); k++) {
                if (k > 0) b.append(',');
                nl(b, d + 1, p);
                w(b, a.get(k), d + 1, p);
            }
            nl(b, d, p);
            b.append(']');
        } else q(b, v.toString());
    }

    private static void q(StringBuilder b, String s) {
        b.append('"');
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        b.append('"');
    }
}
