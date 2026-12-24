package gui;

import shapes.StyleChange;
import logic.*;
import actions.LegacyHistory;
import gui.DrawGUI;
import gui.CanvasPanel;
import java.util.*;
import java.awt.Color;
import java.awt.Dimension;
import shapes.Shape;

/** Transitional adapter for the existing menus and history, removed after the split. */
public class DrawingController {
    private final DrawGUI gui;
    private Tool tool = Tool.LINE;
    private CanvasPanel panel;
    private Drawing drawing;
    private LegacyHistory history;
    private final Set<Integer> selection = new TreeSet<>();


    public DrawingController(DrawGUI gui) { this.gui = gui; }

    public void newDrawing(Dimension size) { install(new Drawing(size.width,size.height)); }
    public void install(Drawing next) {
        if (drawing != null) {
            drawing.unsubscribe(panel);
            drawing.unsubscribe(history);
        }
        drawing = next;
        history = new LegacyHistory(next);
        selection.clear();
        panel = new CanvasPanel(this);
        drawing.subscribe(panel);
        gui.updateDrawing();
    }

    public CanvasPanel getDrawing() { return panel; }
    public Drawing model() { return drawing; }
    public Set<Integer> getSelection() { return selection; }
    public Tool getTool() { return tool; }
    public void setTool(Tool t) { tool = t; }
    public void selectAll() {
        tool = Tool.SELECT;
        for (int i=0; i<drawing.size(); i++) selection.add(i);
        gui.syncFill();
        panel.repaint();
    }
    public void clearSelection() {
        selection.clear();
        gui.syncFill();
        panel.repaint();
    }
    public void deleteSelectedShapes() { drawing.delete(selection); clearSelection(); }
    public void colorSelectedShapes(Color c) { drawing.style(selection, StyleChange.color(c.getRGB())); }
    public void fill(boolean value) { drawing.style(selection, StyleChange.fill(value)); }
    public void undo() { clearSelection(); history.undo(); }
    public void redo() { clearSelection(); history.redo(); }
}
