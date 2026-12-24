package tests;

import java.nio.file.*;
import java.util.*;
import logic.*;
import shapes.*;

public final class AllTests {
    static int count;
    static final Pt A = new Pt(5,6), B = new Pt(32,48);
    static final Line LINE = new Line(A,B,0);
    static final Rectangle BOX = new Rectangle(A,B,0xff0000,true);
    static final Circle OVAL = new Circle(B,A,55,false);
    static final Text TEXT = new Text(B,new Pt(120,32),7,16,"  Тест; 中文 ");

    public static void check(boolean passed, String name) {
        if (!passed) throw new AssertionError(name);
        count++;
    }

    public static void rejects(Class<? extends RuntimeException> type, Runnable action) {
        try { action.run(); }
        catch (RuntimeException error) {
            if (!type.isInstance(error)) throw error;
            count++;
            return;
        }
        throw new AssertionError("Expected " + type);
    }

    static DrawFormat format() { return new setup.Catalog(Optional::empty).format(); }

    private static void subscriptions() {
        Drawing d = new Drawing(100,100);
        Publisher publisher = d;
        List<Diff> first = new ArrayList<>(), late = new ArrayList<>();
        Subscriber second = late::add;
        Subscriber once = new Subscriber() {
            public void changed(Diff diff) {
                first.add(diff);
                publisher.unsubscribe(this);
                publisher.subscribe(second);
                rejects(IllegalStateException.class, () -> d.add(BOX));
            }
        };
        publisher.subscribe(once);
        publisher.subscribe(once);
        d.add(LINE);
        check(first.size()==1 && late.isEmpty(), "snapshot of unique subscribers");
        d.add(BOX);
        check(first.size()==1 && late.size()==1 && late.get(0).to()==d.version(), "next dispatch");
        publisher.unsubscribe(second);
        d.delete(List.of(0,1));
        check(late.size()==1, "explicit detach");
    }

    private static void projection() {
        Drawing d = new Drawing(120,100);
        List<Shape> layers = new ArrayList<>();
        d.subscribe(diff -> {
            diff.applyTo(layers);
            check(layers.equals(snapshot(d)), "view matches committed layers");
        });
        d.add(BOX);
        d.add(LINE);
        d.add(OVAL);
        d.move(List.of(2,0),new Shift(1, 2));
        d.style(List.of(0,1,2),33,false);
        d.delete(List.of(2,0));
        check(layers.equals(List.of(d.get(0)))
                && layers.get(0) instanceof Line, "nonadjacent removal");
        layers.clear();
        check(d.size()==1, "view owns no mutable model storage");
    }

    private static List<Shape> snapshot(Drawing d) {
        List<Shape> snapshot = new ArrayList<>();
        d.forEach(snapshot::add);
        return snapshot;
    }

    private static void invalidWriters() {
        Drawing d = new Drawing(120,100);
        d.add(LINE);
        for (String payload : Arrays.asList(null, "one\nx;two", "one\rx;two", "missing")) {
            var format = new DrawFormat();
            format.register("x",Line.class,3,fields -> LINE, shape -> payload);
            rejects(IllegalArgumentException.class, () -> format.encode(d));
        }
    }

