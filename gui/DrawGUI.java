package gui;

import app.*;
import app.Action;
import java.awt.*;
import java.awt.event.*;
import setup.Catalog;
import javax.swing.*;
import logic.*;
import view.*;

public final class DrawGUI extends JPanel {
    final Controller controller;
    private final MainMenu menu;
    private final ToolBox palette;
    private final CanvasPanel canvas;
    private final JLabel status = new JLabel();
    private Drawing.Read document;
    private Interaction session;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame();
            var dialogs = new SwingDialogs(frame);
            var catalog = new Catalog(dialogs::caption);
            var editor = new DrawGUI(dialogs,new DiskFiles(),catalog);
            var icon = DrawGUI.class.getResource("/img/logo.png");
            if (icon != null) frame.setIconImage(Toolkit.getDefaultToolkit().getImage(icon));
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                public void windowClosing(WindowEvent e) { editor.perform(Action.QUIT); }
            });
            frame.setContentPane(editor);
            editor.refresh();
            frame.setSize(950,650);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    DrawGUI(Dialogs dialogs, FilesStore files, Catalog catalog) {
        super(new BorderLayout());
        Tools tools = catalog.tools();
        controller = new Controller(dialogs,files,catalog.format(),new PngExport(tools));
        menu = new MainMenu(this);
        add(menu,BorderLayout.NORTH);
        canvas = new CanvasPanel(this,tools,controller);
        palette = new ToolBox(this,tools,controller);
        JPanel desk = new JPanel(new GridBagLayout());
        desk.setBackground(new Color(0xd9dee4));
        desk.add(canvas);
        add(new JScrollPane(desk),BorderLayout.CENTER);
        add(palette,BorderLayout.WEST);
        add(status,BorderLayout.SOUTH);
        controller.onStateChange(this::stateChanged);
        bind();
        session.choose(tools.all().get(0));
        refresh();
    }

    private void bind() {
        if (document!=null) document.unsubscribe(canvas);
        document = controller.document();
        session = new Interaction(controller);
        document.subscribe(canvas);
        canvas.bind(document);
    }

    private void stateChanged() {
        if (controller.state()==Controller.State.CLOSED) {
            document.unsubscribe(canvas);
            return;
        }
        if (document!=controller.document()) bind();
        refresh();
    }

    Interaction session() { return session; }
    Tool.Style style() { return palette.style(); }

    void refresh() {
        boolean modified = controller.state()==Controller.State.DIRTY;
        String name = controller.path()==null ? "Без имени" : controller.path().getFileName().toString();
        if (SwingUtilities.getWindowAncestor(this) instanceof JFrame frame)
            frame.setTitle((modified ? "* " : "") + name + " — Draw");
        menu.sync(controller::available);
        palette.sync(session);
        frame();
    }

    void frame() {
        boolean busy = controller.state()==Controller.State.BUSY;
        status.setText(busy ? "  Выполняется операция…" : "  " + session.hint() + "     •     Фигур " + document.size()
                + "     •     Версия " + document.version());
        canvas.repaint();
    }

    void perform(Action action) {
        if (!controller.available(action)) return;
        session.interruptDrag();
        switch (action) {
            case NEW -> {
                Dimension d = SwingDialogs.dimensions(this);
                if (d!=null) controller.create(d.width,d.height);
                else refresh();
            }
            case OPEN -> controller.open();
            case SAVE -> controller.save();
            case SAVE_AS -> controller.saveAs();
            case EXPORT -> controller.export();
            case QUIT -> {
                if (controller.quit()) {
                    Window owner = SwingUtilities.getWindowAncestor(this);
                    if (owner!=null) owner.dispose();
                    return;
                }
            }
            case UNDO -> controller.undo();
            case REDO -> controller.redo();
            case ALL -> { session.all(); refresh(); }
            case CLEAR -> { session.clear(); refresh(); }
            case DELETE -> controller.delete(controller.selection());
            case EDIT, ADD, MOVE, COLOR, FILL -> { }
        }
    }
}
