import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** File-based storage (data/snippets.db), search + usage logging (data/vault.log). */
public class SnippetStore {
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Path dataFile, logFile;
    private final List<Snippet> snippets = new ArrayList<>();
    private final SearchIndex index = new SearchIndex();

    public SnippetStore(Path dir) {
        try { Files.createDirectories(dir); } catch (IOException ignored) { }
        dataFile = dir.resolve("snippets.db");
        logFile = dir.resolve("vault.log");
        load();
    }

    // ---------- CRUD ----------
    public List<Snippet> all() { return snippets; }

    public void add(Snippet s) {
        s.id = UUID.randomUUID().toString().substring(0, 8);
        s.created = LocalDateTime.now().format(TS);
        snippets.add(s);
        commit("CREATE id=" + s.id + " title=" + s.title);
    }

    public void update(Snippet s) { commit("UPDATE id=" + s.id + " title=" + s.title); }

    public void delete(Snippet s) {
        snippets.remove(s);
        commit("DELETE id=" + s.id + " title=" + s.title);
    }

    public void recordUse(Snippet s) {
        s.uses++;
        commit("USE id=" + s.id + " title=" + s.title + " uses=" + s.uses);
    }

    // ---------- Search ----------
    public List<Snippet> search(String query, String language, String tagText) {
        Set<String> ids = index.search(query);                    // inverted-index lookup
        List<String> wanted = Arrays.stream(tagText == null ? new String[0] : tagText.split(","))
                .map(t -> t.trim().toLowerCase()).filter(t -> !t.isEmpty()).collect(Collectors.toList());
        List<Snippet> res = snippets.stream()
                .filter(s -> ids == null || ids.contains(s.id))
                .filter(s -> language == null || language.equals("All") || s.language.equalsIgnoreCase(language))
                .filter(s -> {
                    String have = "," + s.tags.toLowerCase().replace(" ", "") + ",";
                    return wanted.stream().allMatch(t -> have.contains("," + t.replace(" ", "") + ","));
                })
                .sorted(Comparator.comparingInt((Snippet s) -> -s.uses).thenComparing(s -> s.title.toLowerCase()))
                .collect(Collectors.toList());
        log("SEARCH q='" + query + "' lang=" + language + " tags='" + tagText + "' results=" + res.size());
        return res;
    }

    // ---------- Persistence ----------
    private void commit(String logLine) { save(); rebuildIndex(); log(logLine); }

    private void rebuildIndex() { index.clear(); snippets.forEach(index::add); }

    private void save() {
        List<String> lines = new ArrayList<>();
        for (Snippet s : snippets)
            lines.add(String.join("\t", s.id, esc(s.title), esc(s.language), esc(s.tags),
                    esc(s.description), esc(s.code), String.valueOf(s.uses), s.created));
        try { Files.write(dataFile, lines, StandardCharsets.UTF_8); }
        catch (IOException e) { System.err.println("Save failed: " + e.getMessage()); }
    }

    private void load() {
        if (!Files.exists(dataFile)) { seed(); return; }
        try {
            for (String line : Files.readAllLines(dataFile, StandardCharsets.UTF_8)) {
                String[] f = line.split("\t", -1);
                if (f.length < 8) continue;
                Snippet s = new Snippet();
                s.id = f[0]; s.title = unesc(f[1]); s.language = unesc(f[2]); s.tags = unesc(f[3]);
                s.description = unesc(f[4]); s.code = unesc(f[5]);
                s.uses = Integer.parseInt(f[6]); s.created = f[7];
                snippets.add(s);
            }
        } catch (IOException | NumberFormatException e) { System.err.println("Load failed: " + e.getMessage()); }
        rebuildIndex();
    }

    private void seed() {
        add(make("Binary Search", "Java", "algorithm, search", "Iterative binary search on a sorted int array.",
                "static int binarySearch(int[] a, int key) {\n    int lo = 0, hi = a.length - 1;\n    while (lo <= hi) {\n        int mid = (lo + hi) >>> 1;\n        if (a[mid] == key) return mid;\n        if (a[mid] < key) lo = mid + 1; else hi = mid - 1;\n    }\n    return -1;\n}"));
        add(make("Reverse a String", "Python", "string, utility", "Reverse a string using slicing.", "def reverse(s):\n    return s[::-1]"));
        add(make("Select with JOIN", "SQL", "database, query", "Basic inner join of two tables.",
                "SELECT s.name, c.title\nFROM students s\nJOIN courses c ON s.course_id = c.id;"));
    }

    private static Snippet make(String t, String l, String tags, String d, String c) {
        Snippet s = new Snippet(); s.title = t; s.language = l; s.tags = tags; s.description = d; s.code = c; return s;
    }

    private void log(String msg) {
        try {
            Files.write(logFile, Collections.singletonList("[" + LocalDateTime.now().format(TS) + "] " + msg),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) { }
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\r", "").replace("\n", "\\n");
    }

    private static String unesc(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 'n' ? '\n' : n == 't' ? '\t' : n);
            } else sb.append(c);
        }
        return sb.toString();
    }
}
