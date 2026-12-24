package gui;

import java.awt.Font;
import java.awt.event.*;
import javax.swing.JOptionPane;
import logic.*;
import shapes.*;

public class MouseListener extends MouseAdapter {
    private final DrawingController c;
    private final ToolBox tools;
    private Pt start;
    public MouseListener(DrawingController c, ToolBox tools) { this.c=c; this.tools=tools; }
    @Override public void mousePressed(MouseEvent e) {
        if (e.getComponent()!=c.getDrawing()) return;
        start=new Pt(e.getX(),e.getY());
        if (c.getTool()==Tool.SELECT) {
            int i=c.model().hit(start);
            var group=c.getSelection();
            if (!e.isShiftDown() && !group.contains(i)) group.clear();
            if (i>=0) {
                Shape s=c.model().get(i);
                tools.setColor(new java.awt.Color(s.rgb()));
                if (s instanceof Text t) tools.setFontSize(Math.max(6,Math.min(96,t.size())));
                group.add(i);
            }
            tools.syncFill();
            c.getDrawing().repaint();
        } else if(c.getTool()==Tool.TEXT) {
            String text=JOptionPane.showInputDialog("Text");
            int size=tools.getFontSize();
            if(text!=null && !text.isBlank()) {
                int w=e.getComponent().getFontMetrics(new Font(null,0,size)).stringWidth(text);
                try { c.model().add(new Text(start,start.plus(Math.max(1,w),-size),tools.getColor().getRGB(),size,text)); }
                catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(c.getDrawing(),ex.getMessage()); }
            }
            start=null;
        }
    }
    @Override public void mouseDragged(MouseEvent e) {
        if(start==null || e.getComponent()!=c.getDrawing()) return;
        Pt end=new Pt(e.getX(),e.getY());
        if(end.equals(start) && c.getTool()!=Tool.SELECT) end=start.plus(25,25);
        var panel=c.getDrawing();
        int rgb=tools.getColor().getRGB();
        panel.draft=null;
        if ((c.getTool()==Tool.CIRCLE || c.getTool()==Tool.RECTANGLE)
                && (start.x()==end.x() || start.y()==end.y())) {
            panel.repaint();
            return;
        }
        switch(c.getTool()) {
            case SELECT -> { panel.dx=end.x()-start.x(); panel.dy=end.y()-start.y(); }
            case RECTANGLE -> panel.draft=new Rectangle(start,end,rgb,tools.getFill());
            case CIRCLE -> panel.draft=new Circle(start,end,rgb,tools.getFill());
            case LINE -> panel.draft=new Line(start,end,rgb);
            default -> { }
        }
        panel.repaint();
    }
    @Override public void mouseReleased(MouseEvent e) {
        if(start==null || e.getComponent()!=c.getDrawing()) return;
        mouseDragged(e);
        var panel=c.getDrawing();
        if(panel.draft!=null) c.model().add(panel.draft);
        else if (c.getTool()==Tool.SELECT) {
            try { c.model().move(c.getSelection(),panel.dx,panel.dy); }
            catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(panel,ex.getMessage()); }
        }
        panel.dx=panel.dy=0;
        panel.draft=null;
        start=null;
        panel.repaint();
    }
}
