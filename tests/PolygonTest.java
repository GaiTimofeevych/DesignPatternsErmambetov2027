package tests;

import java.io.ByteArrayInputStream;
import java.util.*;
import javax.imageio.ImageIO;
import gui.SwingInk;
import logic.*;
import shapes.*;
import view.*;
import static tests.AllTests.*;
import static tests.ViewTest.*;

final class PolygonTest {
    private static final Pt C = new Pt(70,6);
    private static final Pt MID = new Pt(30,16);

    static void run() throws Exception {
        ArrayList<Pt> vertices = new ArrayList<>(List.of(A,B,C));
        Polygon triangle = new Polygon(vertices,0,true);
        vertices.clear();
        check(triangle.points().size()==3 && triangle.includes(MID)
                && triangle.includes(C) && !triangle.includes(new Pt(65,45)), "polygon hit and copy");
        rejects(IllegalArgumentException.class, () -> new Polygon(List.of(A,B),0,false));
        rejects(IllegalArgumentException.class, () -> new Polygon(List.of(A,B,A,C),0,false));
        rejects(IllegalArgumentException.class, () -> new Polygon(List.of(A,C,new Pt(15,6)),0,true));
        Polygon bow = new Polygon(List.of(A,new Pt(70,70),new Pt(5,70),C),0,true);
        check(bow.includes(new Pt(38,15)) && !bow.includes(new Pt(9,37)), "even odd");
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
        check(trace.paths==1 && trace.ovals==2 && log.isEmpty(), "two vertices remain draft");
        i.cancel();
        i.finish();
        check(!controller.available(app.Controller.Action.UNDO),"cancel");
        click(i,A);
        click(i,B);
        click(i,C);
        i.choose(tools.forShape(LINE));
        i.finish();
        check(d.size()==0,"switch discards draft");
        i.choose(tool);
        click(i,A);
        click(i,A);
        click(i,B);
        click(i,C);
        i.hover(new Pt(90,90));
        i.finish();
        i.finish();
        check(d.size()==1 && d.get(0).points().equals(List.of(A,B,C))
                && log.size()==1 && log.get(0).changes().size()==1, "exactly one add");
        controller.undo();
        check(d.size()==0 && !controller.available(app.Controller.Action.UNDO),"undo polygon");
        controller.redo();
        var image = ImageIO.read(new ByteArrayInputStream(SwingInk.png(d,tools)));
        check(image.getRGB(30,16)==0xff0055cc && image.getRGB(65,45)==-1,"polygon raster");
        i.choose(null);
        i.press(MID,false,STYLE);
        i.release(MID.plus(3,7));
        check(i.selected(0) && d.get(0).first().equals(A.plus(3,7)), "select and move");
        controller.delete(controller.selection());
        check(d.size()==0, "delete polygon");
        controller.undo();
        controller.undo();
        check(d.get(0).points().equals(triangle.points()), "undo delete and move");
        controller.redo();
        controller.redo();
        check(d.size()==0 && log.size()==9, "redo and event count");
        i.choose(tool);
        click(i,new Pt(0,0));
        check(!controller.undo() && !controller.redo() && i.inGesture(),"history locked during build");
        i.press(new Pt(1,1),false,new Tool.Style(42,false));
        i.release(new Pt(1,1));
        for (int n=2; n<1000; n++) click(i,new Pt(n,n%2));
        i.finish();
        check(d.get(0).rgb()==0xff0055cc && d.get(0).filled(),"first style");
        check(d.size()==1 && d.get(0).points().size()==1000,"1000 vertices");
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT,triangle)) controller.add(s);
        DrawFormat f = format();
        String raw = f.encode(d);
        Drawing restored = f.decode(raw);
        check(raw.equals(f.encode(restored)) && restored.get(0).points().equals(d.get(0).points())
                && restored.get(5).filled(), "mixed round trip");
        for (Shape s : restored) {
            Shape moved = s.move(new Shift(7, -3));
            check(moved.getClass()==s.getClass() && moved.rgb()==s.rgb() && moved.filled()==s.filled()
                    && moved.move(new Shift(-7, 3)).points().equals(s.points()),"primitive contract");
            tools.paint(s,trace);
        }
        check(tool.fillable() && triangle.fillable(),"polygon fill contract");
        i.all();
        check(controller.style(controller.selection(),null,false) && !d.get(0).filled()
                && !d.get(5).filled() && !d.get(1).filled(),"group fill off");
        check(controller.undo() && d.get(0).filled() && d.get(5).filled(),"group fill undo");
        check(controller.redo() && !d.get(0).filled() && !f.decode(f.encode(d)).get(5).filled(),"off after load");
        for (int n : List.of(4,5,17,101)) {
            i.choose(tool);
            for (int k=0;k<n;k++) click(i,new Pt(k,k*k));
            i.finish();
            check(d.get(d.size()-1).points().size()==n,"variable vertex count "+n);
        }
        rejects(IllegalArgumentException.class, () -> f.decode("5,5\npoly;0;0;1,1 2,2 3,3"));
        rejects(IllegalArgumentException.class, () -> f.decode("5,5\npoly;0;0;1,1 2,2 7,x"));
    }

    private static void click(Interaction i, Pt p) {
        i.press(p,false,STYLE);
        i.release(p);
    }
}
