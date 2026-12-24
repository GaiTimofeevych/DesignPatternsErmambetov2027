package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.io.ByteArrayInputStream;
import java.util.*;
import javax.imageio.ImageIO;
import gui.SwingInk;
import logic.*;
import shapes.*;
import view.*;
import static tests.Fixtures.*;
import static tests.ViewTest.*;

final class PolygonTest {
    private static final Pt C = new Pt(70,6);
    private static final Pt MID = new Pt(30,16);

    @Test
    void validatesVerticesAndUsesEvenOddRule() {
        ArrayList<Pt> vertices = new ArrayList<>(List.of(A,B,C));
        Polygon triangle = new Polygon(vertices,0,true);
        vertices.clear();
        assertTrue(triangle.points().size()==3 && triangle.includes(MID)
                && triangle.includes(C) && !triangle.includes(new Pt(65,45)), "polygon hit and copy");
        assertThrows(IllegalArgumentException.class, () -> new Polygon(List.of(A,B),0,false));
        assertThrows(IllegalArgumentException.class, () -> new Polygon(List.of(A,B,A,C),0,false));
        assertThrows(IllegalArgumentException.class, () -> new Polygon(List.of(A,C,new Pt(15,6)),0,true));
        Polygon bow = new Polygon(List.of(A,new Pt(70,70),new Pt(5,70),C),0,true);
        assertTrue(bow.includes(new Pt(38,15)) && !bow.includes(new Pt(9,37)), "even odd");
    }

    @Test
    void draftHistoryAndFileRoundTrip() throws Exception {
        Polygon triangle = new Polygon(List.of(A,B,C),0,true);
        Tools tools = catalog().tools();
        var controller = new AppTest().c;
        controller.create(120,100);
        var d = controller.document();
        Interaction i = new Interaction(controller);
        List<Diff> log = new ArrayList<>();
        d.subscribe(log::add);
        Tool<?> tool = tools.forShape(triangle);
        i.choose(tool);
        click(i,A);
        click(i,C);
        i.finish();
        i.hover(B);
        Trace trace = new Trace();
        i.preview(trace);
        assertTrue(trace.paths==1 && trace.ovals==2 && log.isEmpty(), "two vertices remain draft");
        i.cancel();
        i.finish();
        assertTrue(!controller.available(app.Controller.Action.UNDO),"cancel");
        click(i,A);
        click(i,B);
        click(i,C);
        i.choose(tools.forShape(LINE));
        i.finish();
        assertTrue(d.size()==0,"switch discards draft");
        i.choose(tool);
        click(i,A);
        click(i,A);
        click(i,B);
        click(i,C);
        i.hover(new Pt(90,90));
        i.finish();
        i.finish();
        assertTrue(d.size()==1 && d.get(0).points().equals(List.of(A,B,C))
                && log.size()==1 && log.get(0).changes().size()==1, "exactly one add");
        controller.undo();
        assertTrue(d.size()==0 && !controller.available(app.Controller.Action.UNDO),"undo polygon");
        controller.redo();
        var image = ImageIO.read(new ByteArrayInputStream(SwingInk.png(d,tools)));
        assertTrue(image.getRGB(30,16)==0xff0055cc && image.getRGB(65,45)==-1,"polygon raster");
        i.choose(null);
        i.press(MID,false,STYLE);
        i.release(MID.plus(3,7));
        assertTrue(i.selected(0) && d.get(0).first().equals(A.plus(3,7)), "select and move");
        controller.delete(controller.selection());
        assertTrue(d.size()==0, "delete polygon");
        controller.undo();
        controller.undo();
        assertTrue(d.get(0).points().equals(triangle.points()), "undo delete and move");
        controller.redo();
        controller.redo();
        assertTrue(d.size()==0 && log.size()==9, "redo and event count");
        i.choose(tool);
        click(i,new Pt(0,0));
        assertTrue(!controller.undo() && !controller.redo() && i.inGesture(),"history locked during build");
        i.press(new Pt(1,1),false,new Tool.Style(42,false));
        i.release(new Pt(1,1));
        for (int n=2; n<1000; n++) click(i,new Pt(n,n%2));
        i.finish();
        assertTrue(d.get(0).rgb()==0xff0055cc && d.get(0).filled(),"first style");
        assertTrue(d.size()==1 && d.get(0).points().size()==1000,"1000 vertices");
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT,triangle)) controller.add(s);
        DrawFormat f = format();
        String raw = f.encode(d);
        Drawing restored = f.decode(raw);
        assertTrue(raw.equals(f.encode(restored)) && restored.get(0).points().equals(d.get(0).points())
                && restored.get(5).filled(), "mixed round trip");
        for (Shape s : restored) {
            Shape moved = s.move(new Shift(7, -3));
            assertTrue(moved.getClass()==s.getClass() && moved.rgb()==s.rgb() && moved.filled()==s.filled()
                    && moved.move(new Shift(-7, 3)).points().equals(s.points()),"primitive contract");
            tools.paint(s,trace);
        }
        assertTrue(tool.fillable() && triangle.fillable(),"polygon fill contract");
        i.all();
        assertTrue(controller.style(controller.selection(),null,false) && !d.get(0).filled()
                && !d.get(5).filled() && !d.get(1).filled(),"group fill off");
        assertTrue(controller.undo() && d.get(0).filled() && d.get(5).filled(),"group fill undo");
        assertTrue(controller.redo() && !d.get(0).filled() && !f.decode(f.encode(d)).get(5).filled(),"off after load");
        for (int n : List.of(4,5,17,101)) {
            i.choose(tool);
            for (int k=0;k<n;k++) click(i,new Pt(k,k*k));
            i.finish();
            assertTrue(d.get(d.size()-1).points().size()==n,"variable vertex count "+n);
        }
        assertThrows(IllegalArgumentException.class, () -> f.decode("5,5\npoly;0;0;1,1 2,2 3,3"));
        assertThrows(IllegalArgumentException.class, () -> f.decode("5,5\npoly;0;0;1,1 2,2 7,x"));
    }

    private static void click(Interaction i, Pt p) {
        i.press(p,false,STYLE);
        i.release(p);
    }
}
