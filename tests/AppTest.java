package tests;

import shapes.Shift;
import app.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import logic.*;
import view.Interaction;
import static tests.AllTests.*;
import static app.Controller.Action.*;
import static app.Controller.State.*;

final class AppTest implements Dialogs, FilesStore {
    private final Path file = Path.of("a.draw"), other = Path.of("b.draw");
    private Path target = file, source = file;
    private Choice answer = Choice.CANCEL;
    private Recovery recovery = Recovery.CANCEL;
    private boolean broken, replace = true;
    private int errors, confirmations;
    private final Map<Path,byte[]> disk = new HashMap<>();
    final Controller c;
    AppTest() { this(null,format()); }
    AppTest(FilesStore store, DrawFormat codec) {
        c = new Controller(this,store==null ? this : store,codec,this::render);
    }

    private byte[] render(Drawing.Read document) {
        check(document==c.document(),"PNG read projection");
        blocked(BUSY);
        return new byte[]{1,2};
    }
    private void blocked(Controller.State state) {
        long v = c.document().version();
        check(c.state()==state && Arrays.stream(Controller.Action.values()).noneMatch(a -> c.available(a)),
                "unavailable "+state);
        var group = c.selection();
        check(!c.add(LINE) && !c.move(group,new Shift(1, 2)) && !c.style(group,2,true) && !c.delete(group)
                && !c.undo() && !c.redo(),"edits blocked "+state);
        check(!c.open() && !c.save() && !c.saveAs() && !c.export() && !c.create(55,60)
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

    static void run() throws Exception {
        new AppTest().scenarios();
        new AppTest().recovery();
        new AppTest().notifications();
        new AppTest().actionAvailability();
        new AppTest().selection();
        badWriter();
        new AppTest().fileRoundTrip();
        new AppTest(FilesStore.DISK,format()).realDisk();
        Path tmp = Files.createTempFile("draw-test",".draw");
        try {
            FilesStore.DISK.write(tmp,"ёж".getBytes(StandardCharsets.UTF_8));
            check(FilesStore.DISK.exists(tmp) && FilesStore.DISK.read(tmp).equals("ёж"),"disk file");
        } finally { Files.deleteIfExists(tmp); }
    }

    private void fileRoundTrip() throws IOException {
        c.add(TEXT);
        c.add(BOX);
        check(c.save(), "save two layers through the writer");
        String original = read(file);
        var active = c.document();
        disk.put(file, (original + "bad;1\n").getBytes(StandardCharsets.UTF_8));
        check(!c.open() && c.document()==active && c.available(UNDO) && c.state()==CLEAN,
                "partial read never replaces document or history");
        disk.put(file, original.getBytes(StandardCharsets.UTF_8));
        check(c.open() && c.document()!=active && c.document().size()==2 && !c.available(UNDO),
                "complete read installs a fresh document");
        check(c.saveAs() && original.equals(read(file)), "UTF-8 and layer order survive a round trip");
    }

    private static void badWriter() {
        var f = new DrawFormat();
        f.register("line",shapes.Line.class,2, a -> LINE, s -> "\ud800");
        var test = new AppTest(null,f);
        var custom = test.c;
        custom.add(LINE);
        check(!custom.save() && test.errors==1 && test.disk.isEmpty() && custom.state()==DIRTY,
                "invalid extension data must not be silently replaced");
    }

    private void notifications() {
        var log = new ArrayList<Controller.State>();
        c.onStateChange(() -> log.add(c.state()));
        target = null;
        check(!c.saveAs() && log.equals(List.of(BUSY,CLEAN)), "cancel reports exit from BUSY");
        c.add(LINE);
        log.clear();
        target = file;
        broken = true;
        check(!c.saveAs() && log.equals(List.of(BUSY,DIRTY)), "failed write restores actions");
        broken = false;
        log.clear();
        check(c.saveAs() && log.equals(List.of(BUSY,CLEAN)), "success reports saved version");
        log.clear();
        check(c.quit() && log.equals(List.of(BUSY,CLOSED)), "closing is observable");
    }

    private void actionAvailability() {
        c.add(BOX);
        List<Boolean> deleting = new ArrayList<>();
        c.onStateChange(() -> deleting.add(c.available(DELETE)));
        c.selectAll();
        var gesture = c.beginGesture();
        c.endGesture(null);
        c.endGesture(gesture);
        c.clearSelection();
        c.selectAt(A,false);
        c.delete(c.selection());
        check(deleting.equals(List.of(true,false,true,false,true,false)), "only settled actions reach the UI");
    }

    private void selection() {
        c.add(BOX);
        c.selectAll();
        var old = c.selection();
        answer = Choice.DISCARD;
        check(c.create(100,100) && c.add(BOX),"replace with same layer and version");
        c.selectAll();
        var now = c.selection();
        var events = new ArrayList<Diff>();
        c.document().subscribe(events::add);
        check(!c.delete(old) && !c.move(old,new Shift(1, 1)) && !c.style(old,42,false)
                && events.isEmpty() && c.document().version()==1,"stale document");
        c.clearSelection();
        c.selectAll();
        check(!c.delete(now) && !c.delete(new Controller.Selection(c.document(),1,Set.of(0))),"expired selection");
        var selected = c.selection();
        check(c.style(selected,null,false) && !c.style(selected,null,true),"stale version");
        check(c.undo() && !c.delete(selected) && c.document().get(0)==BOX,"ABA after undo");
        var session = new Interaction(c);
        session.press(A,false,ViewTest.STYLE);
        int n = events.size();
        check(!c.style(c.selection(),42,true) && !c.undo() && !c.redo() && !c.add(LINE)
                && session.inGesture() && events.size()==n,"cannot bypass gesture");
        session.cancel();
        check(c.delete(c.selection()),"active selection after cancel");
        c.add(LINE);
        c.selectAll();
        check(!c.available(FILL) && !c.style(c.selection(),null,true),"not fillable");
    }

    private void realDisk() throws IOException {
        Path dir=Files.createTempDirectory("draw-io");
        Path good=dir.resolve("saved.draw");
        try {
            var diskController = c;
            diskController.add(BOX);
            target=dir;
            check(!diskController.save() && diskController.state()==DIRTY && diskController.path()==null,
                    "directory rejected");
            target=good;
            check(diskController.save() && Files.readString(good).contains("rect;"),"disk retry");
            var document=diskController.document();
            source=good;
            Files.writeString(good,"40,40\nline;0,0;1,1;3\nrect;1,1;1,3;7;1\n");
            check(!diskController.open() && document==diskController.document(),"invalid old geometry rollback");
            Files.write(good,new byte[]{(byte)0xff});
            check(!diskController.open() && document==diskController.document(),"malformed UTF-8 rollback");
            try (var files=Files.list(dir)) { check(files.count()==1,"no temporary debris"); }
        } finally { Files.deleteIfExists(good); Files.deleteIfExists(dir); }
    }

    private void scenarios() throws Exception {
        var original = c.document();
        var stale = new Interaction(c);
        stale.choose(ViewTest.catalog().tools().forShape(LINE));
        check(c.state()==CLEAN && !c.available(UNDO) && !c.available(DELETE),"new session");
        original.subscribe(diff -> check(!c.available(UNDO) && !c.quit() && !c.undo() && !c.add(LINE),"no reentry from diff"));
        c.add(BOX);
        c.selectAll();
        check(c.available(UNDO) && c.available(DELETE) && c.state()==DIRTY,"dirty");
        check(!c.quit() && c.state()==DIRTY && !c.create(100,100),"cancel replacement");
        answer=Choice.SAVE;
        target=null;
        check(!c.open() && c.document()==original && errors==0,"cancel save as");
        target=file;
        broken=true;
        check(!c.quit() && c.state()==DIRTY && errors==1 && c.path()==null,"failed save before quit");
        broken=false;
        check(c.saveAs() && c.state()==CLEAN && file.equals(c.path()),"save as");
        byte[] valid=disk.get(file);
        check(format().decode(read(file)).size()==1 && original.size()==1 && original.version()==1,"save callback");
        c.add(TEXT);
        c.undo();
        check(c.state()==CLEAN && !c.available(SAVE) && c.available(REDO),"saved node");
        c.redo();
        check(c.state()==DIRTY,"redo dirty");
        answer=Choice.DISCARD;
        disk.put(file,"2,2\nline;1,1;1,2;3\ninvalid".getBytes(StandardCharsets.UTF_8));
        check(!c.open() && c.document()==original && original.size()==2 && errors==2,"parse rollback");
        broken=true;
        check(!c.open() && c.document()==original && errors==3,"read rollback");
        target=other;
        check(!c.saveAs() && file.equals(c.path()) && errors==4,"failed save as retains path");
        broken=false;
        target=file;
        check(!c.export() && errors==5,"protect source");
        target=Path.of("image.png");
        check(c.export() && disk.get(target).length==2 && c.state()==DIRTY,"export is not save");
        disk.put(file,valid);
        stale.press(A,false,ViewTest.STYLE);
        check(c.open() && c.document()!=original && !c.available(UNDO),"replace after validated read");
        stale.release(B);
        check(c.state()==CLEAN && c.document().size()==1 && original.size()==2,"old document isolated");
        c.add(TEXT);
        answer=Choice.SAVE;
        check(c.create(200,140) && c.path()==null && read(file).contains(TEXT.value()),"save before new");
        c.add(BOX);
        target=other;
        check(c.quit() && c.state()==CLOSED && read(other).contains("rect;"),"terminal state");
        blocked(CLOSED);
    }

    private void recovery() throws Exception {
        c.add(LINE);
        broken=true;
        recovery=Recovery.RETRY;
        check(c.save() && errors==1 && c.state()==CLEAN,"retry same path");
        String first=read(file);
        c.add(BOX);
        replace=false;
        check(!c.saveAs() && confirmations==1 && read(file).equals(first) && c.state()==DIRTY,"deny overwrite");
        replace=true;
        check(c.saveAs() && confirmations==2 && c.state()==CLEAN,"allow overwrite");
        c.add(TEXT);
        broken=true;
        recovery=Recovery.OTHER;
        check(c.save() && c.path().equals(other) && read(other).contains(TEXT.value())
                && !read(file).contains(TEXT.value()),"save to another file");
        source=Path.of("missing");
        recovery=Recovery.OTHER;
        check(c.open() && c.document().size()==3 && c.path().equals(other),"read other");
        source=file;
        broken=true;
        recovery=Recovery.RETRY;
        check(c.open() && c.path().equals(file) && c.document().size()==2,"read retry");
        source=null;
        check(!c.open() && file.equals(c.path()),"cancel chooser");
        c.add(TEXT);
        answer=Choice.SAVE;
        source=Path.of("missing");
        check(!c.open() && c.state()==CLEAN && c.document().size()==3 && read(file).contains(TEXT.value()),
                "successful save followed by failed read");
        c.undo();
        check(c.state()==DIRTY && c.available(REDO),"dirty with redo");
        check(c.save() && c.state()==CLEAN && c.available(REDO),"callback cannot redo");
    }
}
