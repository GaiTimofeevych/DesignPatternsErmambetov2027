package gui;

import java.awt.*;
import java.awt.geom.*;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.List;
import javax.imageio.ImageIO;
import logic.Drawing;
import shapes.Pt;
import view.*;

public final class SwingInk implements Ink {
    private final Graphics2D g;

    public SwingInk(Graphics2D g) {
        this.g = g;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
    }

    private void paint(Shape shape, int rgb, boolean fill) {
        g.setColor(new Color(rgb));
        g.setStroke(new BasicStroke(2));
        if (fill) g.fill(shape);
        else g.draw(shape);
    }

    public void path(List<Pt> points, boolean closed, int rgb, boolean fill) {
        if (points.isEmpty()) return;
        Path2D path = new Path2D.Double(Path2D.WIND_EVEN_ODD);
        path.moveTo(points.get(0).x(),points.get(0).y());
        for (int i=1; i<points.size(); i++) path.lineTo(points.get(i).x(),points.get(i).y());
        if (closed) path.closePath();
        paint(path,rgb,fill);
    }

    public void oval(Pt a, Pt b, int rgb, boolean fill) {
        paint(new Ellipse2D.Double(Math.min(a.x(),b.x()), Math.min(a.y(),b.y()),
                Math.abs(a.x()-b.x()), Math.abs(a.y()-b.y())),rgb,fill);
    }

    /** Fit the actual glyph outline into the saved rectangle. */
    public void text(Pt a, Pt b, String value, int size, int rgb) {
        g.setColor(new Color(rgb));
        var layout = new TextLayout(value, new Font(Font.DIALOG, Font.PLAIN, size), g.getFontRenderContext());
        Shape outline = layout.getOutline(null);
        var bounds = outline.getBounds2D();
        if (bounds.isEmpty()) return;
        var transform = AffineTransform.getTranslateInstance(a.x(), b.y());
        transform.scale((b.x()-a.x())/bounds.getWidth(), (a.y()-b.y())/bounds.getHeight());
        transform.translate(-bounds.getX(), -bounds.getY());
        g.fill(transform.createTransformedShape(outline));
    }

    public void mark(List<Pt> points) {
        Rectangle bounds = new Rectangle(points.get(0).x(),points.get(0).y(),0,0);
        for (Pt p : points) bounds.add(p.x(),p.y());
        bounds.grow(4,4);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(0x9238bd));
        g.draw(bounds);
    }

    public static byte[] png(Drawing.Read drawing, Tools tools) throws IOException {
        return png(drawing.width(),drawing.height(),drawing.snapshot(),tools);
    }

    static byte[] png(int width, int height, List<shapes.Shape> layers, Tools tools) throws IOException {
        BufferedImage image = new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0,0,image.getWidth(),image.getHeight());
            Ink ink = new SwingInk(g);
            new Scene(ink,tools).render(layers);
        } finally { g.dispose(); }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(image,"png",out)) throw new IOException("Нет кодека PNG");
        return out.toByteArray();
    }
}
