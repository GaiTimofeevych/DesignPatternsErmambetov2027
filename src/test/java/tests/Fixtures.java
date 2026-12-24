package tests;

import java.util.Optional;
import logic.DrawFormat;
import shapes.*;

final class Fixtures {
    static final Pt A = new Pt(5,6), B = new Pt(32,48);
    static final Line LINE = new Line(A,B,0);
    static final Rectangle BOX = new Rectangle(A,B,0xff0000,true);
    static final Circle OVAL = new Circle(B,A,55,false);
    static final Text TEXT = new Text(B,new Pt(120,32),7,16,"  Тест; 中文 ");

    static DrawFormat format() { return new setup.Catalog(Optional::empty).format(); }
}
