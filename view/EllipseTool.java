package view;

import shapes.*;

public final class EllipseTool extends DragTool<Circle> {
    public EllipseTool() { super("Эллипс", Circle.class); }
    @Override public boolean fillable() { return true; }

    @Override protected Circle create(Pt start, Pt end, Style style) {
        return new Circle(start, end, style.rgb(), style.fill());
    }

    @Override public void paint(Circle shape, Ink ink) {
        Bounds box = shape.bounds();
        ink.oval(box.topLeft(), box.bottomRight(), shape.rgb(), shape.filled());
    }
}
