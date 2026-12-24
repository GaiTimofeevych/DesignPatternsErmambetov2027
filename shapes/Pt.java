package shapes;

public record Pt(int x, int y) {
    public static final int LIMIT = 10_000_000;

    public Pt {
        if (Math.abs((long) x) > LIMIT || Math.abs((long) y) > LIMIT)
            throw new IllegalArgumentException("Координата вне диапазона");
    }

    public Pt plus(int dx, int dy) {
        return new Pt(Math.addExact(x, dx), Math.addExact(y, dy));
    }

    public double distanceTo(Pt a, Pt b) {
        double u = b.x - a.x, v = b.y - a.y;
        double square = u*u + v*v;
        double t = square == 0 ? 0 : ((x-a.x)*u + (y-a.y)*v) / square;
        t = Math.max(0, Math.min(1, t));
        return Math.hypot(x-a.x-t*u, y-a.y-t*v);
    }
}
