package actions;

import java.util.Stack;

/** Основа — задания 2.2 и 2.3 курса T-106.1240.
 * @see <a href="http://www.cs.hut.fi/Opinnot/T-106.1240/2010_external/tehtavat_2010.shtml">Условия заданий</a>
 */
public class UndoManager {

	private Stack<DrawAction> undoStack;
	private Stack<DrawAction> redoStack;

	public UndoManager() {
		this.undoStack = new Stack<DrawAction>();
		this.redoStack = new Stack<DrawAction>();
	}

	public void addAction(DrawAction action) {
		this.redoStack.clear();
		this.undoStack.push(action);
	}

	public boolean canRedo() {
		return !this.redoStack.isEmpty();
	}

	public boolean canUndo() {
		return !this.undoStack.isEmpty();
	}

	public void redo() {
		DrawAction action = this.redoStack.pop();
		action.redo();
		this.undoStack.push(action);
	}

	public void undo() {
		DrawAction action = this.undoStack.pop();
		action.undo();
		this.redoStack.push(action);
	}

}
