package gui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import shapes.Pt;
import view.*;
import app.Controller;
import static app.Controller.Action.EDIT;

final class CanvasPanel extends JPanel implements logic.Subscriber {
    private final DrawGUI window;
    private final Tools tools;
    private final Controller controller;
    private final java.util.List<shapes.Shape> layers = new java.util.ArrayList<>();

    void bind(logic.Drawing.Read document) {
        layers.clear();
        layers.addAll(document.snapshot());
        setPreferredSize(new Dimension(document.width(),document.height()));
        revalidate();
    }

    @Override public void changed(logic.Diff diff) {
        diff.applyTo(layers);
        repaint();
    }

    CanvasPanel(DrawGUI window, Tools tools, Controller controller) {
        this.window = window;
        this.tools = tools;
        this.controller = controller;
        setBackground(Color.WHITE);
        setFocusable(true);
        MouseAdapter mouse = new MouseAdapter() {
            private Pt point(MouseEvent e) { return new Pt(e.getX(),e.getY()); }
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (SwingUtilities.isRightMouseButton(e)) gesture(() -> window.session().finish());
                if (SwingUtilities.isLeftMouseButton(e))
                    gesture(() -> window.session().press(point(e),e.isShiftDown(),window.style()));
            }
            public void mouseDragged(MouseEvent e) {
                if (window.session().inGesture() && controller.available(EDIT)) {
                    window.session().hover(point(e));
                    window.frame();
                }
            }
            public void mouseMoved(MouseEvent e) { mouseDragged(e); }
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) gesture(() -> window.session().release(point(e)));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        key("ESCAPE", () -> window.session().cancel());
        key("ENTER", () -> window.session().finish());
    }

    private void key(String key, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key),key);
        getActionMap().put(key,new AbstractAction() {
            public void actionPerformed(ActionEvent e) { gesture(action); }
        });
    }

    private void gesture(Runnable action) {
        if (!controller.available(EDIT)) return;
        long before = controller.document().version();
        try { action.run(); }
        catch (IllegalArgumentException | ArithmeticException e) {
            window.session().cancel();
            JOptionPane.showMessageDialog(window,e.getMessage(),"Ошибка",JOptionPane.ERROR_MESSAGE);
        }
        if (before==controller.document().version()) window.refresh();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D)graphics.create();
        try {
            SwingInk ink = new SwingInk(g);
            new Scene.Editor(ink,tools,window.session()).render(layers);
        } finally { g.dispose(); }
    }
}
