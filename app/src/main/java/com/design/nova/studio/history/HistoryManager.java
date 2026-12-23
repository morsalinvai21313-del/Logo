package com.design.nova.studio.history;

import com.design.nova.studio.models.ProjectModel;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Snapshot-based Undo/Redo history manager with transaction batching so drags and sliders
 * produce a single crisp Undo entry.
 */
public class HistoryManager {
    private static final int MAX_STATES = 40;

    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();
    private String currentStateJson = null;
    private String pendingBeforeJson = null;

    public interface Listener {
        void onHistoryChanged(boolean canUndo, boolean canRedo);
    }

    private Listener listener;

    public void setListener(Listener listener) {
        this.listener = listener;
        notifyListener();
    }

    public void reset(ProjectModel model) {
        undoStack.clear();
        redoStack.clear();
        pendingBeforeJson = null;
        currentStateJson = model.toJsonString();
        notifyListener();
    }

    public void beginTransaction(ProjectModel model) {
        if (pendingBeforeJson == null) {
            pendingBeforeJson = model.toJsonString();
        }
    }

    public void commitTransaction(ProjectModel model) {
        String after = model.toJsonString();
        String before = pendingBeforeJson != null ? pendingBeforeJson : currentStateJson;
        pendingBeforeJson = null;
        if (before != null && !before.equals(after)) {
            pushUndo(before);
            redoStack.clear();
        }
        currentStateJson = after;
        notifyListener();
    }

    public void cancelTransaction() {
        pendingBeforeJson = null;
    }

    /** Records the current state AFTER an immediate atomic edit. */
    public void recordChange(ProjectModel model) {
        String after = model.toJsonString();
        if (currentStateJson != null && !currentStateJson.equals(after)) {
            pushUndo(currentStateJson);
            redoStack.clear();
        }
        currentStateJson = after;
        notifyListener();
    }

    private void pushUndo(String snapshot) {
        undoStack.push(snapshot);
        while (undoStack.size() > MAX_STATES) {
            undoStack.removeLast();
        }
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public ProjectModel undo() {
        if (undoStack.isEmpty()) return null;
        if (currentStateJson != null) {
            redoStack.push(currentStateJson);
        }
        currentStateJson = undoStack.pop();
        notifyListener();
        return ProjectModel.fromJsonString(currentStateJson);
    }

    public ProjectModel redo() {
        if (redoStack.isEmpty()) return null;
        if (currentStateJson != null) {
            undoStack.push(currentStateJson);
        }
        currentStateJson = redoStack.pop();
        notifyListener();
        return ProjectModel.fromJsonString(currentStateJson);
    }

    private void notifyListener() {
        if (listener != null) {
            listener.onHistoryChanged(canUndo(), canRedo());
        }
    }
}
