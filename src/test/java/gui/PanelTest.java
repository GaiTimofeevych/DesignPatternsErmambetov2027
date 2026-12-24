package gui;

import shapes.StyleChange;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import shapes.Shift;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.*;
import javax.swing.*;
import app.*;
import app.Action;
import setup.Catalog;
import view.*;
import shapes.Pt;

final class PanelTest {
    @Test
    void dragAndRebind() throws Exception {
        SwingUtilities.invokeAndWait(() -> new PanelCheck().dragAndRebind());
    }

    @Test
    void exportDuringMove() throws Exception {
        SwingUtilities.invokeAndWait(() -> new PanelCheck().exportDuringMove());
    }

    @Test
    void exportSelection() throws Exception {
        SwingUtilities.invokeAndWait(() -> new PanelCheck().exportSelection());
    }

    @Test
    void palette() throws Exception {
        SwingUtilities.invokeAndWait(() -> new PanelCheck().palette());
    }

    @Test
    void editAndReopen() throws Exception {
        SwingUtilities.invokeAndWait(() -> new PanelCheck().editAndReopen());
    }
}

final class PanelCheck implements Dialogs, FilesStore {
    final Catalog catalog = new Catalog(() -> Optional.of(new TextTool.Caption("Я;A",20,48)));
    final DrawGUI panel = new DrawGUI(this,this,catalog);
    final Controller c = panel.controller;
    final Map<String,AbstractButton> buttons = new HashMap<>();
    CanvasPanel canvas;
    byte[] data;
    int errors;
    public Choice confirmChanges() { return Choice.DISCARD; }
    public Recovery recover(Path p,String message) { errors++; return Recovery.CANCEL; }
    public Path chooseSave(String ext) { return Path.of("test."+ext); }
    public Path chooseOpen() { return Path.of("test.draw"); }
    public boolean overwrite(Path p) { return true; }
    public boolean exists(Path p) { return data!=null; }
    public String read(Path p) { return new String(data,java.nio.charset.StandardCharsets.UTF_8); }
    public void write(Path p,byte[] bytes) { data=bytes; }

