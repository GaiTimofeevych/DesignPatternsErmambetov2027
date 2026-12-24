package view;

import java.util.*;
import shapes.*;

public final class PolygonTool extends Tool<Polygon> {
    public PolygonTool() { super("Многоугольник", Polygon.class); }
    @Override public boolean fillable() { return true; }
    @Override public Optional<Draft<Polygon>> begin(Pt start, Style style) {
        return Optional.of(new Builder(start,style));
    }
    @Override public void paint(Polygon polygon, Ink ink) {
        ink.path(polygon.vertices(),true,polygon.rgb(),polygon.filled());
    }

    private static final class Builder implements Draft<Polygon> {
        private Optional<Polygon> result = Optional.empty();
        private final Set<Pt> vertices = new LinkedHashSet<>();
        private final Style style;
        private Pt cursor;
        private String error;

        Builder(Pt start, Style style) {
            this.style = style;
            press(start);
        }

        public void press(Pt p) {
            cursor = p;
            error = vertices.add(p) ? null : "Такая точка уже есть";
        }

        public void hover(Pt p) { cursor = p; }

        public void preview(Ink ink) {
            List<Pt> line = new ArrayList<>(vertices);
            line.add(cursor);
            ink.path(line,false,style.rgb(),false);
            for (Pt p : vertices) {
                if (Math.abs(p.x()) > 10_000_000-3 || Math.abs(p.y()) > 10_000_000-3)
                    ink.mark(List.of(p));
                else ink.oval(p.plus(-3,-3),p.plus(3,3),0x813eb2,true);
            }
        }

        public Optional<Polygon> result() { return result; }

        public void finish() {
            try { result = Optional.of(new Polygon(List.copyOf(vertices),style.rgb(),style.fill())); }
            catch (IllegalArgumentException e) {
                error = e.getMessage();
                result = Optional.empty();
            }
        }

        public String hint() {
            String message = error==null ? "Вершин " + vertices.size() : error;
            return message + " · Стиль и история заблокированы · Enter/ПКМ — готово · Esc — отмена";
        }
    }
}
