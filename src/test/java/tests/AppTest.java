package tests;

import shapes.StyleChange;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import shapes.Shift;
import app.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import logic.*;
import view.Interaction;
import static tests.Fixtures.*;
import static app.Action.*;
import static app.Controller.State.*;

final class AppTest implements Dialogs, FilesStore {
    private final Path file = Path.of("a.draw"), other = Path.of("b.draw");
    private Path target = file, source = file;
    private Choice answer = Choice.CANCEL;
    private Recovery recovery = Recovery.CANCEL;
    private boolean broken, replace = true;
    private int errors, confirmations;
    private final Map<Path,byte[]> disk = new HashMap<>();
    Controller c = new Controller(this,this,format(),this::render);

    Controller use(FilesStore store, DrawFormat codec) {
        c = new Controller(this,store,codec,this::render);
        return c;
    }

    private byte[] render(Drawing.Read document) {
        assertTrue(document==c.document(),"PNG read projection");
        blocked(BUSY);
        return new byte[]{1,2};
    }
    private void blocked(Controller.State state) {
        long v = c.document().version();
        assertTrue(c.state()==state && Arrays.stream(Action.values()).noneMatch(a -> c.available(a)),
                "unavailable "+state);
        var group = c.selection();
        assertTrue(!c.add(LINE) && !c.move(group,new Shift(1, 2)) && !c.style(group, StyleChange.both(2,true)) && !c.delete(group)
                && !c.undo() && !c.redo(),"edits blocked "+state);
        assertTrue(!c.open() && !c.save() && !c.saveAs() && !c.export() && !c.create(55,60)
                && !c.quit() && v==c.document().version(),"reentry blocked "+state);
    }
    public Choice confirmChanges() { blocked(BUSY); return answer; }
    public Path chooseOpen() { return source; }
    public Path chooseSave(String ext) { return target; }
    public boolean overwrite(Path path) { confirmations++; return replace; }
    public Recovery recover(Path path,String message) {
        errors++;
        blocked(BUSY);
        var next = recovery;
        recovery = Recovery.CANCEL;
        if (next!=Recovery.CANCEL) broken = false;
        if (next==Recovery.OTHER) target = source = other;
        return next;
    }
    public boolean exists(Path p) { return disk.containsKey(p); }
    public String read(Path p) throws IOException {
        if (broken || !exists(p)) throw new IOException("read");
        return new String(disk.get(p),StandardCharsets.UTF_8);
    }
    public void write(Path p, byte[] data) throws IOException {
        if (broken) throw new IOException("write");
        disk.put(p,data.clone());
        blocked(BUSY);
    }

    @Test
    void writesUtf8() throws IOException {
        Path tmp = Files.createTempFile("draw-test",".draw");
        try {
            var files = new DiskFiles();
            files.writeText(tmp, "ёж");
            assertTrue(files.exists(tmp) && files.read(tmp).equals("ёж"), "disk file");
        } finally { Files.deleteIfExists(tmp); }
    }

    @Test
    void fileRoundTrip() throws IOException {
        c.add(TEXT);
        c.add(BOX);
        assertTrue(c.save(), "save two layers through the writer");
        String original = read(file);
        var active = c.document();
        disk.put(file, (original + "bad;1\n").getBytes(StandardCharsets.UTF_8));
        assertTrue(!c.open() && c.document()==active && c.available(UNDO) && c.state()==CLEAN,
                "partial read never replaces document or history");
        disk.put(file, original.getBytes(StandardCharsets.UTF_8));
        assertTrue(c.open() && c.document()!=active && c.document().size()==2 && !c.available(UNDO),
                "complete read installs a fresh document");
        assertTrue(c.saveAs() && original.equals(read(file)), "UTF-8 and layer order survive a round trip");
    }

    @Test
    void badWriter() {
        var f = new DrawFormat();
        f.register("line",shapes.Line.class,2, a -> LINE, s -> "\ud800");
        var custom = use(this,f);
        custom.add(LINE);
        assertTrue(!custom.save() && errors==1 && disk.isEmpty() && custom.state()==DIRTY,
                "invalid extension data must not be silently replaced");
    }

    @Test
    void notifications() {
        var log = new ArrayList<Controller.State>();
        c.onStateChange(() -> log.add(c.state()));
        target = null;
        assertTrue(!c.saveAs() && log.equals(List.of(BUSY,CLEAN)), "cancel reports exit from BUSY");
        c.add(LINE);
        log.clear();
        target = file;
        broken = true;
        assertTrue(!c.saveAs() && log.equals(List.of(BUSY,DIRTY)), "failed write restores actions");
        broken = false;
        log.clear();
        assertTrue(c.saveAs() && log.equals(List.of(BUSY,CLEAN)), "success reports saved version");
        log.clear();
        assertTrue(c.quit() && log.equals(List.of(BUSY,CLOSED)), "closing is observable");
    }

