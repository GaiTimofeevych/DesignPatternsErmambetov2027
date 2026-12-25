package app;

import java.nio.file.Path;

/** При отмене выбора файла методы chooseOpen и chooseSave возвращают null. */
public interface Dialogs {
    enum Choice { SAVE, DISCARD, CANCEL }
    enum Recovery { RETRY, OTHER, CANCEL }
    Choice confirmChanges();
    Path chooseOpen();
    Path chooseSave(String extension);
    boolean overwrite(Path target);
    Recovery recover(Path target, String message);
}
