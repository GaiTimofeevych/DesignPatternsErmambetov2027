package view;

import java.util.Optional;
import shapes.*;

public abstract class Tool<S extends Shape> {
    public record Style(int rgb, boolean fill) {}

    /** Пока фигура не готова, result возвращает пустой Optional. */
    public interface Draft<S extends Shape> {
        Optional<S> result();
        default void press(Pt p) {}
        default void hover(Pt p) {}
        /** Если открылось диалоговое окно, холст может пропустить отпускание кнопки мыши. */
        default boolean needsRelease() { return false; }
        default void release(Pt p) {}
        default void finish() {}
        default void preview(Ink ink) {}
        default String hint() { return "Отпустите кнопку мыши · Esc отменяет"; }
    }

    private final String name;
    private final Class<S> type;

    protected Tool(String name, Class<S> type) {
        if (name.isBlank()) throw new IllegalArgumentException("Нет имени инструмента");
        this.name = name;
        this.type = java.util.Objects.requireNonNull(type);
    }

    public final String name() { return name; }
    public final Class<S> type() { return type; }
    public boolean fillable() { return false; }
    /** Пустой результат означает, что пользователь отменил ввод до создания черновика. */
    public abstract Optional<Draft<S>> begin(Pt start, Style style);
    /** При экспорте paint вызывается в фоновом потоке, поэтому здесь нельзя обращаться к Swing. */
    public abstract void paint(S shape, Ink ink);

    final void render(Shape s, Ink ink) { paint(type.cast(s), ink); }
}