    @Test
    void actionAvailability() {
        c.add(BOX);
        List<Boolean> deleting = new ArrayList<>();
        c.onStateChange(() -> deleting.add(c.available(DELETE)));
        c.selectAll();
        var gesture = c.beginGesture(c.document());
        c.endGesture(null);
        c.endGesture(gesture);
        c.clearSelection();
        c.selectAt(A,false);
        c.delete(c.selection());
        assertTrue(deleting.equals(List.of(true,false,true,false,true,false)), "only settled actions reach the UI");
    }

    @Test
    void selection() {
        c.add(BOX);
        c.selectAll();
        var old = c.selection();
        answer = Choice.DISCARD;
        assertTrue(c.create(100,100) && c.add(BOX),"replace with same layer and version");
        c.selectAll();
        var now = c.selection();
        var events = new ArrayList<Diff>();
        c.document().subscribe(events::add);
        assertTrue(!c.delete(old) && !c.move(old,new Shift(1, 1)) && !c.style(old, StyleChange.both(42,false))
                && events.isEmpty() && c.document().version()==1,"stale document");
        c.clearSelection();
        c.selectAll();
        assertTrue(!c.delete(now) && !c.delete(new Selection(c.document(),1,Set.of(0))),"expired selection");
        var selected = c.selection();
        assertTrue(c.style(selected, StyleChange.fill(false)) && !c.style(selected, StyleChange.fill(true)),"stale version");
        assertTrue(c.undo() && !c.delete(selected) && c.document().get(0)==BOX,"ABA after undo");
        var session = new Interaction(c);
        session.press(A,false,ViewTest.STYLE);
        int n = events.size();
        assertTrue(!c.style(c.selection(), StyleChange.both(42,true)) && !c.undo() && !c.redo() && !c.add(LINE)
                && session.inGesture() && events.size()==n,"cannot bypass gesture");
        session.cancel();
        assertTrue(c.delete(c.selection()),"active selection after cancel");
        c.add(LINE);
        c.selectAll();
        assertTrue(!c.available(FILL) && !c.style(c.selection(), StyleChange.fill(true)),"not fillable");
    }

    @Test
    void realDisk() throws IOException {
        Path dir=Files.createTempDirectory("draw-io");
        Path good=dir.resolve("saved.draw");
        try {
            var diskController = use(new DiskFiles(),format());
            diskController.add(BOX);
            target=dir;
            assertTrue(!diskController.save() && diskController.state()==DIRTY && diskController.path()==null,
                    "directory rejected");
            target=good;
            assertTrue(diskController.save() && Files.readString(good).contains("rect;"),"disk retry");
            var document=diskController.document();
            source=good;
            Files.writeString(good,"40,40\nline;0,0;1,1;3\nrect;1,1;1,3;7;1\n");
            assertTrue(!diskController.open() && document==diskController.document(),"invalid old geometry rollback");
            Files.write(good,new byte[]{(byte)0xff});
            assertTrue(!diskController.open() && document==diskController.document(),"malformed UTF-8 rollback");
            try (var files=Files.list(dir)) { assertTrue(files.count()==1,"no temporary debris"); }
        } finally { Files.deleteIfExists(good); Files.deleteIfExists(dir); }
    }

    @Test
    void cancelledOrFailedSavePreventsReplacement() {
        var original = c.document();
        assertTrue(c.state() == CLEAN && !c.available(UNDO) && !c.available(DELETE));
        original.subscribe(diff -> assertTrue(!c.available(UNDO) && !c.quit() && !c.undo() && !c.add(LINE)));
        c.add(BOX);
        c.selectAll();
        assertTrue(c.available(UNDO) && c.available(DELETE) && c.state() == DIRTY);
        assertTrue(!c.quit() && !c.create(100, 100));
        answer = Choice.SAVE;
        target = null;
        assertTrue(!c.open() && c.document() == original && errors == 0);
        target = file;
        broken = true;
        assertTrue(!c.quit() && c.state() == DIRTY && errors == 1 && c.path() == null);
    }

    @Test
    void undoReturnsToTheSavedVersion() throws IOException {
        c.add(BOX);
        assertTrue(c.saveAs() && c.state() == CLEAN && file.equals(c.path()));
        assertTrue(format().decode(read(file)).size() == 1 && c.document().version() == 1);
        c.add(TEXT);
        c.undo();
        assertTrue(c.state() == CLEAN && !c.available(SAVE) && c.available(REDO));
        c.redo();
        assertTrue(c.state() == DIRTY);
    }

    @Test
    void failedOpenAndSaveAsKeepTheDocumentAndPath() {
        c.add(BOX);
        assertTrue(c.save());
        var original = c.document();
        c.add(TEXT);
        answer = Choice.DISCARD;
        disk.put(file, "2,2\nline;1,1;1,2;3\ninvalid".getBytes(StandardCharsets.UTF_8));
        assertTrue(!c.open() && c.document() == original && original.size() == 2 && errors == 1);
        broken = true;
        assertTrue(!c.open() && c.document() == original && errors == 2);
        target = other;
        assertTrue(!c.saveAs() && file.equals(c.path()) && errors == 3 && c.state() == DIRTY);
    }

