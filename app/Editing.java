package app;

import logic.Drawing;
import shapes.*;

/** Commands available to the canvas and palette. */
public interface Editing {
    final class Gesture { Gesture() {} }

    Drawing.Read document();
    Selection selection();
    boolean available(Action action);
    boolean canSetStyle(Action action, boolean toolActive, boolean toolFillable);

    void selectAll();
    void clearSelection();
    boolean selectAt(Pt point, boolean extend);

    Gesture beginGesture(Drawing.Read document);
    void endGesture(Gesture owner);
    boolean add(Shape shape);
    boolean move(Selection group, Shift shift);
    boolean style(Selection group, StyleChange change);
}
