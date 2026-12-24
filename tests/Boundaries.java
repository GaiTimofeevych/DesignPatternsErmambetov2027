package tests;

import gui.SwingInk;
import java.io.ByteArrayInputStream;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import logic.*;
import shapes.*;
import view.*;
import static tests.AllTests.*;
import static tests.ViewTest.*;

final class Boundaries {
    static void run() throws Exception {
        var c = new AppTest().c;
        var d = c.document();
        var i = new Interaction(c);
        var tools = catalog().tools();
        c.add(BOX);
        c.add(new Line(A,new Pt(10_000_000,6),0));
        i.all();
        i.press(A,false,STYLE);
        i.hover(A.plus(1,0));
        new Scene.Editor(new Trace(),tools,i).render(d);
        check(i.display(0,BOX)==BOX && i.display(1,d.get(1))==d.get(1),"invalid preview is atomic");
        rejects(IllegalArgumentException.class, () -> i.release(A.plus(1,0)));
        check(d.version()==2 && d.get(0)==BOX && !i.inGesture(),"invalid group release");
        for (Shape s : List.of(BOX,OVAL)) {
            i.choose(tools.forShape(s));
            i.press(A,false,STYLE);
            i.hover(A.plus(10,0));
            i.preview(new Trace());
            rejects(IllegalArgumentException.class, () -> i.release(A.plus(10,0)));
            check(d.size()==2 && !i.inGesture(),"no ghost");
        }
        i.choose(new TextTool(Optional::empty));
        i.press(A,false,STYLE);
        check(d.version()==2 && !i.inGesture(),"cancel text");
        i.choose(wrongTool());
        rejects(IllegalArgumentException.class, () -> i.press(A,false,STYLE));
        check(d.version()==2,"wrong product blocked");
        var partial = new Tools();
        partial.register(tools.forShape(LINE));
        rejects(IllegalArgumentException.class, () -> partial.seal(format().types()));
        rejects(IllegalArgumentException.class, () -> partial.seal(Set.of()));
        rejects(IllegalStateException.class, () -> format().register("test",Line.class,2,a -> LINE,s -> "x"));
        var bad = new DrawFormat();
        rejects(IllegalArgumentException.class, () -> bad.register("x",Line.class,1,a -> LINE,s -> "x"));
        rejects(UnsupportedOperationException.class, () -> d.iterator().remove());
        rejects(UnsupportedOperationException.class, () -> d.snapshot().clear());
        var brokenCopy = new Shape(List.of(A),0) {
            protected Shape copy(List<Pt> points,int rgb,boolean fill) { return LINE; }
            public boolean includes(Pt p) { return false; }
        };
        rejects(IllegalArgumentException.class, () -> brokenCopy.move(new Shift(1, 1)));
        rejects(IllegalArgumentException.class, () -> c.add(brokenCopy));
        var f = format();
        var legacy = f.decode(Files.readString(Path.of("examples/esimerkki.draw")));
        Drawing single = new Drawing(130,90);
        single.add(legacy.get(82).move(new Shift(-125, -10)).style(0,false));
        Drawing restored = f.decode(f.encode(single));
        var t = (Text)restored.get(0);
        check(t.size()==27 && t.value().equals("AAaaaargh!") && t.first().equals(new Pt(10,57)),
                "legacy text metrics preserved");
        var img = ImageIO.read(new ByteArrayInputStream(SwingInk.png(restored.read(),tools)));
        int ink=0, outside=0;
        for (int y=0;y<90;y++) for (int x=0;x<130;x++) if (img.getRGB(x,y)!=-1) {
            ink++;
            if (!t.includes(new Pt(x,y))) outside++;
        }
        check(ink>0 && outside==0,"glyphs fit saved geometry");
        System.out.println("Legacy text: "+ink+" painted pixels, outside hit area: "+outside);
    }

    // Simulate an extension compiled with erased generic types.
    @SuppressWarnings({"rawtypes","unchecked"})
    private static Tool<Line> wrongTool() {
        return new Tool<Line>("Broken",Line.class) {
            public Optional<Draft<Line>> begin(Pt p,Style style) {
                Draft raw = () -> Optional.of(BOX);
                return Optional.of(raw);
            }
            public void paint(Line line,Ink ink) {}
        };
    }
}
