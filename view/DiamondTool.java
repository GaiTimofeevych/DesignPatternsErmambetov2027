package view;

import shapes.*;

public final class DiamondTool extends DragTool<Diamond> {
    public DiamondTool() { super("Ромб",Diamond.class); }
    public boolean fillable() { return true; }
    protected Diamond create(Pt a,Pt b,Style style) {
        return new Diamond(a,b,style.rgb(),style.fill());
    }
    public void paint(Diamond d,Ink ink) {
        ink.path(d.outline(),true,d.rgb(),d.filled());
    }
}
