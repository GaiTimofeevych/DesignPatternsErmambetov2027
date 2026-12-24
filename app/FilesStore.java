package app;

import java.io.IOException;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public interface FilesStore {
    boolean exists(Path file) throws IOException;
    String read(Path file) throws IOException;
    void write(Path file, byte[] data) throws IOException;

    /** Fail before opening the file if the text cannot be encoded losslessly. */
    default void writeText(Path file, String text) throws IOException {
        var buffer = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(text));
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        write(file, bytes);
    }

    default boolean same(Path a, Path b) throws IOException {
        return a.toAbsolutePath().normalize().equals(b.toAbsolutePath().normalize());
    }

    FilesStore DISK = new FilesStore() {
        public boolean exists(Path file) throws IOException {
            try {
                Files.readAttributes(file,java.nio.file.attribute.BasicFileAttributes.class,LinkOption.NOFOLLOW_LINKS);
                return true;
            } catch (NoSuchFileException absent) { return false; }
        }
        public boolean same(Path a, Path b) throws IOException {
            return FilesStore.super.same(a,b) || (exists(a) && exists(b) && Files.isSameFile(a,b));
        }
        public String read(Path file) throws IOException { return Files.readString(file); }

        public void write(Path file, byte[] data) throws IOException {
            Path parent = file.toAbsolutePath().getParent();
            if (parent==null || Files.isDirectory(file)) throw new IOException("Ожидается имя файла");
            Path tmp = Files.createTempFile(parent, ".draw-", ".tmp");
            try {
                Files.write(tmp, data);
                try {
                    Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally { Files.deleteIfExists(tmp); }
        }
    };
}
