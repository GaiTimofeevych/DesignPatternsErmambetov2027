package tests;

import app.Controller;
import java.util.ArrayList;
import java.util.List;
import logic.Diff;
import setup.Catalog;
import shapes.Pt;
import view.*;
import static tests.AllTests.check;

/** Exercise the actual registry through the same protocol as the editor. */
final class ToolContractTest {
    static void run() {
        Catalog catalog = ViewTest.catalog();
        Tools tools = catalog.tools();
        for (Tool<?> tool : tools.all()) {
            Controller controller = new AppTest(null, catalog.format()).c;
            Interaction input = new Interaction(controller);
            var events = new ArrayList<Diff>();
            controller.document().subscribe(events::add);
            input.choose(tool);
            create(input);
            var doc = controller.document();
            String name = tool.name();
            check(!input.inGesture() && doc.size()==1 && events.size()==1, name + " / one edit");
            var product = doc.get(0);
            check(product.getClass()==tool.type() && tools.forShape(product)==tool,
                    name + " / dispatch by model type");

            String saved = catalog.format().encode(doc);
            var restored = catalog.format().decode(saved);
            var value = restored.get(0);
            check(restored.size()==1 && !restored.canUndo() && value.getClass()==tool.type()
                    && value.points().equals(product.points()) && value.rgb()==product.rgb()
                    && value.filled()==product.filled() && saved.equals(catalog.format().encode(restored)),
                    name + " / saved values and fresh history");

            var trace = new ViewTest.Trace();
            new Scene(trace,tools).render(restored);
            check(trace.paths+trace.ovals+trace.texts>0 && trace.marks==0, name + " / clean render");
            check(controller.undo() && doc.size()==0 && controller.redo() && doc.get(0)==product
                    && events.size()==3, name + " / undo and redo");
        }
        System.out.println("Tool contracts PASS: " + tools.all().size() + " registered tools");
    }

    private static void create(Interaction input) {
        var style = new Tool.Style(0x3569AB,true);
        var anchor = new Pt(120,90);
        input.press(anchor,false,style);
        // Some drafts finish on press, some on release, others collect more points.
        if (!input.inGesture()) return;
        var opposite = new Pt(30,40);
        input.hover(opposite);
        input.release(opposite);
        for (Pt p : List.of(opposite,new Pt(60,125))) {
            if (!input.inGesture()) return;
            input.press(p,false,style);
            input.release(p);
        }
        if (input.inGesture()) input.finish();
    }
}
