package logic;

import java.util.*;
import java.util.function.Function;
import shapes.*;

/** Codec for single-line .draw records. No files, dialogs or history. */
public final class DrawFormat {
    private final Map<String, Function<String, Shape>> readers = new HashMap<>();
    private final Map<Class<?>, Function<Shape,String>> writers = new HashMap<>();

    private boolean sealed;
    public void seal() { sealed = true; }
    public Set<Class<?>> types() { return Set.copyOf(writers.keySet()); }
    public boolean supports(Shape s) { return writers.containsKey(s.getClass()); }

    public <S extends Shape> void register(String tag, Class<S> type, int fields,
            Function<String[], S> read, Function<S, String> write) {
        if (sealed) throw new IllegalStateException("Формат уже используется");
        if (readers.containsKey(tag) || writers.containsKey(type) || !tag.matches("[a-z]+"))
            throw new IllegalArgumentException("Конфликт формата " + tag);
        if (fields < 2) throw new IllegalArgumentException("Нужны тег и данные");
        Objects.requireNonNull(type);
        Objects.requireNonNull(read);
        Objects.requireNonNull(write);
        readers.put(tag, line -> {
            // The last field owns the remainder, including any semicolons.
            String[] a = line.split(";", fields);
            if (a.length != fields) throw new IllegalArgumentException("Число полей");
            S value = read.apply(a);
            if (value == null || value.getClass() != type) throw new IllegalArgumentException("Тип записи " + tag);
            return value;
        });
        writers.put(type, s -> {
            String payload = write.apply(type.cast(s));
            if (payload == null || payload.indexOf('\n') >= 0 || payload.indexOf('\r') >= 0
                    || payload.chars().filter(c -> c == ';').count() < fields - 2)
                throw new IllegalArgumentException("Некорректная запись " + tag);
            return tag + ";" + payload;
        });
    }

    public String encode(Drawing drawing) { return encode(drawing.read()); }

    public String encode(Drawing.Read drawing) {
        StringBuilder out = new StringBuilder(drawing.width() + "," + drawing.height() + "\n");
        for (Shape s : drawing) {
            var write = writers.get(s.getClass());
            if (write == null) throw new IllegalArgumentException("Неизвестная фигура");
            out.append(write.apply(s)).append('\n');
        }
        return out.toString();
    }

    public Drawing decode(String data) {
        var lines = data.lines().iterator();
        int row = 1;
        try {
            if (!lines.hasNext()) throw new IllegalArgumentException("Нет заголовка");
            Pt size = point(lines.next());
            Drawing result = new Drawing(size.x(), size.y());
            List<Shape> values = new ArrayList<>();
            while (lines.hasNext()) {
                row++;
                String line = lines.next();
                if (line.isBlank()) continue;
                int end = line.indexOf(';');
                if (end < 1) throw new IllegalArgumentException("Нет данных");
                var read = readers.get(line.substring(0,end).trim());
                if (read == null) throw new IllegalArgumentException("Неизвестный тег");
                values.add(read.apply(line));
            }
            result.load(values);
            return result;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Строка " + row + " — " + ex.getMessage(), ex);
        }
    }

    public static int number(String s) { return Integer.parseInt(s.trim()); }
    public static boolean flag(String s) {
        int n = number(s);
        if (n != 0 && n != 1) throw new IllegalArgumentException("Неверная заливка");
        return n == 1;
    }
    public static Pt point(String s) {
        String[] xy = s.split(",", -1);
        if (xy.length != 2) throw new IllegalArgumentException("Неверная точка");
        return new Pt(number(xy[0]), number(xy[1]));
    }
    public static String coords(Pt p) { return p.x() + "," + p.y(); }
    public static String pair(Shape s) {
        return coords(s.first()) + ";" + coords(s.points().get(1)) + ";" + s.rgb();
    }
    public static String area(Shape s) { return pair(s) + ";" + (s.filled() ? 1 : 0); }
}
