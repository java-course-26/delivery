package src.main.java.delivery;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Часть симулятора: достаёт из файлов проекта исходный код одного метода. */
class SimSource {
    private final Path folder;
    private final Map<String, String[]> files = new HashMap<>();

    SimSource(Path folder) {
        this.folder = folder;
    }

    /** Что нашли в файле: код метода с комментарием, имена параметров, тело без комментариев. */
    static class Found {
        String code = "";
        String body = "";
        int line;
        int start;      // место в файле, где начинается тело функции
        List<String> params = new ArrayList<>();
    }

    Found find(String id) {
        int dot = id.indexOf('.'), open = id.indexOf('(');
        String cls = id.substring(0, dot);
        String name = id.substring(dot + 1, open);
        String types = id.substring(open + 1, id.length() - 1);
        String[] file = load(cls);
        String text = file[0], masked = file[1];
        Found found = new Found();
        Matcher m = Pattern.compile("\\b" + (name.equals("new") ? cls : name) + "\\s*\\(([^()]*)\\)\\s*\\{").matcher(masked);
        while (m.find()) {
            if (depth(masked, m.start()) != 1) continue;
            List<String> names = new ArrayList<>();
            if (!types.equals(types(m.group(1), names))) continue;
            int start = Math.max(masked.lastIndexOf('}', m.start()),
                    Math.max(masked.lastIndexOf(';', m.start()), masked.lastIndexOf('{', m.start()))) + 1;
            int end = m.end();
            for (int level = 1; level > 0 && end < masked.length(); end++) {
                if (masked.charAt(end) == '{') level++;
                if (masked.charAt(end) == '}') level--;
            }
            while (start < m.start() && (text.charAt(start) == '\n' || text.charAt(start) == '\r')) start++;
            // хвост комментария, который стоит на строке предыдущего метода, не берём
            found.code = dedent(text.substring(start, end));
            found.line = 1 + (int) text.substring(0, m.start()).chars().filter(ch -> ch == '\n').count();
            found.body = masked.substring(m.end(), end);
            found.params = names;
            found.start = m.end();
            // в конструкторе this(...) или super(...) должны остаться первыми
            Matcher first = Pattern.compile("\\s*(this|super)\\s*\\(").matcher(masked).region(m.end(), masked.length());
            if (first.lookingAt()) found.start = masked.indexOf(';', m.end()) + 1;
            return found;
        }
        return found;
    }

    /** Какие ещё методы проекта вызываются внутри (по тексту кода). */
    List<String> inner(String id, String body, List<String> allIds) {
        Set<String> result = new LinkedHashSet<>();
        String cls = id.substring(0, id.indexOf('.'));
        Matcher m = Pattern.compile("(?:\\bnew\\s+([A-Z]\\w*)|(?:\\b(\\w+)\\s*)?(\\.)\\s*(\\w+)|\\b(\\w+))\\s*\\(").matcher(body);
        while (m.find()) {
            String want = null;
            if (m.group(1) != null) want = m.group(1) + ".new(";
            else if (m.group(5) != null) want = cls + "." + m.group(5) + "(";
            String owner = m.group(2), method = m.group(4);
            for (String other : allIds) {
                boolean same;
                if (want != null) {
                    same = other.startsWith(want);
                } else if (owner != null && Character.isUpperCase(owner.charAt(0))) {
                    same = other.startsWith(owner + "." + method + "(");
                } else {
                    same = other.contains("." + method + "(") && isObjectClass(other);
                }
                if (same && !other.equals(id)) {
                    result.add(other.substring(0, other.indexOf('(')));
                    break;
                }
            }
        }
        return new ArrayList<>(result);
    }

    private static boolean isObjectClass(String id) {
        String c = id.substring(0, id.indexOf('.'));
        return !Arrays.asList("Menu", "Cart", "Promo", "Delivery", "Time", "Couriers", "Route", "Reviews", "Analytics").contains(c);
    }

    private String[] load(String cls) {
        return files.computeIfAbsent(cls, c -> {
            try {
                String text = new String(Files.readAllBytes(folder.resolve(c + ".java")), StandardCharsets.UTF_8);
                return new String[]{text, mask(text)};
            } catch (IOException e) {
                return new String[]{"", ""};
            }
        });
    }

    /** Заменить комментарии и строки пробелами, чтобы скобки внутри них не мешали. */
    private static String mask(String text) {
        Matcher m = Pattern.compile("/\\*[\\s\\S]*?\\*/|//[^\\n]*|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\])'").matcher(text);
        StringBuilder sb = new StringBuilder(text);
        while (m.find()) {
            for (int i = m.start(); i < m.end(); i++) {
                if (sb.charAt(i) != '\n') sb.setCharAt(i, ' ');
            }
        }
        return sb.toString();
    }

    private static int depth(String masked, int to) {
        int d = 0;
        for (int i = 0; i < to; i++) {
            if (masked.charAt(i) == '{') d++;
            if (masked.charAt(i) == '}') d--;
        }
        return d;
    }

    private static String types(String params, List<String> names) {
        if (params.trim().isEmpty()) return "";
        List<String> types = new ArrayList<>();
        for (String p : params.split(",")) {
            Matcher m = Pattern.compile("(?:final\\s+)?(.*?)(\\w+)", Pattern.DOTALL).matcher(p.trim());
            if (!m.matches()) return "?";
            types.add(m.group(1).replaceAll("\\s", ""));
            names.add(m.group(2));
        }
        return String.join(",", types);
    }

    private static String dedent(String code) {
        String[] lines = code.replace("\r", "").replace("\t", "    ").split("\n");
        int indent = 99;
        for (String l : lines) {
            if (!l.trim().isEmpty()) indent = Math.min(indent, l.length() - l.replaceAll("^ +", "").length());
        }
        StringBuilder sb = new StringBuilder();
        boolean started = false;
        for (String l : lines) {
            if (!started && l.trim().isEmpty()) continue;
            started = true;
            sb.append(l.length() >= indent ? l.substring(indent) : "").append('\n');
        }
        return sb.toString().replaceAll("\\s+$", "");
    }
}
