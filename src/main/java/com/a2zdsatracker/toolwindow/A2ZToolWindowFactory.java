package com.a2zdsatracker.toolwindow;

import com.a2zdsatracker.model.Problem;
import com.a2zdsatracker.model.Topic;
import com.a2zdsatracker.service.ProblemRepository;
import com.intellij.icons.AllIcons;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.Disposer;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.CheckboxTree;
import com.intellij.ui.CheckboxTreeBase;
import com.intellij.ui.CheckboxTreeListener;
import com.intellij.ui.CheckedTreeNode;
import com.intellij.ui.DocumentAdapter;
import com.intellij.ui.JBColor;
import com.intellij.ui.SearchTextField;
import com.intellij.ui.SimpleColoredComponent;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import com.intellij.util.ui.JBUI;
import com.intellij.util.ui.tree.TreeUtil;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class A2ZToolWindowFactory implements ToolWindowFactory {

    private static final String TAG_GAP = "   ";

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        ProblemRepository repository = ProblemRepository.getInstance();
        List<Problem> allProblems = repository.getAll();

        // ---------- Header (Progress + Difficulty Breakdown) ----------
        JPanel headerPanel = new JPanel(new BorderLayout(0, 6));
        headerPanel.setBorder(JBUI.Borders.empty(10, 12, 6, 12));

        JBLabel progressLabel = new JBLabel();
        progressLabel.setFont(progressLabel.getFont().deriveFont(Font.BOLD));
        JProgressBar progressBar = new JProgressBar(0, Math.max(1, allProblems.size()));
        progressBar.setStringPainted(false);

        JPanel breakdownPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        breakdownPanel.setBorder(JBUI.Borders.emptyTop(2));
        JBLabel easyLabel = new JBLabel();
        JBLabel mediumLabel = new JBLabel();
        JBLabel hardLabel = new JBLabel();
        easyLabel.setForeground(difficultyColor("Easy"));
        mediumLabel.setForeground(difficultyColor("Medium"));
        hardLabel.setForeground(difficultyColor("Hard"));
        breakdownPanel.add(easyLabel);
        breakdownPanel.add(mediumLabel);
        breakdownPanel.add(hardLabel);

        JPanel progressTop = new JPanel(new BorderLayout(0, 4));
        progressTop.add(progressLabel, BorderLayout.NORTH);
        progressTop.add(progressBar, BorderLayout.CENTER);
        progressTop.add(breakdownPanel, BorderLayout.SOUTH);
        headerPanel.add(progressTop, BorderLayout.NORTH);

        // ---------- Search & Filter Toolbar ----------
        SearchTextField searchField = new SearchTextField(false);
        searchField.getTextEditor().getEmptyText().setText("Search problems or topics...");

        ComboBox<String> difficultyFilter = new ComboBox<>(new String[]{"All", "Easy", "Medium", "Hard"});
        ComboBox<String> statusFilter = new ComboBox<>(new String[]{"All", "Unsolved", "Solved"});

        JButton randomBtn = createIconButton(AllIcons.Actions.Refresh, "Pick random unsolved problem");
        JButton expandBtn = createIconButton(AllIcons.Actions.Expandall, "Expand all");
        JButton collapseBtn = createIconButton(AllIcons.Actions.Collapseall, "Collapse all");

        JPanel filterRow = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = JBUI.insets(4, 0, 0, 4);
        gbc.gridy = 0;

        gbc.gridx = 0;
        gbc.weightx = 0.5;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        filterRow.add(difficultyFilter, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.5;
        filterRow.add(statusFilter, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        filterRow.add(randomBtn, gbc);

        gbc.gridx = 3;
        filterRow.add(expandBtn, gbc);

        gbc.gridx = 4;
        gbc.insets = JBUI.insets(4, 0, 0, 0);
        filterRow.add(collapseBtn, gbc);

        JPanel controlsPanel = new JPanel(new BorderLayout(0, 4));
        controlsPanel.setBorder(JBUI.Borders.emptyTop(6));
        controlsPanel.add(searchField, BorderLayout.NORTH);
        controlsPanel.add(filterRow, BorderLayout.CENTER);
        headerPanel.add(controlsPanel, BorderLayout.SOUTH);

        // ---------- Tree ----------
        CheckedTreeNode root = buildTreeRoot(allProblems, "", "All", "All");
        CheckboxTreeBase.CheckPolicy checkPolicy = new CheckboxTreeBase.CheckPolicy(true, true, true, false);
        CheckboxTree tree = new CheckboxTree(new TrackerCellRenderer(), root, checkPolicy);
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);

        Runnable refreshProgress = () -> {
            int total = allProblems.size();
            long solved = 0;
            int easyTotal = 0, easySolved = 0;
            int medTotal = 0, medSolved = 0;
            int hardTotal = 0, hardSolved = 0;

            for (Problem p : allProblems) {
                boolean isSolved = p.isSolved();
                if (isSolved) solved++;
                String diff = p.getDifficulty();
                if ("Easy".equalsIgnoreCase(diff)) {
                    easyTotal++;
                    if (isSolved) easySolved++;
                } else if ("Medium".equalsIgnoreCase(diff)) {
                    medTotal++;
                    if (isSolved) medSolved++;
                } else if ("Hard".equalsIgnoreCase(diff)) {
                    hardTotal++;
                    if (isSolved) hardSolved++;
                }
            }

            progressBar.setMaximum(Math.max(1, total));
            progressBar.setValue((int) solved);
            int percent = total == 0 ? 0 : (int) (solved * 100 / total);
            progressLabel.setText(solved + " / " + total + " solved (" + percent + "%)");
            easyLabel.setText("Easy: " + easySolved + "/" + easyTotal);
            mediumLabel.setText("Med: " + medSolved + "/" + medTotal);
            hardLabel.setText("Hard: " + hardSolved + "/" + hardTotal);
        };
        refreshProgress.run();

        final boolean[] isRebuilding = {false};

        Runnable rebuildTree = () -> {
            isRebuilding[0] = true;
            try {
                String query = searchField.getText();
                String diff = (String) difficultyFilter.getSelectedItem();
                String status = (String) statusFilter.getSelectedItem();

                CheckedTreeNode newRoot = buildTreeRoot(allProblems, query, diff, status);
                ((DefaultTreeModel) tree.getModel()).setRoot(newRoot);

                boolean filtering = (query != null && !query.isBlank())
                        || !"All".equals(diff)
                        || !"All".equals(status);
                if (filtering) {
                    TreeUtil.expandAll(tree);
                }
            } finally {
                isRebuilding[0] = false;
            }
        };

        Runnable syncFromRepository = () -> {
            if (!isRebuilding[0]) {
                syncTreeNodesFromModel((TreeNode) tree.getModel().getRoot());
                refreshProgress.run();
                tree.repaint();
            }
        };

        repository.addChangeListener(syncFromRepository);

        tree.addCheckboxTreeListener(new CheckboxTreeListener() {
            @Override
            public void nodeStateChanged(@NotNull CheckedTreeNode node) {
                if (isRebuilding[0]) return;
                if (node instanceof ProblemNode problemNode) {
                    repository.markSolved(problemNode.getProblem(), node.isChecked());
                    refreshProgress.run();
                    tree.repaint();
                }
            }
        });

        // Search & filter listeners
        searchField.addDocumentListener(new DocumentAdapter() {
            @Override
            protected void textChanged(@NotNull DocumentEvent e) {
                rebuildTree.run();
            }
        });
        difficultyFilter.addActionListener(e -> rebuildTree.run());
        statusFilter.addActionListener(e -> rebuildTree.run());

        expandBtn.addActionListener(e -> TreeUtil.expandAll(tree));
        collapseBtn.addActionListener(e -> TreeUtil.collapseAll(tree, 0));

        randomBtn.addActionListener(e -> {
            List<ProblemNode> candidates = new ArrayList<>();
            collectProblemNodes((TreeNode) tree.getModel().getRoot(), candidates, true);
            if (candidates.isEmpty()) {
                Messages.showInfoMessage(project, "No unsolved problems match the current filter!", "DSA Sheet Tracker");
                return;
            }
            ProblemNode chosen = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
            TreePath path = new TreePath(chosen.getPath());
            tree.expandPath(path.getParentPath());
            tree.setSelectionPath(path);
            tree.scrollPathToVisible(path);
            ProblemLinkPopup.show(project, chosen.getProblem(), repository, tree);
        });

        // Mouse & keyboard interactions
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowContextMenu(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowContextMenu(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2) {
                    Object selectedNode = tree.getLastSelectedPathComponent();
                    if (selectedNode instanceof ProblemNode problemNode) {
                        ProblemLinkPopup.show(project, problemNode.getProblem(), repository, tree);
                    }
                }
            }

            private void maybeShowContextMenu(MouseEvent e) {
                if (!e.isPopupTrigger()) return;
                int row = tree.getRowForLocation(e.getX(), e.getY());
                if (row < 0) return;
                TreePath path = tree.getPathForRow(row);
                if (path == null) return;
                tree.setSelectionPath(path);
                if (path.getLastPathComponent() instanceof ProblemNode problemNode) {
                    showProblemContextMenu(project, problemNode, repository, tree, e.getX(), e.getY());
                }
            }
        });

        tree.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    Object selectedNode = tree.getLastSelectedPathComponent();
                    if (selectedNode instanceof ProblemNode problemNode) {
                        e.consume();
                        ProblemLinkPopup.show(project, problemNode.getProblem(), repository, tree);
                    }
                }
            }
        });

        tree.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = tree.getRowForLocation(e.getX(), e.getY());
                if (row < 0) {
                    tree.setCursor(Cursor.getDefaultCursor());
                    tree.setToolTipText(null);
                    return;
                }
                TreePath path = tree.getPathForRow(row);
                if (path == null) {
                    tree.setCursor(Cursor.getDefaultCursor());
                    tree.setToolTipText(null);
                    return;
                }
                Rectangle bounds = tree.getRowBounds(row);
                boolean overCheckbox = bounds != null && e.getX() < bounds.x + 20;
                Object node = path.getLastPathComponent();

                if (node instanceof ProblemNode pn && !overCheckbox) {
                    tree.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    String notePreview = (pn.getProblem().getNotes() != null && !pn.getProblem().getNotes().isBlank())
                            ? " | Note: " + pn.getProblem().getNotes()
                            : "";
                    tree.setToolTipText("Double-click or Enter for links • Right-click for options" + notePreview);
                } else {
                    tree.setCursor(Cursor.getDefaultCursor());
                    tree.setToolTipText(null);
                }
            }
        });

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(new JBScrollPane(tree), BorderLayout.CENTER);

        ContentFactory contentFactory = ContentFactory.getInstance();
        Content content = contentFactory.createContent(mainPanel, "", false);
        Disposable contentDisposable = () -> repository.removeChangeListener(syncFromRepository);
        Disposer.register(content, contentDisposable);
        toolWindow.getContentManager().addContent(content);
    }

    private static JButton createIconButton(Icon icon, String tooltip) {
        JButton btn = new JButton(icon);
        btn.setToolTipText(tooltip);
        btn.setFocusable(false);
        btn.setPreferredSize(JBUI.size(28, 28));
        return btn;
    }

    private static void showProblemContextMenu(Project project, ProblemNode problemNode,
                                               ProblemRepository repository, CheckboxTree tree,
                                               int x, int y) {
        Problem problem = problemNode.getProblem();
        JPopupMenu menu = new JPopupMenu();

        JMenuItem openLinksItem = new JMenuItem("Open Links...", AllIcons.Ide.External_link_arrow);
        openLinksItem.addActionListener(e -> ProblemLinkPopup.show(project, problem, repository, tree));
        menu.add(openLinksItem);

        List<ProblemLinkPopup.LinkItem> links = ProblemLinkPopup.collectLinks(problem);
        if (!links.isEmpty()) {
            menu.addSeparator();
            for (ProblemLinkPopup.LinkItem link : links) {
                JMenuItem item = new JMenuItem("Open " + link.name, link.icon);
                item.addActionListener(e -> BrowserUtil.browse(link.url));
                menu.add(item);
            }
        }

        menu.addSeparator();

        JMenuItem toggleSolved = new JMenuItem(
                problem.isSolved() ? "Mark as Unsolved" : "Mark as Solved",
                problem.isSolved() ? AllIcons.Actions.Cancel : AllIcons.Actions.Checked
        );
        toggleSolved.addActionListener(e -> repository.markSolved(problem, !problem.isSolved()));
        menu.add(toggleSolved);

        boolean hasNotes = problem.getNotes() != null && !problem.getNotes().isBlank();
        JMenuItem notesItem = new JMenuItem(hasNotes ? "Edit Notes..." : "Add Notes...", AllIcons.Actions.Edit);
        notesItem.addActionListener(e -> new NoteDialog(project, problem, repository).show());
        menu.add(notesItem);

        menu.show(tree, x, y);
    }

    private static void syncTreeNodesFromModel(TreeNode node) {
        if (node instanceof ProblemNode pn) {
            pn.setChecked(pn.getProblem().isSolved());
            return;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            syncTreeNodesFromModel(node.getChildAt(i));
        }
    }

    private static void collectProblemNodes(TreeNode node, List<ProblemNode> out, boolean unsolvedOnly) {
        if (node instanceof ProblemNode pn) {
            if (!unsolvedOnly || !pn.getProblem().isSolved()) {
                out.add(pn);
            }
            return;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            collectProblemNodes(node.getChildAt(i), out, unsolvedOnly);
        }
    }

    // ---------- Cell Renderer ----------

    private static class TrackerCellRenderer extends CheckboxTree.CheckboxTreeCellRenderer {
        @Override
        public void customizeRenderer(JTree jTree, Object value, boolean selected,
                                      boolean expanded, boolean leaf, int row, boolean hasFocus) {
            if (value instanceof ProblemNode problemNode) {
                Problem problem = problemNode.getProblem();
                SimpleTextAttributes titleAttrs = problem.isSolved()
                        ? SimpleTextAttributes.GRAYED_ATTRIBUTES
                        : SimpleTextAttributes.REGULAR_ATTRIBUTES;
                getTextRenderer().append(problem.getTitle(), titleAttrs);

                if (problem.getNotes() != null && !problem.getNotes().isBlank()) {
                    getTextRenderer().append("  [Note]", SimpleTextAttributes.GRAY_ITALIC_ATTRIBUTES);
                }
                appendDifficultyTag(getTextRenderer(), problem.getDifficulty());
                return;
            }

            if (value instanceof CategoryNode node) {
                int total = node.getChildCount();
                int solved = 0;
                String commonDifficulty = null;
                boolean mixedDifficulty = false;

                for (int i = 0; i < total; i++) {
                    if (node.getChildAt(i) instanceof ProblemNode child) {
                        if (child.isChecked()) solved++;
                        String d = child.getProblem().getDifficulty();
                        if (commonDifficulty == null) {
                            commonDifficulty = d;
                        } else if (d != null && !d.equalsIgnoreCase(commonDifficulty)) {
                            mixedDifficulty = true;
                        }
                    }
                }

                Object label = node.getUserObject();
                String categoryName = label == null ? "" : label.toString();
                getTextRenderer().append(
                        categoryName + "  (" + solved + "/" + total + ")",
                        SimpleTextAttributes.GRAYED_ATTRIBUTES
                );
                if (!mixedDifficulty && commonDifficulty != null) {
                    appendDifficultyTag(getTextRenderer(), commonDifficulty);
                }
                return;
            }

            if (value instanceof TopicNode node) {
                int total = 0;
                int solved = 0;
                for (int i = 0; i < node.getChildCount(); i++) {
                    if (node.getChildAt(i) instanceof CategoryNode categoryNode) {
                        for (int j = 0; j < categoryNode.getChildCount(); j++) {
                            if (categoryNode.getChildAt(j) instanceof ProblemNode child) {
                                total++;
                                if (child.isChecked()) solved++;
                            }
                        }
                    }
                }
                getTextRenderer().append(
                        node.getTopic().getDisplayName() + "  (" + solved + "/" + total + ")",
                        SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES
                );
                return;
            }

            if (value instanceof CheckedTreeNode node && node.getUserObject() != null) {
                getTextRenderer().append(node.getUserObject().toString());
            }
        }
    }

    // ---------- Difficulty helpers ----------

    private static void appendDifficultyTag(SimpleColoredComponent target, String difficulty) {
        JBColor color = difficultyColor(difficulty);
        if (color == null) return;
        target.append(
                TAG_GAP + difficulty,
                new SimpleTextAttributes(SimpleTextAttributes.STYLE_BOLD, color)
        );
    }

    private static JBColor difficultyColor(String difficulty) {
        if (difficulty == null) return null;
        return switch (difficulty) {
            case "Easy" -> new JBColor(new Color(0, 150, 70), new Color(100, 220, 140));
            case "Medium" -> new JBColor(new Color(190, 105, 0), new Color(255, 180, 80));
            case "Hard" -> new JBColor(new Color(190, 35, 35), new Color(255, 110, 110));
            default -> null;
        };
    }

    // ---------- Tree building ----------

    private CheckedTreeNode buildTreeRoot(List<Problem> problems, String query,
                                          String difficultyFilter, String statusFilter) {
        CheckedTreeNode root = new CheckedTreeNode("A2Z DSA Sheet");
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        List<Problem> filtered = new ArrayList<>();
        for (Problem p : problems) {
            if (!"All".equals(difficultyFilter)
                    && (p.getDifficulty() == null || !p.getDifficulty().equalsIgnoreCase(difficultyFilter))) {
                continue;
            }
            if ("Solved".equals(statusFilter) && !p.isSolved()) {
                continue;
            }
            if ("Unsolved".equals(statusFilter) && p.isSolved()) {
                continue;
            }
            if (!q.isEmpty() && !matchesQuery(p, q)) {
                continue;
            }
            filtered.add(p);
        }

        List<Problem> unmatched = new ArrayList<>(filtered);

        for (Topic topic : Topic.values()) {
            LinkedHashMap<String, List<Problem>> byCategory = new LinkedHashMap<>();

            for (Problem p : filtered) {
                if (topic.matches(p.getTopic())) {
                    unmatched.remove(p);
                    String cat = (p.getCategory() != null && !p.getCategory().isBlank())
                            ? p.getCategory() : "General";
                    byCategory.computeIfAbsent(cat, k -> new ArrayList<>()).add(p);
                }
            }

            if (byCategory.isEmpty()) continue;

            TopicNode topicNode = new TopicNode(topic);
            for (Map.Entry<String, List<Problem>> entry : byCategory.entrySet()) {
                CategoryNode categoryNode = new CategoryNode(entry.getKey());
                for (Problem p : entry.getValue()) {
                    categoryNode.add(new ProblemNode(p));
                }
                topicNode.add(categoryNode);
            }
            root.add(topicNode);
        }

        // Fallback so any unexpected topic in JSON is never silently dropped
        if (!unmatched.isEmpty()) {
            LinkedHashMap<String, List<Problem>> byOtherCat = new LinkedHashMap<>();
            for (Problem p : unmatched) {
                String cat = (p.getTopic() != null && !p.getTopic().isBlank()) ? p.getTopic() : "Other";
                byOtherCat.computeIfAbsent(cat, k -> new ArrayList<>()).add(p);
            }
            CheckedTreeNode otherNode = new CheckedTreeNode("Other Topics");
            for (Map.Entry<String, List<Problem>> entry : byOtherCat.entrySet()) {
                CategoryNode categoryNode = new CategoryNode(entry.getKey());
                for (Problem p : entry.getValue()) {
                    categoryNode.add(new ProblemNode(p));
                }
                otherNode.add(categoryNode);
            }
            root.add(otherNode);
        }

        return root;
    }

    private static boolean matchesQuery(Problem p, String lowerQuery) {
        return containsIgnoreCase(p.getTitle(), lowerQuery)
                || containsIgnoreCase(p.getCategory(), lowerQuery)
                || containsIgnoreCase(p.getTopic(), lowerQuery);
    }

    private static boolean containsIgnoreCase(String text, String lowerQuery) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }
}