    @Test
    void exportProtectsTheSourceBeforeOfferingToOverwrite() throws IOException {
        c.add(BOX);
        assertTrue(c.save());
        String saved = read(file);
        c.add(TEXT);
        assertTrue(!c.export() && errors == 1 && confirmations == 0);
        target = Path.of("image.png");
        assertTrue(c.export() && disk.get(target).length == 2);
        assertTrue(c.state() == DIRTY && file.equals(c.path()) && saved.equals(read(file)));
    }

    @Test
    void replacingTheDocumentInvalidatesOldInput() {
        var original = c.document();
        var stale = new Interaction(c);
        stale.choose(ViewTest.catalog().tools().forShape(LINE));
        c.add(BOX);
        assertTrue(c.save());
        c.add(TEXT);
        answer = Choice.DISCARD;
        stale.press(A, false, ViewTest.STYLE);
        assertTrue(c.open() && c.document() != original && !c.available(UNDO));
        stale.release(B);
        assertTrue(c.state() == CLEAN && c.document().size() == 1 && original.size() == 2);
    }

    @Test
    void saveBeforeNewAndQuit() throws IOException {
        answer = Choice.SAVE;
        c.add(TEXT);
        assertTrue(c.create(200, 140) && c.path() == null && read(file).contains(TEXT.value()));
        c.add(BOX);
        target = other;
        assertTrue(c.quit() && c.state() == CLOSED && read(other).contains("rect;"));
        blocked(CLOSED);
    }

    @Test
    void recovery() throws Exception {
        c.add(LINE);
        broken=true;
        recovery=Recovery.RETRY;
        assertTrue(c.save() && errors==1 && c.state()==CLEAN,"retry same path");
        String first=read(file);
        c.add(BOX);
        replace=false;
        assertTrue(!c.saveAs() && confirmations==1 && read(file).equals(first) && c.state()==DIRTY,"deny overwrite");
        replace=true;
        assertTrue(c.saveAs() && confirmations==2 && c.state()==CLEAN,"allow overwrite");
        c.add(TEXT);
        broken=true;
        recovery=Recovery.OTHER;
        assertTrue(c.save() && c.path().equals(other) && read(other).contains(TEXT.value())
                && !read(file).contains(TEXT.value()),"save to another file");
        source=Path.of("missing");
        recovery=Recovery.OTHER;
        assertTrue(c.open() && c.document().size()==3 && c.path().equals(other),"read other");
        source=file;
        broken=true;
        recovery=Recovery.RETRY;
        assertTrue(c.open() && c.path().equals(file) && c.document().size()==2,"read retry");
        source=null;
        assertTrue(!c.open() && file.equals(c.path()),"cancel chooser");
        c.add(TEXT);
        answer=Choice.SAVE;
        source=Path.of("missing");
        assertTrue(!c.open() && c.state()==CLEAN && c.document().size()==3 && read(file).contains(TEXT.value()),
                "successful save followed by failed read");
        c.undo();
        assertTrue(c.state()==DIRTY && c.available(REDO),"dirty with redo");
        assertTrue(c.save() && c.state()==CLEAN && c.available(REDO),"callback cannot redo");
    }

    @Test
    void replacementDuringSelectionCannotLockTheNewDocument() {
        c.add(LINE);
        answer = Choice.DISCARD;
        var old = c.document();
        var input = new Interaction(c);
        c.onStateChange(() -> {
            c.onStateChange(() -> {});
            c.create(200, 100);
        });
        input.press(A, false, ViewTest.STYLE);
        input.release(B);
        assertTrue(c.document() != old && !input.inGesture());
        assertTrue(c.available(ADD) && c.available(EXPORT));
        assertTrue(c.add(BOX) && c.undo() && c.document().size() == 0);
        assertTrue(c.beginGesture(old) == null);
    }

    @Test
    void replacementDuringGestureStartReleasesTheLock() {
        var input = new Interaction(c);
        input.choose(ViewTest.catalog().tools().forShape(BOX));
        c.onStateChange(() -> {
            c.onStateChange(() -> {});
            c.create(180, 90);
        });
        input.press(A, false, ViewTest.STYLE);
        input.release(B);
        assertTrue(!input.inGesture() && c.document().size() == 0);
        assertTrue(c.available(ADD) && c.available(EXPORT));
    }

    @Test
    void toolChangeDuringGestureStartCancelsTheOldDraft() {
        var input = new Interaction(c);
        var tools = ViewTest.catalog().tools();
        input.choose(tools.forShape(BOX));
        c.onStateChange(() -> {
            c.onStateChange(() -> {});
            input.choose(tools.forShape(LINE));
        });
        input.press(A, false, ViewTest.STYLE);
        input.release(B);
        assertTrue(c.document().size() == 0 && !input.inGesture() && c.available(ADD));
        input.press(A, false, ViewTest.STYLE);
        input.release(B);
        assertTrue(c.document().size() == 1 && c.document().get(0) instanceof shapes.Line);
    }
}
