package view;

import shapes.Shape;

/** A document view bound to a drawing backend for one render pass. */
public class Scene {
    protected final Ink ink;
    private final Tools tools;

    public Scene(Ink ink, Tools tools) {
        this.ink = ink;
        this.tools = tools;
    }

    public void render(Iterable<Shape> drawing) {
        int index = 0;
        for (Shape s : drawing) layer(index++,s);
    }

    protected void layer(int i, Shape s) { tools.paint(s,ink); }

    public static final class Editor extends Scene {
        private final Interaction session;

        public Editor(Ink ink, Tools tools, Interaction session) {
            super(ink,tools);
            this.session = session;
        }

        @Override public void render(Iterable<Shape> drawing) {
            super.render(drawing);
            session.preview(ink);
        }

        @Override protected void layer(int i, Shape original) {
            Shape visible = session.display(i,original);
            super.layer(i,visible);
            if (session.selected(i)) ink.mark(visible.points());
        }
    }
}
