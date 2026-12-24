package tests;

import java.util.*;
import logic.*;
import shapes.*;

/** Recorded snapshot replay test, intentionally outside the editor and its history. */
public class Stress {
    public static void main(String[] args) {
        var random = new Random(741);
        var format = new setup.Catalog(Optional::empty).format();
        var d = new Drawing(320,240);
        var versions = new HashMap<Long,String>();
        var done = new ArrayDeque<Long>();
        var redo = new ArrayDeque<Long>();
        var events = new ArrayList<Diff>();
        d.subscribe(events::add);
        long id = 0;
        versions.put(0L,format.encode(d));
        for (int step=0; step<5000; step++) {
            long before = d.version();
            int count = events.size();
            int choice = random.nextInt(7);
            var selected = new ArrayList<Integer>();
            for (int i=0; i<d.size(); i++) if (random.nextBoolean()) selected.add(i);
            long expected = before;
            switch (choice) {
                case 0 -> {
                    if (!done.isEmpty()) { redo.push(before); expected=done.pop(); }
                    d.undo();
                }
                case 1 -> {
                    if (!redo.isEmpty()) { done.push(before); expected=redo.pop(); }
                    d.redo();
                }
                default -> {
                    String prev = versions.get(before);
                    Pt p = new Pt(step%120,random.nextInt(200));
                    switch (choice) {
                        case 2 -> d.add(new Line(p,p.plus(3,9),step));
                        case 3 -> d.add(new Polygon(List.of(p,p.plus(30,0),p.plus(0,14)),step,true));
                        case 4 -> d.delete(selected);
                        case 5 -> d.move(selected,new Shift(random.nextInt(5)-2,random.nextInt(5)-2));
                        case 6 -> d.style(selected,step,false);
                    }
                    String current = format.encode(d);
                    if (!current.equals(prev)) {
                        done.push(before);
                        redo.clear();
                        expected=++id;
                        versions.put(id,current);
                    }
                }
            }
            if (expected!=d.version() || !versions.get(expected).equals(format.encode(d))
                    || d.canUndo()==done.isEmpty() || d.canRedo()==redo.isEmpty()
                    || events.size()!=count+(expected==before?0:1))
                throw new AssertionError("state at step " + step);
            if (expected!=before) {
                Diff event = events.get(count);
                if (event.from()!=before || event.to()!=expected || event.changes().isEmpty())
                    throw new AssertionError("diff at step " + step);
            }
        }
        System.out.println("Stress PASS 5000 steps, " + id + " edits, " + events.size() + " events");
    }
}
