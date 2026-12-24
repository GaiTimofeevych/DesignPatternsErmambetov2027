package view;

import shapes.*;

public final class RectangleTool extends DragTool<Rectangle> {
    public RectangleTool() { super("Прямоугольник", Rectangle.class); }
    @Override public boolean fillable() { return true; }

    @Override protected Rectangle create(Pt start, Pt end, Style style) {
        return new Rectangle(start, end, style.rgb(), style.fill());
    }

    @Override public void paint(Rectangle shape, Ink ink) {
        ink.path(shape.bounds().corners(), true, shape.rgb(), shape.filled());
    }
}
