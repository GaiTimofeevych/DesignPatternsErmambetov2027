package actions;

import logic.*;

/** При отмене и повторе пропускаем собственные события, чтобы не записать их в историю ещё раз. */
public final class LegacyHistory implements Subscriber {
    private final Drawing drawing;
    private final UndoManager history = new UndoManager();
    private boolean replay;

    public LegacyHistory(Drawing drawing) {
        this.drawing = drawing;
        drawing.subscribe(this);
    }

    @Override public void changed(Diff diff) {
        if (!replay) history.addAction(new DrawAction() {
            public void execute() { drawing.replay(diff, false); }
            public void undo() { drawing.replay(diff, true); }
            public void redo() { execute(); }
            public String getDescription() { return "Edit"; }
        });
    }

    public void undo() {
        replay = true;
        try { if (history.canUndo()) history.undo(); } finally { replay=false; }
    }

    public void redo() {
        replay = true;
        try { if (history.canRedo()) history.redo(); } finally { replay=false; }
    }
}
