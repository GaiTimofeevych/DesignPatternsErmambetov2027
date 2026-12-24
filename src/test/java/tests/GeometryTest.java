package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.List;
import logic.Drawing;
import shapes.*;
import static tests.Fixtures.*;

final class GeometryTest {
    @Test
    void boundsAndMovement() {
        var high = new Pt(38, -7);
        var low = new Pt(2, 19);
        var segment = new Line(high, low, 0);
        var box = segment.bounds();
        assertTrue(box.topLeft().equals(new Pt(2,-7)) && box.bottomRight().equals(new Pt(38,19)),
                "two handles on the opposite diagonal");
        assertTrue(box.width()==36 && box.height()==26 && box.corners().size()==4, "extent");
        assertTrue(segment.origin()==high && segment.destination()==low && segment.includes(high),
                "bounds preserve direction");
        assertTrue(new Line(high,high,0).bounds().width()==0, "a point is a valid line");
        assertTrue(new Rectangle(low,high,0,true).bounds().equals(box), "reverse drag");
        var ellipse = new Circle(high,low,0,false);
        assertTrue(ellipse.includes(new Pt(20,6)) && !ellipse.includes(high), "ellipse and its extent differ");
        var label = new Text(low,high,0,12,"note");
        assertTrue(label.lowerLeft()==low && label.upperRight()==high && label.bounds().equals(box), "glyph box");
        assertTrue(segment.move(Shift.NONE)==segment, "no allocation for zero movement");
        var min = new Pt(-10_000_000,0);
        var max = new Pt(10_000_000,0);
        var span = Shift.between(min,max);
        assertTrue(span.applyTo(min).equals(max), "a shift may be larger than a coordinate");
        assertThrows(IllegalArgumentException.class, () -> span.applyTo(max));
        assertThrows(IllegalArgumentException.class, () -> Bounds.enclosing(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Bounds(high,low));
        assertThrows(IllegalArgumentException.class, () -> box.contains(low,-1));
        var drawing = new Drawing(80,60);
        drawing.add(segment);
        drawing.add(ellipse);
        drawing.move(List.of(0,1), Shift.between(high,low));
        assertTrue(((Line)drawing.get(0)).origin().equals(low) && drawing.get(1).bounds().equals(drawing.get(0).bounds()),
                "one shift for all layers");
        assertTrue(ellipse.bounds().equals(box), "immutable source");
    }
}
