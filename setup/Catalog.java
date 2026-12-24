package setup;

import java.util.*;
import java.util.function.*;
import logic.DrawFormat;
import static logic.DrawFormat.*;
import shapes.*;
import view.*;

/** Composition root for the two independent registries. Only complete pairs can be installed. */
public final class Catalog {
    private final Tools tools = new Tools();
    private final DrawFormat format = new DrawFormat();

    public Catalog(Supplier<Optional<TextTool.Caption>> prompt) {
        add(new DragTool<Line>("Линия", Line.class) {
            protected Line create(Pt a, Pt b, Style s) { return new Line(a,b,s.rgb()); }
            public void paint(Line line, Ink ink) { ink.path(line.points(),false,line.rgb(),false); }
        }, "line", 4, a -> new Line(point(a[1]),point(a[2]),number(a[3])), DrawFormat::pair);

        add(new DragTool<Rectangle>("Прямоугольник", Rectangle.class) {
            public boolean fillable() { return true; }
            protected Rectangle create(Pt a, Pt b, Style s) { return new Rectangle(a,b,s.rgb(),s.fill()); }
            public void paint(Rectangle r, Ink ink) {
                Pt a = r.first(), b = r.points().get(1);
                ink.path(List.of(a,new Pt(b.x(),a.y()),b,new Pt(a.x(),b.y())),true,r.rgb(),r.filled());
            }
        }, "rect", 5, a -> new Rectangle(point(a[1]),point(a[2]),number(a[3]),flag(a[4])), DrawFormat::area);

        add(new DragTool<Circle>("Эллипс", Circle.class) {
            public boolean fillable() { return true; }
            protected Circle create(Pt a, Pt b, Style s) { return new Circle(a,b,s.rgb(),s.fill()); }
            public void paint(Circle c, Ink ink) { ink.oval(c.first(),c.points().get(1),c.rgb(),c.filled()); }
        }, "circ", 5, a -> new Circle(point(a[1]),point(a[2]),number(a[3]),flag(a[4])), DrawFormat::area);

        add(new TextTool(prompt), "text", 6,
                a -> new Text(point(a[1]),point(a[2]),number(a[3]),number(a[4]),a[5]),
                t -> pair(t) + ";" + t.size() + ";" + t.value());

        add(new PolygonTool(), "poly", 4,
                a -> new Polygon(Arrays.stream(a[3].trim().split("\\s+")).map(DrawFormat::point).toList(),
                        number(a[1]),flag(a[2])),
                p -> p.rgb() + ";" + (p.filled() ? 1 : 0) + ";" +
                        String.join(" ",p.points().stream().map(DrawFormat::coords).toList()));

        add(new DiamondTool(), "diamond", 5,
                a -> new Diamond(point(a[1]),point(a[2]),number(a[3]),flag(a[4])), DrawFormat::area);

        tools.seal(format.types());
        format.seal();
    }

    private <S extends Shape> void add(Tool<S> tool, String tag, int fields,
            Function<String[],S> reader, Function<S,String> writer) {
        boolean fillable = tool.fillable();
        format.register(tag,tool.type(),fields,
                a -> checked(fillable,reader.apply(a)), s -> writer.apply(checked(fillable,s)));
        tools.register(tool);
    }

    private static <S extends Shape> S checked(boolean fillable, S shape) {
        if (shape==null || shape.fillable()!=fillable)
            throw new IllegalArgumentException("Несогласованная заливка фигуры");
        return shape;
    }

    public Tools tools() { return tools; }
    public DrawFormat format() { return format; }
}
