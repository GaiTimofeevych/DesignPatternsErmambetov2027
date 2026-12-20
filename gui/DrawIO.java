package gui;

import logic.*;
import java.io.*;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import javax.swing.JOptionPane;

class DrawIO {
    private final DrawFormat format = DrawFormat.standard();
    void open(File file, DrawingController c) {
        try { c.install(format.decode(Files.readString(file.toPath()))); }
        catch (IOException | IllegalArgumentException e) { JOptionPane.showMessageDialog(null,e.getMessage()); }
    }
    void save(File file, DrawingController c) {
        try { Files.writeString(file.toPath(),format.encode(c.model())); }
        catch (IOException e) { JOptionPane.showMessageDialog(null,e.getMessage()); }
    }
    void export(File file, DrawingController c) {
        try { ImageIO.write(c.getDrawing().image(),"png",file); }
        catch (IOException e) { JOptionPane.showMessageDialog(null,e.getMessage()); }
    }
}
