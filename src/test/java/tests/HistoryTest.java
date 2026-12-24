package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.*;
import logic.*;
import shapes.*;
import static tests.Fixtures.*;

final class HistoryTest {
    @Test
    void replayGroup() {
        Drawing d = new Drawing(200,120);
        d.add(LINE);
        d.add(BOX);
        d.add(TEXT);
        var screen = new ArrayList<Shape>(List.of(LINE,BOX,TEXT));
        d.subscribe(diff -> diff.applyTo(screen));
        d.delete(List.of(2,0));
        d.undo();
        assertTrue(screen.equals(List.of(LINE,BOX,TEXT)), "undo reinserts original layers");
        d.redo();
        assertTrue(screen.equals(List.of(BOX)), "redo replays the same indices");
    }

    @Test
    void newBranchDropsRedoOnlyAfterEffectiveEdit() {
        Drawing isolated = new Drawing(80,80);
        isolated.add(BOX);
        var selection = new ArrayList<>(List.of(0));
        isolated.move(selection, new Shift(5, 6));
        Shape moved = isolated.get(0);
        selection.clear();
        isolated.undo();
        isolated.redo();
        assertTrue(isolated.get(0)==moved, "redo ignores subsequent selection changes");
        isolated.undo();
        isolated.style(List.of(0), StyleChange.fill(BOX.filled()));
        assertTrue(isolated.canRedo(), "no-op style keeps redo");
        isolated.delete(List.of(0));
        assertTrue(!isolated.canRedo() && isolated.version()==3, "new branch after undo");
    }

    @Test
    void undoAndRedoRestoreOrderAndVersions() {
        Drawing d = new Drawing(80,80);
        List<Diff> log = new ArrayList<>();
        d.subscribe(diff -> {
            assertTrue(diff.to()==d.version() && d.canUndo()==(d.version()!=0), "committed before dispatch");
            assertThrows(IllegalStateException.class, d::undo);
            log.add(diff);
        });
        d.undo();
        d.redo();
        assertTrue(log.isEmpty() && !d.canUndo() && !d.canRedo(), "empty stacks");
        d.add(LINE);
        d.undo();
        assertTrue(!d.canUndo() && d.canRedo() && d.size()==0, "undo add");
        d.redo();
        assertTrue(d.get(0)==LINE && d.version()==1, "redo add");
        d.add(BOX);
        d.add(TEXT);
        d.add(OVAL);
        var group = new ArrayList<>(List.of(3,1));
        d.move(group,new Shift(4, -2));
        group.clear();
        assertTrue(d.get(1).first().equals(A.plus(4,-2)) && d.get(3).first().equals(B.plus(4,-2)), "group move");
        d.undo();
        assertTrue(d.get(1)==BOX && d.get(3)==OVAL, "undo move");
        d.redo();
        assertTrue(d.get(1).first().equals(A.plus(4,-2)), "redo move");
        d.delete(List.of(2,0));
        assertTrue(d.size()==2 && log.get(log.size()-1).changes().get(1).index()==2, "delete indices");
        d.undo();
        Diff inverse = log.get(log.size()-1);
        assertTrue(d.get(0)==LINE && d.get(2)==TEXT && inverse.changes().get(0).before()==null, "restore order");
        d.redo();
        assertTrue(d.size()==2 && d.get(0) instanceof Rectangle && d.get(1) instanceof Circle, "redo delete");
        long discarded = d.version();
        d.undo();
        d.style(List.of(0), StyleChange.fill(true));
        assertThrows(IndexOutOfBoundsException.class, () -> d.move(List.of(0,42),new Shift(1, 1)));
        assertTrue(d.canRedo(), "empty and invalid edits preserve redo");
        d.style(List.of(0,1), StyleChange.both(88,false));
        assertTrue(!d.canRedo() && d.version()>discarded && !d.get(1).filled(), "fresh branch");
        d.undo();
        assertTrue(d.get(0)==LINE && d.get(1).filled(), "undo style");
        while (d.canUndo()) d.undo();
        assertTrue(d.size()==0 && d.version()==0, "back to root");
        while (d.canRedo()) d.redo();
        assertTrue(d.size()==4 && !d.get(1).filled(), "redo chain");
        Drawing loaded=format().decode(format().encode(d));
        assertTrue(loaded.size()==4 && loaded.version()==0 && !loaded.canUndo(), "no persisted history");
    }

    @Test
    void mixedStylesAndReentrantEdits() {
        Drawing batch = new Drawing(80,80);
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT)) batch.add(s);
        List<Diff> events = new ArrayList<>();
        batch.subscribe(events::add);
        batch.style(List.of(0,1,2,3,2), StyleChange.both(77,true));
        assertTrue(events.size()==1 && events.get(0).changes().size()==4 && batch.get(2).filled()
                && !batch.get(0).filled() && !batch.get(3).filled(), "mixed style in one command");
        batch.undo();
        assertTrue(batch.get(1)==BOX && batch.get(2)==OVAL && events.get(1).to()==4, "restore mixed state");
        batch.redo();
        assertTrue(batch.get(1).filled() && batch.get(2).filled() && events.get(2).to()==5, "redo mixed style");
        var nested = new Shape(List.of(A),0) {
            protected Shape copy(List<Pt> p,int rgb,boolean fill) { batch.undo(); return this; }
            public boolean includes(Pt p) { return false; }
        };
        batch.add(nested);
        assertThrows(IllegalStateException.class, () -> batch.move(List.of(1,4),new Shift(2, 3)));
        assertTrue(batch.version()==6 && !batch.canRedo() && batch.get(4)==nested && events.size()==4,
                "no reentrant history during planning");
        batch.undo();
        assertTrue(batch.version()==5 && batch.size()==4, "guard released after failure");
    }
}
