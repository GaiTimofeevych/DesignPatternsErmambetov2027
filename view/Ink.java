package view;

import java.util.List;
import shapes.Pt;

/** Drawing operations shared by tools and their previews. */
public interface Ink {
    void mark(List<Pt> points);
    void path(List<Pt> points, boolean closed, int rgb, boolean fill);
    void oval(Pt a, Pt b, int rgb, boolean fill);
    void text(Pt bottom, Pt corner, String value, int size, int rgb);
}
