import java.util.*;

/**
 * Inverted index: token -> set of snippet ids.
 * A TreeMap keeps tokens sorted, so prefix search ("sor" -> sort, sorted)
 * is a range scan instead of a full scan.
 */
public class SearchIndex {
    private final TreeMap<String, Set<String>> index = new TreeMap<>();

    /** Step 1 of the algorithm: split text into lowercase tokens. */
    public static List<String> tokenize(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String t : text.toLowerCase().split("[^a-z0-9#+_]+"))
            if (!t.isEmpty()) out.add(t);
        return out;
    }

    public void clear() { index.clear(); }

    /** Step 2: index every token of a snippet. */
    public void add(Snippet s) {
        String all = s.title + " " + s.language + " " + s.tags + " " + s.description + " " + s.code;
        for (String t : tokenize(all))
            index.computeIfAbsent(t, k -> new HashSet<>()).add(s.id);
    }

    /**
     * Step 3: for each query term collect ids of all tokens starting with it
     * (prefix match), then intersect the sets (AND search).
     * Returns null when the query is empty (meaning "no restriction").
     */
    public Set<String> search(String query) {
        List<String> terms = tokenize(query);
        if (terms.isEmpty()) return null;
        Set<String> result = null;
        for (String term : terms) {
            Set<String> matches = new HashSet<>();
            for (Map.Entry<String, Set<String>> e : index.tailMap(term).entrySet()) {
                if (!e.getKey().startsWith(term)) break;
                matches.addAll(e.getValue());
            }
            if (result == null) result = matches; else result.retainAll(matches);
            if (result.isEmpty()) break;
        }
        return result;
    }
}
