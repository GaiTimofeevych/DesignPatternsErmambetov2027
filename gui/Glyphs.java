package gui;

import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import shapes.Text;

/** Fit the actual outline, including descenders, into the document rectangle. */
final class Glyphs {
    static void draw(Graphics2D g, Text t) {
        var a = t.lowerLeft();
        var b = t.upperRight();
        var layout = new TextLayout(t.value(), new Font(Font.DIALOG, Font.PLAIN, t.size()), g.getFontRenderContext());
        Shape outline = layout.getOutline(null);
        var bounds = outline.getBounds2D();
        if (bounds.isEmpty()) return;
        var transform = AffineTransform.getTranslateInstance(a.x(), b.y());
        transform.scale((b.x()-a.x())/bounds.getWidth(), (a.y()-b.y())/bounds.getHeight());
        transform.translate(-bounds.getX(), -bounds.getY());
        g.fill(transform.createTransformedShape(outline));
    }
}
