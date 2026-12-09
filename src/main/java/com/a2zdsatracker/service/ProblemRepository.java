package com.a2zdsatracker.service;

import com.a2zdsatracker.model.Problem;
import com.a2zdsatracker.state.TrackerState;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.Service;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service(Service.Level.APP)
public final class ProblemRepository {

    private final List<Problem> problems;
    private final List<Runnable> changeListeners = new CopyOnWriteArrayList<>();

    public ProblemRepository() {
        this.problems = Collections.unmodifiableList(loadProblems());
    }

    public static ProblemRepository getInstance() {
        return ApplicationManager.getApplication().getService(ProblemRepository.class);
    }

    private List<Problem> loadProblems() {
        try (InputStream inputStream =
                     getClass().getClassLoader().getResourceAsStream("problems.json")) {

            if (inputStream == null) {
                throw new IllegalStateException("problems.json not found on classpath");
            }

            try (InputStreamReader reader =
                         new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {

                Type listType = new TypeToken<List<Problem>>() {}.getType();
                List<Problem> loaded = new Gson().fromJson(reader, listType);

                if (loaded == null) {
                    return new ArrayList<>();
                }

                applySavedState(loaded);
                return loaded;
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to load problems.json", e);
        }
    }

    private void applySavedState(List<Problem> list) {
        TrackerState state = TrackerState.getInstance();

        for (Problem problem : list) {
            problem.setSolved(
                    state.getSolvedProblems().getOrDefault(problem.getId(), false)
            );
            problem.setNotes(
                    state.getProblemNotes().getOrDefault(problem.getId(), "")
            );
        }
    }

    public List<Problem> getAll() {
        return problems;
    }

    public void markSolved(Problem problem, boolean solved) {
        if (problem.isSolved() == solved) {
            return;
        }
        problem.setSolved(solved);
        if (solved) {
            TrackerState.getInstance().getSolvedProblems().put(problem.getId(), true);
        } else {
            TrackerState.getInstance().getSolvedProblems().remove(problem.getId());
        }
        notifyListeners();
    }

    public void saveNote(Problem problem, String note) {
        String normalized = note == null ? "" : note.trim();
        problem.setNotes(normalized);
        if (normalized.isEmpty()) {
            TrackerState.getInstance().getProblemNotes().remove(problem.getId());
        } else {
            TrackerState.getInstance().getProblemNotes().put(problem.getId(), normalized);
        }
        notifyListeners();
    }

    public void addChangeListener(Runnable listener) {
        changeListeners.add(listener);
    }

    public void removeChangeListener(Runnable listener) {
        changeListeners.remove(listener);
    }

    private void notifyListeners() {
        for (Runnable listener : changeListeners) {
            listener.run();
        }
    }
}