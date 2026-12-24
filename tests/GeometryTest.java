package tests;

import java.util.List;
import logic.Drawing;
import shapes.*;
import static tests.AllTests.*;

final class GeometryTest {
    static void run() {
        var high = new Pt(38, -7);
        var low = new Pt(2, 19);
        var segment = new Line(high, low, 0);
        var box = segment.bounds();
        check(box.topLeft().equals(new Pt(2,-7)) && box.bottomRight().equals(new Pt(38,19)),
                "two handles on the opposite diagonal");
        check(box.width()==36 && box.height()==26 && box.corners().size()==4, "extent");
        check(segment.origin()==high && segment.destination()==low && segment.includes(high),
                "bounds preserve direction");
        check(new Line(high,high,0).bounds().width()==0, "a point is a valid line");
        check(new Rectangle(low,high,0,true).bounds().equals(box), "reverse drag");
        var ellipse = new Circle(high,low,0,false);
        check(ellipse.includes(new Pt(20,6)) && !ellipse.includes(high), "ellipse and its extent differ");
        var label = new Text(low,high,0,12,"note");
        check(label.lowerLeft()==low && label.upperRight()==high && label.bounds().equals(box), "glyph box");
        check(segment.move(Shift.NONE)==segment, "no allocation for zero movement");
        var min = new Pt(-10_000_000,0);
        var max = new Pt(10_000_000,0);
        var span = Shift.between(min,max);
        check(span.applyTo(min).equals(max), "a shift may be larger than a coordinate");
        rejects(IllegalArgumentException.class, () -> span.applyTo(max));
        rejects(IllegalArgumentException.class, () -> Bounds.enclosing(List.of()));
        rejects(IllegalArgumentException.class, () -> new Bounds(high,low));
        rejects(IllegalArgumentException.class, () -> box.contains(low,-1));
        var drawing = new Drawing(80,60);
        drawing.add(segment);
        drawing.add(ellipse);
        drawing.move(List.of(0,1), Shift.between(high,low));
        check(((Line)drawing.get(0)).origin().equals(low) && drawing.get(1).bounds().equals(drawing.get(0).bounds()),
                "one shift for all layers");
        check(ellipse.bounds().equals(box), "immutable source");
    }
}
