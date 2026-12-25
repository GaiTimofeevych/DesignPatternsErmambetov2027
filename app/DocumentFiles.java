package app;

import java.io.IOException;
import java.nio.file.Path;
import logic.DrawFormat;
import logic.Drawing;

/** Текущий рисунок и сохранённую версию меняет контроллер после успешной операции. */
final class DocumentFiles {
    record Opened(Drawing drawing, Path path) {}

    private final Dialogs dialogs;
    private final FilesStore store;
    private final DrawFormat format;
    private final PngRenderer png;

    DocumentFiles(Dialogs dialogs, FilesStore store, DrawFormat format, PngRenderer png) {
        this.dialogs = dialogs;
        this.store = store;
        this.format = format;
        this.png = png;
    }

    Opened open(Path source) {
        while (source != null) {
            try {
                String text = store.read(source);
                return new Opened(format.decode(text), source);
            } catch (IOException | IllegalArgumentException | SecurityException error) {
                switch (dialogs.recover(source, "Чтение — " + error.getMessage())) {
                    case CANCEL -> { return null; }
                    case OTHER -> source = dialogs.chooseOpen();
                    case RETRY -> { }
                }
            }
        }
        return null;
    }

    Path save(Drawing.Read document, Path currentPath) {
        return write(currentPath, "draw", null, target -> store.writeText(target, format.encode(document)));
    }

    boolean export(Drawing.Read document, Path source) {
        return write(null, "png", source, target -> store.write(target, png.render(document))) != null;
    }

    @FunctionalInterface
    private interface Write {
        void to(Path target) throws IOException;
    }

    private Path write(Path currentPath, String extension, Path protectedSource, Write operation) {
        Path target = currentPath;
        boolean confirmOverwrite = target == null;
        while (true) {
            if (target == null) target = dialogs.chooseSave(extension);
            if (target == null) return null;
            try {
                if (protectedSource != null && store.same(target, protectedSource))
                    throw new IllegalArgumentException("Выберите другое имя для PNG");
                if (confirmOverwrite && store.exists(target) && !dialogs.overwrite(target)) return null;
                operation.to(target);
                return target;
            } catch (IOException | IllegalArgumentException | SecurityException error) {
                switch (dialogs.recover(target, "Запись — " + error.getMessage())) {
                    case CANCEL -> { return null; }
                    case OTHER -> {
                        target = null;
                        confirmOverwrite = true;
                    }
                    case RETRY -> { }
                }
            }
        }
    }
}
