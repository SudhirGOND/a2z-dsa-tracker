package com.a2zdsatracker.toolwindow;

import com.a2zdsatracker.model.Problem;
import com.a2zdsatracker.service.ProblemRepository;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import java.awt.*;

public class NoteDialog extends DialogWrapper {

    private final Problem problem;
    private final ProblemRepository repository;
    private JTextArea noteArea;

    public NoteDialog(@Nullable Project project, Problem problem, ProblemRepository repository) {
        super(project);
        this.problem = problem;
        this.repository = repository;
        setTitle("Notes - " + problem.getTitle());
        setOKButtonText("Save Note");
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setPreferredSize(JBUI.size(420, 220));

        String meta = problem.getTopic() + " • " + problem.getDifficulty();
        JBLabel header = new JBLabel(meta);
        header.setForeground(UIManager.getColor("Label.disabledForeground"));
        panel.add(header, BorderLayout.NORTH);

        noteArea = new JTextArea(problem.getNotes() != null ? problem.getNotes() : "");
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        noteArea.setMargin(JBUI.insets(6));

        JBScrollPane scrollPane = new JBScrollPane(noteArea);
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return noteArea;
    }

    @Override
    protected void doOKAction() {
        repository.saveNote(problem, noteArea.getText());
        super.doOKAction();
    }
}