    static void model() throws Exception {
        projection();
        invalidWriters();
        subscriptions();
        Drawing d = new Drawing(200,100);
        List<Diff> events = new ArrayList<>();
        Subscriber log = events::add;
        d.subscribe(log);
        d.add(LINE);
        var it = d.iterator();
        d.add(BOX);
        check(it.next() == LINE && !it.hasNext(), "snapshot iterator");
        rejects(UnsupportedOperationException.class, it::remove);
        rejects(UnsupportedOperationException.class, LINE.points()::clear);
        rejects(UnsupportedOperationException.class, events.get(0).changes()::clear);
        check(d.hit(A) == 1 && !LINE.includes(new Pt(5,45)), "topmost and segment");
        check(!OVAL.includes(A) && TEXT.includes(B), "ellipse and text");
        d.move(List.of(1,0,1), new Shift(2, -4));
        var delta = events.get(2);
        check(delta.changes().size() == 2 && delta.from()==2 && delta.to()==3, "one batch");
        check(delta.changes().get(0).before()==LINE && delta.changes().get(1).after()==d.get(1), "payload");
        check(d.get(1).first().equals(A.plus(2,-4)) && BOX.first().equals(A), "immutable");
        rejects(IndexOutOfBoundsException.class, () -> d.delete(List.of(0,3)));
        rejects(IllegalArgumentException.class, () -> d.move(List.of(0,1),new Shift(10_000_000, 0)));
        d.move(List.of(1),new Shift(0, 0));
        d.delete(List.of());
        check(d.size()==2 && events.size()==3, "no partial edits");
        d.unsubscribe(log);
        d.delete(List.of(0,1));
        check(d.size()==0 && events.size()==3, "unsubscribe");
        var f = format();
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT)) {
            d.add(s);
            check(s.move(new Shift(1, 1)).getClass()==s.getClass() && s.style(3,true).rgb()==0xff000003,"copy type/style");
        }
        rejects(IllegalArgumentException.class, () -> new Rectangle(A,A.plus(0,10),0,true));
        rejects(IllegalArgumentException.class, () -> new Circle(A,A.plus(3,0),0,false));
        check(new Line(A,A.plus(0,8),7).includes(A.plus(0,3)) &&
                new Line(A,A.plus(8,0),7).includes(A.plus(3,0)), "axis-aligned lines");
        rejects(IllegalArgumentException.class, () -> new Text(B,A,0,12,"bad box"));
        var wide = new DrawFormat();
        wide.register("seg",Line.class,7,
                a -> new Line(new Pt(Integer.parseInt(a[1]),Integer.parseInt(a[2])),
                        new Pt(Integer.parseInt(a[3]),Integer.parseInt(a[4])),Integer.parseInt(a[5])),
                s -> s.origin().x()+";"+s.origin().y()+";"+s.destination().x()+";"+
                        s.destination().y()+";" + s.rgb() + ";solid");
        String sample="90,90\nseg;5;6;32;48;-16777216;solid\n";
        var segment=wide.decode(sample);
        check(segment.get(0).points().equals(List.of(A,B)) && sample.equals(wide.encode(segment)), "seven fields");
        String second="90,90\nseg;8;12;14;16;-42;solid\n";
        check(second.equals(wide.encode(wide.decode(second))), "independent coordinates");
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT)) {
            boolean area = s==BOX || s==OVAL;
            check(s.fillable()==area && s.style(null,true).filled()==area, "fill capability");
            Shape copy = s.style(null,true).move(new Shift(1, 2)).style(7,null);
            check(copy.filled()==area && !copy.style(null,false).filled(), "style and move");
            Drawing example = new Drawing(90,90);
            example.add(copy);
            Shape loaded = f.decode(f.encode(example)).get(0);
            check(loaded.fillable()==area && loaded.filled()==area && loaded.rgb()==copy.rgb(), "load style");
        }
        for (String invalid : List.of("\u200b","\u00a0","A\ud800B","\udc00","\t"))
            rejects(IllegalArgumentException.class, () -> new Text(B,new Pt(120,32),7,16,invalid));
        Drawing unicode = new Drawing(90,90);
        unicode.add(new Text(B,new Pt(120,32),7,16,"A😀Б"));
        check(((Text)f.decode(f.encode(unicode)).get(0)).value().equals("A😀Б"), "valid UTF-16");
        String text="80,80\ntext;1,20;50,1;-16777216;12;;A;Б;;\n";
        check(text.equals(f.encode(f.decode(text))), "literal separators");
        String data = f.encode(d);
        check(data.equals(f.encode(f.decode(data))) && data.contains(TEXT.value()), "round trip");
        String original = Files.readString(Path.of("examples/esimerkki.draw"));
        String lf = original.replace("\r\n", "\n");
        for (String input : List.of(lf, lf.replace("\n", "\r\n"))) {
            Drawing legacy = f.decode(input);
            check(legacy.size()==105 && f.encode(legacy).equals(lf),
                    input.contains("\r") ? "legacy CRLF" : "legacy LF");
        }
        for (String bad : List.of("", "0,1", "3,4\nfoo", "1,2\nrect;1,2;0,0;0;2",
                "1,2\nline;1,;0,0;0", "1,2\ntext;1,1;2,2;0;12;", "1,2\nline;1,1;2,2;0;bad"))
            rejects(IllegalArgumentException.class, () -> f.decode(bad));
    }

    public static void main(String[] args) throws Exception {
        model();
        GeometryTest.run();
        HistoryTest.run();
        AppTest.run();
        ViewTest.run();
        ToolContractTest.run();
        Boundaries.run();
        PolygonTest.run();
        gui.PanelCheck.main(new String[0]);
        Oracle.main(new String[0]);
        Stress.main(new String[0]);
        System.out.println("PASS " + count + " checks");
    }
}
