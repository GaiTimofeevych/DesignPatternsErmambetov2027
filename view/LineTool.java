package view;

import shapes.*;

public final class LineTool extends DragTool<Line> {
    public LineTool() { super("Линия", Line.class); }

    @Override protected Line create(Pt start, Pt end, Style style) {
        return new Line(start, end, style.rgb());
    }

    @Override public void paint(Line shape, Ink ink) {
        ink.path(shape.points(), false, shape.rgb(), false);
    }
}
