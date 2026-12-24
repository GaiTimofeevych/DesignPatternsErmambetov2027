package tests;

import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import gui.SwingInk;
import shapes.*;
import logic.*;
import view.*;
import static tests.AllTests.*;

final class ViewTest {
    static final Tool.Style STYLE = new Tool.Style(0x0055cc,true);
    static setup.Catalog catalog() {
        return new setup.Catalog(() -> Optional.of(new TextTool.Caption("Тест",14,35)));
    }
    static final class Trace implements Ink {
        int paths, ovals, texts, marks;
        public void mark(List<Pt> points) { marks++; }
        public void path(List<Pt> points, boolean closed, int rgb, boolean fill) { paths++; }
        public void oval(Pt a, Pt b, int rgb, boolean fill) { ovals++; }
        public void text(Pt a, Pt b, String value, int size, int rgb) { texts++; }
    }

    static void run() throws Exception {
        Tools tools = catalog().tools();
        rejects(IllegalStateException.class, () -> tools.register(tools.forShape(LINE)));
        for (Shape s : List.of(LINE,BOX,OVAL,TEXT))
            check(tools.forShape(s).fillable()==s.fillable(),"tool/model fill agreement");
        var open = new Tools();
        open.register(tools.forShape(LINE));
        rejects(IllegalArgumentException.class, () -> open.register(tools.forShape(LINE)));
        rejects(UnsupportedOperationException.class, () -> tools.all().clear());
        var controller = new AppTest().c;
        controller.create(120,100);
        var d = controller.document();
        Interaction session = new Interaction(controller);
        Trace trace = new Trace();
        session.choose(tools.forShape(BOX));
        session.press(A,false,STYLE);
        session.hover(B);
        session.preview(trace);
        check(d.size()==0 && trace.paths==1 && !controller.available(app.Controller.Action.UNDO),"preview only");
        session.cancel();
        session.release(B);
        check(d.size()==0,"cancel drag");
        session.press(A,false,STYLE);
        session.release(B);
        session.choose(tools.forShape(OVAL));
        Pt right = new Pt(60,6);
        session.press(right,false,STYLE);
        session.release(new Pt(90,48));
        check(d.get(0).filled() && d.get(1).filled(),"two tools");
        session.choose(null);
        session.press(new Pt(10,10),false,STYLE);
        session.release(new Pt(10,10));
        session.press(new Pt(75,20),true,STYLE);
        session.hover(new Pt(80,23));
        check(session.selected().size()==2 && session.display(0,d.get(0)).first().equals(A.plus(5,3))
                && d.get(0).first().equals(A),"shift group preview");
        session.release(new Pt(85,24));
        check(d.version()==3 && d.get(0).first().equals(A.plus(10,4))
                && d.get(1).first().equals(right.plus(10,4)),"release position wins");
        controller.undo();
        check(d.get(0).first().equals(A) && d.get(1).first().equals(right),"one undo");
        session.choose(tools.forShape(TEXT));
        session.press(new Pt(5,80),false,STYLE);
        session.release(A);
        check(d.size()==3 && d.get(2) instanceof Text,"immediate text");
        controller.add(LINE);
        new Scene(trace,tools).render(d);
        check(trace.paths==3 && trace.ovals==1 && trace.texts==1,"second ink implementation");
        var image = ImageIO.read(new ByteArrayInputStream(SwingInk.png(d,tools)));
        check(image.getWidth()==120 && image.getHeight()==100 && image.getRGB(22,16)==0xff0055cc
                && image.getRGB(75,24)==0xff0055cc && image.getRGB(118,98)==-1,"PNG pixels");
        session.all();
        new Scene.Editor(trace,tools,session).render(d);
        check(trace.marks==4,"editor draws markers");
        new Scene(trace,tools).render(d);
        check(trace.marks==4,"export ignores markers");
        controller.delete(controller.selection());
        check(d.size()==0 && session.selected().isEmpty(),"drop stale indices");
    }
}
