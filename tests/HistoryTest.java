package tests;

import java.util.*;
import logic.*;
import shapes.*;
import static tests.AllTests.*;

final class HistoryTest {
    private static void replayGroup() {
        Drawing d = new Drawing(200,120);
        d.add(LINE);
        d.add(BOX);
        d.add(TEXT);
        var screen = new ArrayList<Shape>(List.of(LINE,BOX,TEXT));
        d.subscribe(diff -> diff.applyTo(screen));
        d.delete(List.of(2,0));
        d.undo();
        check(screen.equals(List.of(LINE,BOX,TEXT)), "undo reinserts original layers");
        d.redo();
        check(screen.equals(List.of(BOX)), "redo replays the same indices");
    }

    static void run() {
        replayGroup();
        Drawing isolated = new Drawing(80,80);
        isolated.add(BOX);
        var selection = new ArrayList<>(List.of(0));
        isolated.move(selection, new Shift(5, 6));
        Shape moved = isolated.get(0);
        selection.clear();
        isolated.undo();
        isolated.redo();
        check(isolated.get(0)==moved, "redo ignores subsequent selection changes");
        isolated.undo();
        isolated.style(List.of(0), null, BOX.filled());
        check(isolated.canRedo(), "no-op style keeps redo");
        isolated.delete(List.of(0));
        check(!isolated.canRedo() && isolated.version()==3, "new branch after undo");
        Drawing d = new Drawing(80,80);
        List<Diff> log = new ArrayList<>();
        d.subscribe(diff -> {
            check(diff.to()==d.version() && d.canUndo()==(d.version()!=0), "committed before dispatch");
            rejects(IllegalStateException.class, d::undo);
            log.add(diff);
        });
        d.undo();
        d.redo();
        check(log.isEmpty() && !d.canUndo() && !d.canRedo(), "empty stacks");
        d.add(LINE);
        d.undo();
        check(!d.canUndo() && d.canRedo() && d.size()==0, "undo add");
        d.redo();
        check(d.get(0)==LINE && d.version()==1, "redo add");
        d.add(BOX);
        d.add(TEXT);
        d.add(OVAL);
        var group = new ArrayList<>(List.of(3,1));
        d.move(group,new Shift(4, -2));
        group.clear();
        check(d.get(1).first().equals(A.plus(4,-2)) && d.get(3).first().equals(B.plus(4,-2)), "group move");
        d.undo();
        check(d.get(1)==BOX && d.get(3)==OVAL, "undo move");
        d.redo();
        check(d.get(1).first().equals(A.plus(4,-2)), "redo move");
        d.delete(List.of(2,0));
        check(d.size()==2 && log.get(log.size()-1).changes().get(1).index()==2, "delete indices");
        d.undo();
        Diff inverse = log.get(log.size()-1);
        check(d.get(0)==LINE && d.get(2)==TEXT && inverse.changes().get(0).before()==null, "restore order");
        d.redo();
        check(d.size()==2 && d.get(0) instanceof Rectangle && d.get(1) instanceof Circle, "redo delete");
        long discarded = d.version();
        d.undo();
        d.style(List.of(0), null, true);
        rejects(IndexOutOfBoundsException.class, () -> d.move(List.of(0,42),new Shift(1, 1)));
        check(d.canRedo(), "empty and invalid edits preserve redo");
        d.style(List.of(0,1), 88, false);
        check(!d.canRedo() && d.version()>discarded && !d.get(1).filled(), "fresh branch");
        d.undo();
        check(d.get(0)==LINE && d.get(1).filled(), "undo style");
        while (d.canUndo()) d.undo();
        check(d.size()==0 && d.version()==0, "back to root");
        while (d.canRedo()) d.redo();
        check(d.size()==4 && !d.get(1).filled(), "redo chain");
        Drawing batch = new Drawing(80,80);
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT)) batch.add(s);
        List<Diff> events = new ArrayList<>();
        batch.subscribe(events::add);
        batch.style(List.of(0,1,2,3,2), 77, true);
        check(events.size()==1 && events.get(0).changes().size()==4 && batch.get(2).filled()
                && !batch.get(0).filled() && !batch.get(3).filled(), "mixed style in one command");
        batch.undo();
        check(batch.get(1)==BOX && batch.get(2)==OVAL && events.get(1).to()==4, "restore mixed state");
        batch.redo();
        check(batch.get(1).filled() && batch.get(2).filled() && events.get(2).to()==5, "redo mixed style");
        var nested = new Shape(List.of(A),0) {
            protected Shape copy(List<Pt> p,int rgb,boolean fill) { batch.undo(); return this; }
            public boolean includes(Pt p) { return false; }
        };
        batch.add(nested);
        rejects(IllegalStateException.class, () -> batch.move(List.of(1,4),new Shift(2, 3)));
        check(batch.version()==6 && !batch.canRedo() && batch.get(4)==nested && events.size()==4,
                "no reentrant history during planning");
        batch.undo();
        check(batch.version()==5 && batch.size()==4, "guard released after failure");
        Drawing loaded=DrawFormat.standard().decode(DrawFormat.standard().encode(d));
        check(loaded.size()==4 && loaded.version()==0 && !loaded.canUndo(), "no persisted history");
    }
}
