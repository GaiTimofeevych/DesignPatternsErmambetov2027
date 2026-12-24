package setup;

import java.util.*;
import java.util.function.*;
import logic.DrawFormat;
import logic.Fields;
import shapes.*;
import view.*;

/** Composition root for the two independent registries. Only complete pairs can be installed. */
public final class Catalog {
    private final Tools tools = new Tools();
    private final DrawFormat format = new DrawFormat();

    public Catalog(Supplier<Optional<TextTool.Caption>> prompt) {
        add(new LineTool(), "line", 4,
                row -> new Line(row.point(), row.point(), row.number()), DrawFormat::pair);
        add(new RectangleTool(), "rect", 5,
                row -> new Rectangle(row.point(), row.point(), row.number(), row.flag()), DrawFormat::area);
        add(new EllipseTool(), "circ", 5,
                row -> new Circle(row.point(), row.point(), row.number(), row.flag()), DrawFormat::area);
        add(new TextTool(prompt), "text", 6,
                row -> new Text(row.point(), row.point(), row.number(), row.number(), row.text()),
                text -> DrawFormat.pair(text) + ";" + text.size() + ";" + text.value());

        tools.seal(format.types());
        format.seal();
    }

    private <S extends Shape> void add(Tool<S> tool, String tag, int fields,
            Function<Fields, S> reader, Function<S, String> writer) {
        boolean fillable = tool.fillable();
        format.register(tag, tool.type(), fields,
                row -> checked(fillable, reader.apply(row)), s -> writer.apply(checked(fillable, s)));
        tools.register(tool);
    }

    private static <S extends Shape> S checked(boolean fillable, S shape) {
        if (shape == null || shape.fillable() != fillable)
            throw new IllegalArgumentException("Несогласованная заливка фигуры");
        return shape;
    }

    public Tools tools() { return tools; }
    public DrawFormat format() { return format; }
}
