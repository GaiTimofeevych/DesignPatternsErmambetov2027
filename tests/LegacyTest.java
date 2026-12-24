package tests;

import actions.LegacyHistory;
import java.util.List;
import logic.*;
import static tests.AllTests.*;

final class LegacyTest {
    static void run() {
        var d = new Drawing(100,100);
        var history = new LegacyHistory(d);
        d.add(LINE);
        d.add(TEXT);
        d.add(BOX);
        d.delete(List.of(0,2));
        history.undo();
        check(d.size()==3 && d.get(0)==LINE && d.get(1)==TEXT && d.get(2)==BOX,"legacy undo group");
        history.redo();
        check(d.size()==1 && d.get(0)==TEXT,"legacy redo group");
        long old = d.version();
        var broken = new Diff(0,1,List.of(new Diff.Change(0,TEXT,null), new Diff.Change(1,BOX,null)));
        rejects(IllegalArgumentException.class, () -> d.replay(broken,false));
        check(d.version()==old && d.size()==1 && d.get(0)==TEXT,"reject before first removal");
        d.unsubscribe(history);
    }
}
