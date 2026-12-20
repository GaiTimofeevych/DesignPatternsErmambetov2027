package app;

import java.nio.file.Path;

/** A null path means that the user closed the chooser. */
public interface Dialogs {
    enum Choice { SAVE, DISCARD, CANCEL }
    enum Recovery { RETRY, OTHER, CANCEL }
    Choice confirmChanges();
    Path chooseOpen();
    Path chooseSave(String extension);
    boolean overwrite(Path target);
    Recovery recover(Path target, String message);
}
