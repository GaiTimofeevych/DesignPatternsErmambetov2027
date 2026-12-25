package gui;

import javax.swing.JPanel;
import java.awt.*;
import java.awt.image.BufferedImage;

import shapes.Shape;
import shapes.*;

public class CanvasPanel extends JPanel implements logic.Subscriber {
    private final java.util.List<Shape> layers = new java.util.ArrayList<>();

    @Override public void changed(logic.Diff diff) {
        diff.applyTo(layers);
        repaint();
    }

    private final DrawingController c;
    Shape draft;
    Shift shift = Shift.NONE;
    public CanvasPanel(DrawingController c) {
        this.c=c;
        c.model().forEach(layers::add);
        setPreferredSize(new Dimension(c.model().width(),c.model().height()));
        setBackground(Color.WHITE);
    }
    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        paintShapes((Graphics2D)g, true);
    }
    BufferedImage image() {
        BufferedImage b=new BufferedImage(c.model().width(),c.model().height(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=b.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0,0,b.getWidth(),b.getHeight());
        paintShapes(g,false);
        g.dispose();
        return b;
    }
    private void paintShapes(Graphics2D g, boolean live) {
        int i=0;
        for (Shape s:layers) {
            boolean selected=live && c.getSelection().contains(i++);
            Shape visible = s;
            if (selected) {
                try { visible = s.move(shift); }
                catch (IllegalArgumentException ex) { /* При недопустимом сдвиге показываем фигуру на прежнем месте. */ }
            }
            paintOne(g,visible,selected);
        }
        if(live && draft!=null) paintOne(g,draft,false);
    }
    private void paintOne(Graphics2D g, Shape s, boolean selected) {
        Bounds box = s.bounds();
        int x = box.topLeft().x(), y = box.topLeft().y();
        int w = box.width(), h = box.height();
        g.setColor(new Color(s.rgb()));
        g.setStroke(new BasicStroke(2));
        if(s instanceof Line line)
            g.drawLine(line.origin().x(),line.origin().y(),line.destination().x(),line.destination().y());
        if(s instanceof shapes.Rectangle) {
            if(s.filled()) g.fillRect(x,y,w,h); else g.drawRect(x,y,w,h);
        }
        if(s instanceof Circle) {
            if(s.filled()) g.fillOval(x,y,w,h); else g.drawOval(x,y,w,h);
        }
        if(s instanceof Text t) {
            Glyphs.draw(g,t);
        }
        if(selected) {
            g.setColor(Color.MAGENTA);
            g.drawRect(x-4,y-4,w+8,h+8);
        }
    }
}
