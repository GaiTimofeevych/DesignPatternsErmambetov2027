package actions;

/** Основа — задания 2.2 и 2.3 курса T-106.1240.
 * @see <a href="http://www.cs.hut.fi/Opinnot/T-106.1240/2010_external/tehtavat_2010.shtml">Условия заданий</a>
 */
public interface DrawAction {

	public void execute();

	public String getDescription();

	public void redo();

	public void undo();

}
