package logic;

import shapes.Pt;

/** A single .draw record. The final field may contain semicolons. */
public final class Fields {
    private final String[] values;
    private int index = 1;

    Fields(String line, int count) {
        values = line.split(";", count);
        if (values.length != count) throw new IllegalArgumentException("Число полей");
    }

    public String text() {
        if (index >= values.length) throw new IllegalArgumentException("Не хватает полей");
        return values[index++];
    }

    public int number() { return Integer.parseInt(text().trim()); }
    public Pt point() { return parsePoint(text()); }

    public boolean flag() {
        return switch (number()) {
            case 0 -> false;
            case 1 -> true;
            default -> throw new IllegalArgumentException("Неверная заливка");
        };
    }

    public static Pt parsePoint(String value) {
        String[] xy = value.split(",", -1);
        if (xy.length != 2) throw new IllegalArgumentException("Неверная точка");
        return new Pt(Integer.parseInt(xy[0].trim()), Integer.parseInt(xy[1].trim()));
    }
}
