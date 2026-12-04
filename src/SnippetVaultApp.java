import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Swing user interface for Snippet Vault. */
public class SnippetVaultApp extends JFrame {
    private final SnippetStore store = new SnippetStore(Paths.get("data"));
    private List<Snippet> shown = new ArrayList<>();
    private Snippet current;

    private final JTextField queryF = new JTextField(18), tagFilterF = new JTextField(10);
    private final JComboBox<String> langFilter = new JComboBox<>();
    private final JTextField titleF = new JTextField(), tagsF = new JTextField();
    private final JComboBox<String> langF = new JComboBox<>(
            new String[]{"Java", "Python", "C", "C++", "JavaScript", "SQL", "HTML/CSS", "Other"});
    private final JTextArea descA = new JTextArea(3, 20), codeA = new JTextArea(14, 40);
    private final JLabel status = new JLabel(" ");
    private JTable table;

    private final AbstractTableModel model = new AbstractTableModel() {
        final String[] cols = {"Title", "Language", "Tags", "Uses"};
        public int getRowCount() { return shown.size(); }
        public int getColumnCount() { return cols.length; }
        public String getColumnName(int c) { return cols[c]; }
        public Object getValueAt(int r, int c) {
            Snippet s = shown.get(r);
            switch (c) { case 0: return s.title; case 1: return s.language; case 2: return s.tags; default: return s.uses; }
        }
    };

    public SnippetVaultApp() {
        super("Snippet Vault - Developer Code Snippet Manager");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(6, 6));

        // ----- top: search bar -----
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        JButton searchB = new JButton("Search"), clearB = new JButton("Clear");
        top.add(new JLabel("Search:")); top.add(queryF);
        top.add(new JLabel("Language:")); top.add(langFilter);
        top.add(new JLabel("Tags:")); top.add(tagFilterF);
        top.add(searchB); top.add(clearB);
        add(top, BorderLayout.NORTH);

        // ----- left: results table -----
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            int r = table.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0 && r < shown.size()) { current = shown.get(r); fillForm(); }
        });
        JScrollPane left = new JScrollPane(table);
        left.setPreferredSize(new Dimension(380, 400));

        // ----- right: editor -----
        langF.setEditable(true);
        codeA.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        codeA.setTabSize(4);
        descA.setLineWrap(true); descA.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Title")); form.add(titleF);
        form.add(new JLabel("Language")); form.add(langF);
        form.add(new JLabel("Tags (comma separated)")); form.add(tagsF);

        JPanel descP = new JPanel(new BorderLayout());
        descP.setBorder(BorderFactory.createTitledBorder("Description"));
        descP.add(new JScrollPane(descA));
        JPanel codeP = new JPanel(new BorderLayout());
        codeP.setBorder(BorderFactory.createTitledBorder("Code"));
        codeP.add(new JScrollPane(codeA));
        JPanel mid = new JPanel(new BorderLayout(0, 6));
        mid.add(descP, BorderLayout.NORTH); mid.add(codeP, BorderLayout.CENTER);

        JButton newB = new JButton("New"), saveB = new JButton("Save"),
                delB = new JButton("Delete"), copyB = new JButton("Copy Code");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btns.add(newB); btns.add(saveB); btns.add(delB); btns.add(copyB);

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
        right.add(form, BorderLayout.NORTH); right.add(mid, BorderLayout.CENTER); right.add(btns, BorderLayout.SOUTH);

        add(new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right), BorderLayout.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(2, 8, 4, 8));
        add(status, BorderLayout.SOUTH);

        // ----- actions -----
        searchB.addActionListener(e -> doSearch());
        queryF.addActionListener(e -> doSearch());
        tagFilterF.addActionListener(e -> doSearch());
        clearB.addActionListener(e -> { queryF.setText(""); tagFilterF.setText(""); langFilter.setSelectedItem("All"); doSearch(); });
        newB.addActionListener(e -> newSnippet());
        saveB.addActionListener(e -> save());
        delB.addActionListener(e -> delete());
        copyB.addActionListener(e -> copy());

        refreshLanguages();
        doSearch();
        pack();
        setLocationRelativeTo(null);
    }

    private void refreshLanguages() {
        Object keep = langFilter.getSelectedItem();
        TreeSet<String> langs = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Snippet s : store.all()) langs.add(s.language);
        langFilter.removeAllItems();
        langFilter.addItem("All");
        langs.forEach(langFilter::addItem);
        langFilter.setSelectedItem(keep != null ? keep : "All");
    }

    private void doSearch() {
        shown = store.search(queryF.getText(), (String) langFilter.getSelectedItem(), tagFilterF.getText());
        model.fireTableDataChanged();
        status.setText(shown.size() + " snippet(s) found  |  " + store.all().size() + " total");
    }

    private void fillForm() {
        titleF.setText(current.title); langF.setSelectedItem(current.language);
        tagsF.setText(current.tags); descA.setText(current.description);
        codeA.setText(current.code); codeA.setCaretPosition(0);
    }

    private void newSnippet() {
        current = null; table.clearSelection();
        titleF.setText(""); tagsF.setText(""); descA.setText(""); codeA.setText("");
        langF.setSelectedIndex(0); titleF.requestFocus();
    }

    private void save() {
        String title = titleF.getText().trim(), code = codeA.getText();
        if (title.isEmpty() || code.trim().isEmpty()) {          // validation step from the flowchart
            JOptionPane.showMessageDialog(this, "Title and code are required.", "Invalid input", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean isNew = current == null;
        Snippet s = isNew ? new Snippet() : current;
        s.title = title;
        s.language = String.valueOf(langF.getSelectedItem()).trim();
        s.tags = tagsF.getText().trim();
        s.description = descA.getText().trim();
        s.code = code;
        if (isNew) store.add(s); else store.update(s);
        refreshLanguages(); doSearch();
        status.setText("Saved: " + title);
    }

    private void delete() {
        if (current == null) { status.setText("Select a snippet to delete."); return; }
        int ok = JOptionPane.showConfirmDialog(this, "Delete '" + current.title + "'?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        store.delete(current);
        newSnippet(); refreshLanguages(); doSearch();
    }

    private void copy() {
        if (codeA.getText().trim().isEmpty()) return;
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(codeA.getText()), null);
        if (current != null) { store.recordUse(current); table.repaint(); }
        status.setText("Code copied to clipboard.");
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> new SnippetVaultApp().setVisible(true));
    }
}
