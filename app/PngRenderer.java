package app;

import java.io.IOException;
import logic.Drawing;

@FunctionalInterface
public interface PngRenderer {
    byte[] render(Drawing.Read document) throws IOException;
}
