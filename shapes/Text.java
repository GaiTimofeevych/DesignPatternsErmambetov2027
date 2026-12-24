package shapes;

import java.util.List;

/** First point is the bottom left and the other is the top right of the glyph box. */
public final class Text extends Shape {
    private final int size;
    private final String value;

    public Text(Pt bottom, Pt corner, int rgb, int size, String value) {
        super(List.of(bottom,corner), rgb);
        if (size < 1 || size > 512 || value == null || !valid(value) || corner.x() <= bottom.x() || corner.y() >= bottom.y()
                || value.contains("\n") || value.contains("\r"))
            throw new IllegalArgumentException("Неверная строка или кегль");
        this.size = size;
        this.value = value;
    }

    private static boolean valid(String value) {
        return java.nio.charset.StandardCharsets.UTF_8.newEncoder().canEncode(value)
                && value.codePoints().anyMatch(c -> !Character.isSpaceChar(c)
                    && !Character.isISOControl(c) && Character.getType(c)!=Character.FORMAT);
    }

    public Pt lowerLeft() { return first(); }
    public Pt upperRight() { return points().get(1); }
    public int size() { return size; }
    public String value() { return value; }

    @Override protected Text copy(List<Pt> p, int rgb, boolean fill) {
        return new Text(p.get(0), p.get(1), rgb, size, value);
    }

    @Override public boolean includes(Pt p) {
        return bounds().contains(p, 2);
    }
}
