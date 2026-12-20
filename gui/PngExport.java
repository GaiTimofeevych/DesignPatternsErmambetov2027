package gui;

import app.Controller;
import java.awt.*;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;
import logic.Drawing;
import view.Tools;

/** Keep the controller synchronous while Swing processes repaint events during rasterization. */
final class PngExport implements Controller.Png {
    private final Tools tools;
    PngExport(Tools tools) { this.tools = tools; }

    public byte[] render(Drawing.Read document) throws IOException {
        if (!EventQueue.isDispatchThread()) throw new IllegalStateException("Export must start on EDT");
        var layers = document.snapshot();
        int width = document.width(), height = document.height();
        var loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        var worker = new SwingWorker<byte[],Void>() {
            protected byte[] doInBackground() throws IOException {
                return SwingInk.png(width,height,layers,tools);
            }
            protected void done() { loop.exit(); }
        };
        worker.execute();
        loop.enter();
        try { return worker.get(); }
        catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException("Экспорт прерван",interrupted);
        } catch (ExecutionException error) {
            throw new IOException("Ошибка PNG — " + error.getCause(),error.getCause());
        }
    }
}
