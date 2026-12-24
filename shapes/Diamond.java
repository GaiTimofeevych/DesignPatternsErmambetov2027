package shapes;

import java.util.List;

/** A diamond inscribed in the two-corner frame, with integer midpoints. */
public final class Diamond extends Shape {
    public Diamond(Pt a, Pt b, int rgb, boolean fill) {
        super(List.of(a,b),rgb,fill);
        Bounds box = bounds();
        if (box.width()<2 || box.height()<2)
            throw new IllegalArgumentException("Слишком узкий ромб");
    }

    public List<Pt> outline() {
        Bounds box = bounds();
        Pt a=box.topLeft(), b=box.bottomRight();
        int x=Math.floorDiv(a.x()+b.x(),2), y=Math.floorDiv(a.y()+b.y(),2);
        return List.of(new Pt(x,a.y()),new Pt(b.x(),y),new Pt(x,b.y()),new Pt(a.x(),y));
    }

    @Override public boolean fillable() { return true; }

    protected Diamond copy(List<Pt> points,int rgb,boolean filled) {
        return new Diamond(points.get(0),points.get(1),rgb,filled);
    }

    public boolean includes(Pt p) {
        var vertices=outline();
        Pt a=vertices.get(3);
        boolean left=false, right=false;
        for (Pt b : vertices) {
            if (p.distanceTo(a,b)<=2) return true;
            long cross=(long)(b.x()-a.x())*(p.y()-a.y())-(long)(b.y()-a.y())*(p.x()-a.x());
            left |= cross<0;
            right |= cross>0;
            a=b;
        }
        return !(left && right);
    }
}
