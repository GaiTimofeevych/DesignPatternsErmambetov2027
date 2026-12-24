package logic;

import java.util.*;
import java.util.function.Function;
import shapes.*;

// Serializes a consistent layer snapshot. Only the registry may add a new shape type.
final class DrawingWriter {
    private final Map<Class<?>, Function<Shape,String>> writers = new HashMap<>();

    Set<Class<?>> types() { return Set.copyOf(writers.keySet()); }
    boolean supports(Class<?> type) { return writers.containsKey(type); }

    <S extends Shape> void register(Class<S> type, String tag, int fields, Function<S,String> write) {
        writers.put(type, s -> {
            String payload = write.apply(type.cast(s));
            if (payload == null || payload.indexOf('\n') >= 0 || payload.indexOf('\r') >= 0
                    || payload.chars().filter(c -> c == ';').count() < fields - 2)
                throw new IllegalArgumentException("Некорректная запись " + tag);
            return tag + ";" + payload;
        });
    }

    String encode(Drawing.Read drawing) {
        StringBuilder out = new StringBuilder(drawing.width() + "," + drawing.height() + "\n");
        for (Shape s : drawing) {
            var write = writers.get(s.getClass());
            if (write == null) throw new IllegalArgumentException("Неизвестная фигура");
            out.append(write.apply(s)).append('\n');
        }
        return out.toString();
    }
}
