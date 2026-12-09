package com.a2zdsatracker.toolwindow;

import com.a2zdsatracker.model.Problem;
import com.a2zdsatracker.service.ProblemRepository;
import com.intellij.icons.AllIcons;
import com.intellij.ide.BrowserUtil;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.popup.JBPopup;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.ui.ColoredListCellRenderer;
import com.intellij.ui.SimpleTextAttributes;
import com.intellij.ui.components.JBList;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

public class ProblemLinkPopup {

    public static void show(Project project, Problem problem, ProblemRepository repository, Component owner) {
        List<LinkItem> links = collectLinks(problem);

        if (links.isEmpty()) {
            int choice = Messages.showYesNoDialog(
                    project,
                    "No platform link is available for \"" + problem.getTitle() + "\".\nWould you like to add or view notes for this problem?",
                    "DSA Sheet Tracker",
                    "Edit Notes",
                    "Close",
                    AllIcons.General.InformationDialog
            );
            if (choice == Messages.YES) {
                new NoteDialog(project, problem, repository).show();
            }
            return;
        }

        DefaultListModel<LinkItem> model = new DefaultListModel<>();
        for (LinkItem link : links) {
            model.addElement(link);
        }

        JBList<LinkItem> list = new JBList<>(model);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectedIndex(0);
        list.setCellRenderer(new ColoredListCellRenderer<>() {
            @Override
            protected void customizeCellRenderer(@NotNull JList<? extends LinkItem> list,
                                                 LinkItem value, int index,
                                                 boolean selected, boolean hasFocus) {
                setIcon(value.icon);
                append(value.name, SimpleTextAttributes.REGULAR_ATTRIBUTES);
                setBorder(JBUI.Borders.empty(4, 8));
            }
        });

        JPanel panel = new JPanel(new BorderLayout());
        JLabel title = new JLabel(problem.getTitle());
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        title.setBorder(JBUI.Borders.empty(8, 12));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        JButton notesButton = new JButton(
                problem.getNotes() != null && !problem.getNotes().isBlank() ? "Edit Notes" : "Add Notes",
                AllIcons.Actions.Edit
        );
        footer.add(notesButton);

        panel.add(title, BorderLayout.NORTH);
        panel.add(new JBScrollPane(list), BorderLayout.CENTER);
        panel.add(footer, BorderLayout.SOUTH);
        panel.setPreferredSize(JBUI.size(320, 210));

        JBPopup popup = JBPopupFactory.getInstance()
                .createComponentPopupBuilder(panel, list)
                .setTitle("Open Problem")
                .setResizable(false)
                .setMovable(true)
                .setRequestFocus(true)
                .createPopup();

        Runnable openSelected = () -> {
            LinkItem item = list.getSelectedValue();
            if (item != null) {
                popup.cancel();
                BrowserUtil.browse(item.url);
            }
        };

        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() >= 1) {
                    int index = list.locationToIndex(e.getPoint());
                    if (index >= 0) {
                        list.setSelectedIndex(index);
                        openSelected.run();
                    }
                }
            }
        });

        list.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    openSelected.run();
                }
            }
        });

        notesButton.addActionListener(e -> {
            popup.cancel();
            new NoteDialog(project, problem, repository).show();
        });

        popup.showInCenterOf(owner);
    }

    public static List<LinkItem> collectLinks(Problem problem) {
        List<LinkItem> links = new ArrayList<>();
        if (hasText(problem.getArticleLink())) {
            links.add(new LinkItem("Article (takeUforward)", problem.getArticleLink(), AllIcons.FileTypes.Html));
        }
        if (hasText(problem.getLeetCodeLink())) {
            links.add(new LinkItem("LeetCode", problem.getLeetCodeLink(), AllIcons.Actions.Execute));
        }
        if (hasText(problem.getGfgLink())) {
            links.add(new LinkItem("GeeksforGeeks", problem.getGfgLink(), AllIcons.Nodes.Console));
        }
        if (hasText(problem.getYouTubeLink())) {
            links.add(new LinkItem("YouTube", problem.getYouTubeLink(), AllIcons.Actions.Preview));
        }
        return links;
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    public static class LinkItem {
        public final String name;
        public final String url;
        public final Icon icon;

        private LinkItem(String name, String url, Icon icon) {
            this.name = name;
            this.url = url;
            this.icon = icon;
        }
    }
}