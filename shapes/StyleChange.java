package shapes;

/** A change can leave either part of a mixed selection's style untouched. */
public final class StyleChange {
    private final Integer color;
    private final Boolean fill;

    private StyleChange(Integer color, Boolean fill) {
        this.color = color;
        this.fill = fill;
    }

    public static StyleChange color(int rgb) { return new StyleChange(rgb, null); }
    public static StyleChange fill(boolean filled) { return new StyleChange(null, filled); }
    public static StyleChange both(int rgb, boolean filled) { return new StyleChange(rgb, filled); }

    public boolean changesColor() { return color != null; }
    int colorOf(Shape shape) { return color == null ? shape.rgb() : color | 0xff000000; }
    boolean fillOf(Shape shape) { return fill == null ? shape.filled() : shape.fillable() && fill; }
}
