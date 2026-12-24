package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.nio.file.*;
import java.util.*;
import logic.*;
import shapes.*;
import static tests.Fixtures.*;

final class DrawingTest {
    @Test
    void subscriptions() {
        Drawing d = new Drawing(100,100);
        Publisher publisher = d;
        List<Diff> first = new ArrayList<>(), late = new ArrayList<>();
        Subscriber second = late::add;
        Subscriber once = new Subscriber() {
            public void changed(Diff diff) {
                first.add(diff);
                publisher.unsubscribe(this);
                publisher.subscribe(second);
                assertThrows(IllegalStateException.class, () -> d.add(BOX));
            }
        };
        publisher.subscribe(once);
        publisher.subscribe(once);
        d.add(LINE);
        assertTrue(first.size()==1 && late.isEmpty(), "snapshot of unique subscribers");
        d.add(BOX);
        assertTrue(first.size()==1 && late.size()==1 && late.get(0).to()==d.version(), "next dispatch");
        publisher.unsubscribe(second);
        d.delete(List.of(0,1));
        assertTrue(late.size()==1, "explicit detach");
    }

    @Test
    void projection() {
        Drawing d = new Drawing(120,100);
        List<Shape> layers = new ArrayList<>();
        d.subscribe(diff -> {
            diff.applyTo(layers);
            assertTrue(layers.equals(d.read().snapshot()), "view matches committed layers");
        });
        d.add(BOX);
        d.add(LINE);
        d.add(OVAL);
        d.move(List.of(2,0),new Shift(1, 2));
        d.style(List.of(0,1,2), StyleChange.both(33,false));
        d.delete(List.of(2,0));
        assertTrue(layers.equals(List.of(d.get(0)))
                && layers.get(0) instanceof Line, "nonadjacent removal");
        layers.clear();
        assertTrue(d.size()==1, "view owns no mutable model storage");
    }

    @Test
    void invalidWriters() {
        Drawing d = new Drawing(120,100);
        d.add(LINE);
        for (String payload : Arrays.asList(null, "one\nx;two", "one\rx;two", "missing")) {
            var format = new DrawFormat();
            format.register("x",Line.class,3,fields -> LINE, shape -> payload);
            assertThrows(IllegalArgumentException.class, () -> format.encode(d));
        }
    }

    @Test
    void editsAreAtomicAndIteratorIsStable() {
        Drawing d = new Drawing(200,100);
        List<Diff> events = new ArrayList<>();
        Subscriber log = events::add;
        d.subscribe(log);
        d.add(LINE);
        var it = d.iterator();
        d.add(BOX);
        assertTrue(it.next() == LINE && !it.hasNext(), "snapshot iterator");
        assertThrows(UnsupportedOperationException.class, it::remove);
        assertThrows(UnsupportedOperationException.class, LINE.points()::clear);
        assertThrows(UnsupportedOperationException.class, events.get(0).changes()::clear);
        assertTrue(d.hit(A) == 1 && !LINE.includes(new Pt(5,45)), "topmost and segment");
        assertTrue(!OVAL.includes(A) && TEXT.includes(B), "ellipse and text");
        d.move(List.of(1,0,1), new Shift(2, -4));
        var delta = events.get(2);
        assertTrue(delta.changes().size() == 2 && delta.from()==2 && delta.to()==3, "one batch");
        assertTrue(delta.changes().get(0).before()==LINE && delta.changes().get(1).after()==d.get(1), "payload");
        assertTrue(d.get(1).first().equals(A.plus(2,-4)) && BOX.first().equals(A), "immutable");
        assertThrows(IndexOutOfBoundsException.class, () -> d.delete(List.of(0,3)));
        assertThrows(IllegalArgumentException.class, () -> d.move(List.of(0,1),new Shift(10_000_000, 0)));
        d.move(List.of(1),new Shift(0, 0));
        d.delete(List.of());
        assertTrue(d.size()==2 && events.size()==3, "no partial edits");
        d.unsubscribe(log);
        d.delete(List.of(0,1));
        assertTrue(d.size()==0 && events.size()==3, "unsubscribe");
    }

