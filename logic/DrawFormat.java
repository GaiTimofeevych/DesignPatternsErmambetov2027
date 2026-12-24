package logic;

import java.util.*;
import java.util.function.Function;
import shapes.*;

/** Codec for single-line .draw records. No files, dialogs or history. */
public final class DrawFormat {
    private final DrawingWriter writer = new DrawingWriter();
    private final DrawingReader reader = new DrawingReader();

    private boolean sealed;
    public void seal() { sealed = true; }
    public Set<Class<?>> types() { return writer.types(); }
    public boolean supports(Shape s) { return writer.supports(s.getClass()); }

    public <S extends Shape> void register(String tag, Class<S> type, int fields,
            Function<String[], S> read, Function<S, String> write) {
        if (sealed) throw new IllegalStateException("Формат уже используется");
        if (reader.knows(tag) || writer.supports(type) || !tag.matches("[a-z]+"))
            throw new IllegalArgumentException("Конфликт формата " + tag);
        if (fields < 2) throw new IllegalArgumentException("Нужны тег и данные");
        Objects.requireNonNull(type);
        Objects.requireNonNull(read);
        Objects.requireNonNull(write);
        reader.register(tag, type, fields, read);
        writer.register(type, tag, fields, write);
    }

    public String encode(Drawing drawing) { return encode(drawing.read()); }
    public String encode(Drawing.Read drawing) { return writer.encode(drawing); }
    public Drawing decode(String data) { return reader.decode(data); }

    public static int number(String s) { return DrawingReader.number(s); }
    public static boolean flag(String s) {
        int n = number(s);
        if (n != 0 && n != 1) throw new IllegalArgumentException("Неверная заливка");
        return n == 1;
    }
    public static Pt point(String s) { return DrawingReader.point(s); }
    public static String coords(Pt p) { return p.x() + "," + p.y(); }
    public static String pair(Shape s) {
        // Preserve the original handle order, even for an inverted drag.
        if (s.points().size()!=2) throw new IllegalArgumentException("Ожидаются две опорные точки");
        var handles = s.points().iterator();
        return coords(handles.next()) + ";" + coords(handles.next()) + ";" + s.rgb();
    }
    public static String area(Shape s) { return pair(s) + ";" + (s.filled() ? 1 : 0); }
}
