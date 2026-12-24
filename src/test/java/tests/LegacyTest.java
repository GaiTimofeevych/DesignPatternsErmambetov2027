package tests;

import actions.LegacyHistory;
import java.util.List;
import logic.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static tests.Fixtures.*;

final class LegacyTest {
    @Test
    void restoresGroupAndRejectsBrokenReplay() {
        var d = new Drawing(100,100);
        var history = new LegacyHistory(d);
        d.add(LINE);
        d.add(TEXT);
        d.add(BOX);
        d.delete(List.of(0,2));
        history.undo();
        assertTrue(d.size()==3 && d.get(0)==LINE && d.get(1)==TEXT && d.get(2)==BOX,"legacy undo group");
        history.redo();
        assertTrue(d.size()==1 && d.get(0)==TEXT,"legacy redo group");
        long old = d.version();
        var broken = new Diff(0,1,List.of(new Diff.Change(0,TEXT,null), new Diff.Change(1,BOX,null)));
        assertThrows(IllegalArgumentException.class, () -> d.replay(broken,false));
        assertTrue(d.version()==old && d.size()==1 && d.get(0)==TEXT,"reject before first removal");
        d.unsubscribe(history);
    }
}