    void index(Component component) {
        if (component instanceof CanvasPanel a) canvas=a;
        if (component instanceof AbstractButton b) buttons.put(b.getText(),b);
        if (component instanceof JMenu menu) for (var item : menu.getMenuComponents()) index(item);
        else if (component instanceof Container group) for (var child : group.getComponents()) index(child);
    }
    void click(String text) {
        assertTrue(buttons.containsKey(text) && buttons.get(text).isEnabled(),text);
        buttons.get(text).doClick(0);
    }
    void key(String key) {
        Object action=canvas.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(key));
        canvas.getActionMap().get(action).actionPerformed(new ActionEvent(canvas,0,key));
    }
    void mouse(int id,int x,int y,int flags) {
        canvas.dispatchEvent(new MouseEvent(canvas,id,1,flags,x,y,1,false,
                id==MouseEvent.MOUSE_DRAGGED ? 0 : MouseEvent.BUTTON1));
    }
    void drag(int x,int y,int a,int b,boolean shift) {
        int flags=shift?InputEvent.SHIFT_DOWN_MASK:0;
        mouse(MouseEvent.MOUSE_PRESSED,x,y,flags);
        mouse(MouseEvent.MOUSE_DRAGGED,a,b,flags|InputEvent.BUTTON1_DOWN_MASK);
        mouse(MouseEvent.MOUSE_RELEASED,a,b,flags);
    }
    void point(int x,int y) { drag(x,y,x,y,false); }
    BufferedImage paint() {
        var image=new BufferedImage(500,380,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        try { canvas.paint(g); } finally { g.dispose(); }
        return image;
    }
    void editAndReopen() {
        index(panel);
        canvas.setSize(canvas.getPreferredSize());
        assertTrue(!buttons.get("Отменить").isEnabled() && !buttons.get("Удалить").isEnabled(),"initial");
        click("Прямоугольник"); click("Заливка");
        drag(10,10,40,40,false);
        click("Эллипс"); drag(60,10,90,40,false);
        assertTrue(paint().getRGB(20,20)!=-1 && paint().getRGB(75,25)!=-1,"canvas");
        click("Выделение");
        c.selectAll();
        assertTrue(buttons.get("Удалить").isEnabled() && buttons.get("Снять выделение").isEnabled(),
                "direct selection updates the menu");
        var gesture = c.beginGesture(c.document());
        assertTrue(!buttons.get("Удалить").isEnabled() && !buttons.get("Отменить").isEnabled(),
                "gesture locks actions without a mouse event");
        c.endGesture(gesture);
        assertTrue(buttons.get("Удалить").isEnabled(), "gesture releases menu actions");
        c.clearSelection();
        assertTrue(!buttons.get("Удалить").isEnabled(), "direct clear updates the menu");
        point(20,20);
        drag(75,25,80,30,true);
        assertTrue(panel.session().selected().size()==2 && c.document().get(0).first().equals(new Pt(15,15))
                && c.document().get(1).first().equals(new Pt(65,15)),"group");
        click("Удалить"); assertTrue(c.document().size()==0,"delete");
        click("Отменить"); assertTrue(c.document().size()==2,"undo");
        click("Повторить"); assertTrue(c.document().size()==0,"redo");
        click("Многоугольник"); point(15,10); point(80,10);
        assertTrue(!buttons.get("Цвет").isEnabled() && !buttons.get("Заливка").isEnabled(),"style lock");
        click("Сохранить как…");
        assertTrue(panel.session().inGesture() && c.document().size()==0, "save keeps multipoint draft");
        key("ENTER"); assertTrue(c.document().size()==0,"unfinished");
        point(50,90); key("ESCAPE"); key("ENTER"); assertTrue(c.document().size()==0,"escape");
        point(10,10); click("Линия"); key("ENTER"); assertTrue(!panel.session().inGesture(),"switch");
        click("Многоугольник"); point(15,10); point(80,10); point(50,90); key("ENTER");
        assertTrue(c.document().size()==1 && buttons.get("Цвет").isEnabled(),"commit");
        click("Текст"); point(120,150);
        assertTrue(c.document().size()==2,"text");
        var img=paint();
        int ink=0;
        for(int x=120;x<168;x++)for(int y=130;y<150;y++)if(img.getRGB(x,y)!=-1)ink++;
        assertTrue(ink>0,"glyphs");
        click("Сохранить");
        assertTrue(!buttons.get("Сохранить").isEnabled(),"saved");
        final boolean[] pumped = {false};
        SwingUtilities.invokeLater(() -> pumped[0]=c.state()==Controller.State.BUSY && !buttons.get("Отменить").isEnabled() && !buttons.get("Линия").isEnabled() && !c.undo());
        byte[] saved = data;
        click("Экспорт PNG…");
        assertTrue(pumped[0] && data[0]==(byte)137 && data[1]==80 && buttons.get("Линия").isEnabled(),"worker, EDT and busy controls");
        data=saved;
        var old=c.document();
        click("Выделить всё"); click("Удалить"); click("Открыть…");
        assertTrue(c.document()!=old && c.document().size()==2 && !buttons.get("Отменить").isEnabled(),"open and bind");
        var valid=c.document();
        data=new byte[]{42}; click("Открыть…");
        assertTrue(errors==1 && c.document()==valid,"bad read");
        click("Линия"); drag(5,5,100,5,false);
        assertTrue(buttons.get("Отменить").isEnabled() && c.document().size()==3,"new subscription");
    }
    void palette() {
        index(panel);
        canvas.setSize(canvas.getPreferredSize());
        click("Прямоугольник");
        drag(10,10,40,40,false);
        drag(60,10,90,40,false);
        click("Заливка");
        click("Выделить всё");
        AbstractButton fill=buttons.get("Заливка");
        assertTrue(fill.isEnabled() && !fill.isSelected(),"group overrides next fill");
        long before=c.document().version();
        click("Заливка");
        assertTrue(c.document().version()==before+1 && c.document().get(0).filled()
                && c.document().get(1).filled(),"one click, one group command");
        click("Отменить");
        assertTrue(!fill.isSelected(),"undo sync");
        click("Прямоугольник");
        assertTrue(fill.isSelected(),"next style independent");
        drag(110,10,140,40,false);
        click("Выделить всё");
        assertTrue(fill.getText().contains("разная") && !fill.isSelected(),"mixed");
        click("Заливка");
        assertTrue(fill.isSelected() && c.document().get(0).filled(),"mixed to on");
        mouse(MouseEvent.MOUSE_PRESSED,20,20,0);
        var target=c.selection();
        before=c.document().version();
        assertTrue(!fill.isEnabled() && !c.style(target, StyleChange.fill(false)) && !c.undo()
                && !c.move(target,new Shift(2, 2)) && !c.delete(target) && panel.session().inGesture()
                && before==c.document().version(),"gesture policy");
        mouse(MouseEvent.MOUSE_RELEASED,22,22,0);
        assertTrue(fill.isEnabled() && c.document().version()==before+1,"gesture completed");
    }
    void dragAndRebind() {
        index(panel);
        canvas.setSize(canvas.getPreferredSize());
        click("Прямоугольник");
        mouse(MouseEvent.MOUSE_PRESSED,10,10,0);
        mouse(MouseEvent.MOUSE_DRAGGED,40,40,InputEvent.BUTTON1_DOWN_MASK);
        click("Сохранить как…");
        assertTrue(!panel.session().inGesture() && c.document().size()==0, "dialog ends uncommitted drag");
        drag(80,80,110,110,false);
        assertTrue(c.document().get(0).first().equals(new Pt(80,80)), "fresh origin after modal dialog");
        click("Заливка");
        drag(20,20,50,50,false);
        assertTrue(paint().getRGB(30,30)!=-1, "filled layer in projection");
        click("Выделить всё");
        click("Удалить");
        assertTrue(paint().getRGB(30,30)==-1, "removed layers no longer visible");
        click("Отменить");
        assertTrue(paint().getRGB(30,30)!=-1, "undo restores projection");
        assertTrue(c.saveAs(), "save before direct replacement");
        var oldSession = panel.session();
        assertTrue(c.create(314,238) && canvas.getPreferredSize().equals(new Dimension(314,238))
                && panel.session()!=oldSession && buttons.get("Линия").isEnabled()
                && paint().getRGB(30,30)==-1, "direct new binds and restores controls");
        assertTrue(c.open() && c.document().size()==2 && paint().getRGB(30,30)!=-1,
                "direct open binds initial snapshot");
        assertTrue(!c.undo() && !buttons.get("Отменить").isEnabled(), "opened history is empty");
    }

    private int[] exportedPixels() {
        assertTrue(c.export(), "PNG request");
        try {
            var image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(data));
            int width = c.document().width(), height = c.document().height();
            assertTrue(image!=null && image.getWidth()==width && image.getHeight()==height, "PNG dimensions");
            return image.getRGB(0,0,width,height,null,0,width);
        } catch (java.io.IOException e) {
            throw new AssertionError("Invalid PNG",e);
        }
    }

    void exportSelection() {
        index(panel);
        canvas.setSize(canvas.getPreferredSize());
        click("Прямоугольник");
        click("Заливка");
        drag(80,60,20,20,false);
        click("Выделение");
        assertTrue(c.save() && c.state()==Controller.State.CLEAN, "saved source");
        var path = c.path();
        c.selectAll();
        assertTrue(c.move(c.selection(),new Shift(5,5)), "move after save");
        var selected = c.selection();
        long version = c.document().version();
        int[] marked = exportedPixels();
        assertTrue(marked[40*c.document().width()+40]!=Color.WHITE.getRGB(), "export contains the layer");
        assertTrue(c.selection()==selected && !selected.indices().isEmpty() && path.equals(c.path())
                && c.state()==Controller.State.DIRTY && c.document().version()==version, "export leaves edits intact");
        c.clearSelection();
        assertTrue(Arrays.equals(marked,exportedPixels()), "export never includes selection handles");
        assertTrue(c.undo() && c.state()==Controller.State.CLEAN, "undo returns to original save point");
    }

    void exportDuringMove() {
        index(panel);
        canvas.setSize(canvas.getPreferredSize());
        var export = buttons.get("Экспорт PNG…");
        var events = new ArrayList<logic.Diff>();
        c.document().subscribe(events::add);
        click("Прямоугольник");
        drag(10,10,50,50,false);
        click("Выделение");
        mouse(MouseEvent.MOUSE_PRESSED,20,20,0);
        assertTrue(panel.session().inGesture() && !export.isEnabled()
                && !c.available(Action.EXPORT), "no export menu during move");
        export.doClick(0);
        assertTrue(!c.export() && data==null && c.state()==Controller.State.DIRTY
                && events.size()==1, "export refused before nested event loop");

        // With export refused the EDT delivers release normally. Only this delta may commit.
        mouse(MouseEvent.MOUSE_RELEASED,30,30,0);
        assertTrue(!panel.session().inGesture() && export.isEnabled() && buttons.get("Отменить").isEnabled()
                && c.document().get(0).first().equals(new Pt(20,20)), "release ends move");
        point(100,100);
        assertTrue(c.document().version()==2 && events.size()==2
                && c.document().get(0).first().equals(new Pt(20,20)), "no delayed movement");
        click("Отменить");
        mouse(MouseEvent.MOUSE_PRESSED,20,20,0);
        key("ESCAPE");
        assertTrue(export.isEnabled() && !panel.session().inGesture(), "Esc restores export");
        click("Экспорт PNG…");
        point(100,100);
        assertTrue(data!=null && data[0]==(byte)137 && c.document().version()==1
                && c.document().get(0).first().equals(new Pt(10,10)), "export after cancel");
        mouse(MouseEvent.MOUSE_PRESSED,20,20,0);
        click("Сохранить как…");
        point(100,100);
        assertTrue(!panel.session().inGesture() && c.document().version()==1 && events.size()==3
                && c.document().get(0).first().equals(new Pt(10,10)), "modal command cancels move");
    }
}
