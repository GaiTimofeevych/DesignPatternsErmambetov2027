package view;

import java.util.*;
import app.Action;
import app.Editing;
import logic.*;
import shapes.*;

/** One pointer session per open document. */
public final class Interaction {
    private final Editing controller;
    private final Drawing.Read document;
    private Editing.Gesture gesture;
    private Tool<?> tool;
    private State state = new Ready();

    public Interaction(Editing controller) {
        this.controller = controller;
        document = controller.document();
    }

    private boolean active() {
        return document==controller.document() && controller.available(Action.EDIT);
    }

    private interface State {
        default void press(Pt p, boolean shift, Tool.Style style) {}
        default void hover(Pt p) {}
        default void release(Pt p) {}
        default void finish() {}
        default void interruptDrag() {}
        default void preview(Ink ink) {}
        default Shape display(int index, Shape s) { return s; }
        String hint();
    }

    private final class Ready implements State {
        public void press(Pt p, boolean shift, Tool.Style style) {
            if (tool!=null) {
                Tool<?> chosen = tool;
                var started = chosen.begin(p,style);
                if (started.isPresent() && start(chosen)) {
                    Building building = new Building(started.get());
                    state = building;
                    building.commit();
                }
                return;
            }
            if (controller.selectAt(p, shift) && start(null)) state = new Moving(p);
        }

        private boolean start(Tool<?> chosen) {
            if (state != this || chosen != tool) return false;
            var token = controller.beginGesture(document);
            if (token == null) return false;
            // A listener can switch tools while beginGesture notifies the UI.
            if (state != this || chosen != tool) {
                controller.endGesture(token);
                return false;
            }
            gesture = token;
            return true;
        }

        public String hint() {
            return tool==null ? "Shift — добавить к выделению" : tool.name() + " · щёлкните на холсте";
        }
    }

    private final class Moving implements State {
        private final Pt start;
        private final Map<Integer,Shape> preview = new HashMap<>();
        private boolean invalid;

        Moving(Pt start) { this.start = start; }
        public void interruptDrag() { cancel(); }
        public void hover(Pt p) {
            Shift shift = Shift.between(start,p);
            invalid = false;
            try {
                for (int i : selected())
                    preview.put(i,document.get(i).move(shift));
            } catch (IllegalArgumentException | ArithmeticException ex) {
                preview.clear();
                invalid = true;
            }
        }
        public Shape display(int i, Shape s) { return preview.getOrDefault(i,s); }
        public void release(Pt p) {
            var group = controller.selection();
            cancel();
            controller.move(group, Shift.between(start,p));
        }
        public String hint() {
            return invalid ? "Сдвиг вне диапазона" : "Перенос группы · Esc — отменить";
        }
    }

    private final class Building implements State {
        private final Tool.Draft<?> draft;
        Building(Tool.Draft<?> draft) { this.draft = draft; }
        public void press(Pt p, boolean shift, Tool.Style style) { draft.press(p); commit(); }
        public void hover(Pt p) { draft.hover(p); }
        public void release(Pt p) { draft.release(p); commit(); }
        public void finish() { draft.finish(); commit(); }
        public void interruptDrag() { if (draft.needsRelease()) cancel(); }
        public void preview(Ink ink) { draft.preview(ink); }
        public String hint() { return draft.hint(); }
        private void commit() {
            var result = draft.result();
            if (result.isEmpty() || state!=this || !active()) return;
            Shape shape = result.get();
            Tool<?> source = tool;
            cancel();
            if (!active() || tool!=source) return;
            if (shape.getClass()!=source.type() || shape.fillable()!=source.fillable())
                throw new IllegalArgumentException("Неверный тип результата");
            controller.add(shape);
        }
    }

    public void choose(Tool<?> next) {
        if (!active()) return;
        clear();
        tool = next;
    }
    public void interruptDrag() { state.interruptDrag(); }
    public void cancel() {
        if (gesture!=null && !active()) return;
        // Listeners may replace the document or selection when actions become available.
        var owner = gesture;
        gesture = null;
        state = new Ready();
        controller.endGesture(owner);
    }
    public void clear() {
        if (!active()) return;
        cancel();
        controller.clearSelection();
    }
    public void all() {
        if (!active() || !controller.available(Action.ALL)) return;
        tool = null;
        controller.selectAll();
    }
    public boolean hasSelection() { return !selected().isEmpty(); }
    public boolean inGesture() { return !(state instanceof Ready); }
    public Set<Integer> selected() {
        return document==controller.document() ? controller.selection().indices() : Set.of();
    }
    public boolean selected(int i) { return selected().contains(i); }
    public Tool<?> tool() { return tool; }
    public void press(Pt p, boolean shift, Tool.Style style) { if (active()) state.press(p,shift,style); }
    public void hover(Pt p) { if (active()) state.hover(p); }
    public void release(Pt p) {
        if (!active()) return;
        try { state.release(p); }
        catch (IllegalArgumentException | ArithmeticException e) { cancel(); throw e; }
    }
    public void finish() { if (active()) state.finish(); }
    public void preview(Ink ink) { state.preview(ink); }
    public String hint() { return state.hint(); }
    public Shape display(int i, Shape original) { return state.display(i,original); }
}
