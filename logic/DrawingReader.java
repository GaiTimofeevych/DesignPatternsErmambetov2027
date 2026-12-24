package logic;

import java.util.*;
import java.util.function.Function;
import shapes.*;

// Creates a new document only. The caller decides when to replace the current one.
final class DrawingReader {
    private final Map<String, Function<String, Shape>> readers = new HashMap<>();

    boolean knows(String tag) { return readers.containsKey(tag); }

    <S extends Shape> void register(String tag, Class<S> type, int fields, Function<String[],S> read) {
        readers.put(tag, line -> {
            // The last field owns the remainder, including any semicolons.
            String[] a = line.split(";", fields);
            if (a.length != fields) throw new IllegalArgumentException("Число полей");
            S value = read.apply(a);
            if (value == null || value.getClass() != type) throw new IllegalArgumentException("Тип записи " + tag);
            return value;
        });
    }

    Drawing decode(String data) {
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

    static int number(String s) { return Integer.parseInt(s.trim()); }
    static Pt point(String s) {
        String[] xy = s.split(",", -1);
        if (xy.length != 2) throw new IllegalArgumentException("Неверная точка");
        return new Pt(number(xy[0]), number(xy[1]));
    }
}
