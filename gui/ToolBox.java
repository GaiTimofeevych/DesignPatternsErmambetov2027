package gui;

import shapes.StyleChange;
import java.awt.Color;
import java.util.*;
import javax.swing.*;
import view.*;
import app.Editing;
import app.Action;

final class ToolBox extends JToolBar {
    private Color nextColor = Color.BLACK;
    private boolean nextFill;
    private final JButton color = new JButton("Цвет");
    private final JCheckBox fill = new JCheckBox("Заливка");
    private final Map<Tool<?>,JToggleButton> buttons = new LinkedHashMap<>();
    private final ButtonGroup group = new ButtonGroup();
    private final DrawGUI window;
    private final Editing controller;

    ToolBox(DrawGUI window, Tools tools, Editing controller) {
        super(VERTICAL);
        this.window = window;
        this.controller = controller;
        setFloatable(false);
        button("Выделение",null);
        for (Tool<?> tool : tools.all()) button(tool.name(),tool);
        addSeparator();
        add(fill);
        add(color);
        setColor(Color.BLACK);
        color.addActionListener(e -> {
            var target = controller.selection();
            Color next = JColorChooser.showDialog(window,"Цвет",color.getBackground());
            if (next!=null) {
                if (target!=controller.selection() || !color.isEnabled()) return;
                if (target.indices().isEmpty()) nextColor = next;
                else controller.style(target, StyleChange.color(next.getRGB()));
                window.refresh();
            }
        });
        fill.addActionListener(e -> {
            var target = controller.selection();
            if (target.indices().isEmpty()) nextFill = fill.isSelected();
            else controller.style(target, StyleChange.fill(fill.isSelected()));
            window.refresh();
        });
    }

    private void button(String name, Tool<?> tool) {
        JToggleButton b = new JToggleButton(name);
        buttons.put(tool,b);
        group.add(b);
        add(b);
        b.addActionListener(e -> {
            window.session().choose(tool);
            window.refresh();
        });
    }

    private void setColor(Color value) {
        color.setOpaque(true);
        color.setBackground(value);
        color.setForeground(value.getRed()+value.getGreen()+value.getBlue()<380 ? Color.WHITE : Color.BLACK);
    }

    Tool.Style style() { return new Tool.Style(nextColor.getRGB(),nextFill); }

    void sync(Interaction session) {
        Tool<?> tool = session.tool();
        buttons.get(tool).setSelected(true);
        var selection = session.selected();
        boolean editable = controller.available(Action.EDIT);
        buttons.values().forEach(button -> button.setEnabled(editable));
        color.setEnabled(controller.canSetStyle(Action.COLOR,tool!=null,false));
        fill.setEnabled(controller.canSetStyle(Action.FILL,tool!=null,tool!=null && tool.fillable()));

        boolean on = false, off = false, mixedColor = false;
        Integer rgb = null;
        for (int i : selection) {
            var s = controller.document().get(i);
            if (rgb!=null && rgb!=s.rgb()) mixedColor = true;
            rgb = s.rgb();
            if (s.fillable()) {
                if (s.filled()) on = true;
                else off = true;
            }
        }
        color.setText(mixedColor ? "Разные цвета" : "Цвет");
        setColor(rgb==null ? nextColor : mixedColor ? Color.GRAY : new Color(rgb));
        fill.setText(on && off ? "Заливка (разная)" : "Заливка");
        fill.setSelected(tool!=null ? tool.fillable() && nextFill : on && !off);
    }
}