    @Test
    void shapeCopiesAndFormat() {
        Drawing d = new Drawing(200,100);
        var f = format();
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT)) {
            d.add(s);
            assertTrue(s.move(new Shift(1, 1)).getClass()==s.getClass() && s.style(StyleChange.both(3,true)).rgb()==0xff000003,"copy type/style");
        }
        assertThrows(IllegalArgumentException.class, () -> new Rectangle(A,A.plus(0,10),0,true));
        assertThrows(IllegalArgumentException.class, () -> new Circle(A,A.plus(3,0),0,false));
        assertTrue(new Line(A,A.plus(0,8),7).includes(A.plus(0,3)) &&
                new Line(A,A.plus(8,0),7).includes(A.plus(3,0)), "axis-aligned lines");
        assertThrows(IllegalArgumentException.class, () -> new Text(B,A,0,12,"bad box"));
        var wide = new DrawFormat();
        wide.register("seg",Line.class,7,
                row -> new Line(new Pt(row.number(), row.number()),
                        new Pt(row.number(), row.number()), row.number()),
                s -> s.origin().x()+";"+s.origin().y()+";"+s.destination().x()+";"+
                        s.destination().y()+";" + s.rgb() + ";solid");
        String sample="90,90\nseg;5;6;32;48;-16777216;solid\n";
        var segment=wide.decode(sample);
        assertTrue(segment.get(0).points().equals(List.of(A,B)) && sample.equals(wide.encode(segment)), "seven fields");
        String second="90,90\nseg;8;12;14;16;-42;solid\n";
        assertTrue(second.equals(wide.encode(wide.decode(second))), "independent coordinates");
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT)) {
            boolean area = s==BOX || s==OVAL;
            assertTrue(s.fillable()==area && s.style(StyleChange.fill(true)).filled()==area, "fill capability");
            Shape copy = s.style(StyleChange.fill(true)).move(new Shift(1, 2)).style(StyleChange.color(7));
            assertTrue(copy.filled()==area && !copy.style(StyleChange.fill(false)).filled(), "style and move");
            Drawing example = new Drawing(90,90);
            example.add(copy);
            Shape loaded = f.decode(f.encode(example)).get(0);
            assertTrue(loaded.fillable()==area && loaded.filled()==area && loaded.rgb()==copy.rgb(), "load style");
        }
        for (String invalid : List.of("\u200b","\u00a0","A\ud800B","\udc00","\t"))
            assertThrows(IllegalArgumentException.class, () -> new Text(B,new Pt(120,32),7,16,invalid));
        Drawing unicode = new Drawing(90,90);
        unicode.add(new Text(B,new Pt(120,32),7,16,"A😀Б"));
        assertTrue(((Text)f.decode(f.encode(unicode)).get(0)).value().equals("A😀Б"), "valid UTF-16");
        String text="80,80\ntext;1,20;50,1;-16777216;12;;A;Б;;\n";
        assertTrue(text.equals(f.encode(f.decode(text))), "literal separators");
        String data = f.encode(d);
        assertTrue(data.equals(f.encode(f.decode(data))) && data.contains(TEXT.value()), "round trip");
    }

    @Test
    void readsLegacyFilesAndRejectsInvalidRows() throws Exception {
        var f = format();
        String original = Files.readString(Path.of("examples/esimerkki.draw"));
        String lf = original.replace("\r\n", "\n");
        for (String input : List.of(lf, lf.replace("\n", "\r\n"))) {
            Drawing legacy = f.decode(input);
            assertTrue(legacy.size()==105 && f.encode(legacy).equals(lf),
                    input.contains("\r") ? "legacy CRLF" : "legacy LF");
        }
        for (String bad : List.of("", "0,1", "3,4\nfoo", "1,2\nrect;1,2;0,0;0;2",
                "1,2\nline;1,;0,0;0", "1,2\ntext;1,1;2,2;0;12;", "1,2\nline;1,1;2,2;0;bad"))
            assertThrows(IllegalArgumentException.class, () -> f.decode(bad));
    }

    @Test
    void malformedRowReportsItsOwnLineNumber() {
        String data = "90,90\nline;5,6;32,48;123\nrect;1,1;5,6;0;2\n";
        var error = assertThrows(IllegalArgumentException.class, () -> format().decode(data));
        assertTrue(error.getMessage().contains("Строка 3"));
    }

    @Test
    void independentReadProjectionOnlyExposesSnapshots() {
        Drawing d = new Drawing(100, 100);
        Drawing.Read read = d.read();
        List<Diff> changes = new ArrayList<>();
        read.subscribe(changes::add);
        d.add(LINE);
        var snapshot = read.snapshot();
        d.add(BOX);
        assertTrue(snapshot.equals(List.of(LINE)));
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertTrue(read.size() == 2 && changes.size() == 2);
    }
}
