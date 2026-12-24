package app;

import java.io.IOException;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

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
}
