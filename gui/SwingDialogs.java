package gui;

import app.Dialogs;
import java.awt.*;
import java.nio.file.Path;
import java.util.Optional;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import view.TextTool.Caption;

final class SwingDialogs implements Dialogs {
    private final Component owner;
    private int fontSize = 12;
    SwingDialogs(Component owner) { this.owner = owner; }

    static Dimension dimensions(Component owner) {
        var w = new JSpinner(new SpinnerNumberModel(600,10,4096,1));
        var h = new JSpinner(new SpinnerNumberModel(450,10,4096,1));
        Object[] form = {"Ширина",w,"Высота",h};
        return JOptionPane.showConfirmDialog(owner,form,"Размер рисунка",JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION ? new Dimension((int)w.getValue(),(int)h.getValue()) : null;
    }

    Optional<Caption> caption() {
        var field = new JTextField(24);
        var size = new JSpinner(new SpinnerNumberModel(fontSize,1,512,1));
        Object[] form = {"Текст",field,"Кегль",size};
        if (JOptionPane.showConfirmDialog(owner,form,"Надпись",JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION || field.getText().isBlank()) return Optional.empty();
        fontSize = (int) size.getValue();
        var metrics = owner.getFontMetrics(new Font(Font.DIALOG,Font.PLAIN,fontSize));
        var layout = new java.awt.font.TextLayout(field.getText(),metrics.getFont(),metrics.getFontRenderContext());
        if (layout.getOutline(null).getBounds2D().isEmpty()) {
            JOptionPane.showMessageDialog(owner,"Введите хотя бы один видимый символ.");
            return Optional.empty();
        }
        return Optional.of(new Caption(field.getText(),fontSize,Math.max(1,metrics.stringWidth(field.getText()))));
    }

    private JFileChooser chooser(String ext) {
        JFileChooser dialog = new JFileChooser();
        dialog.setFileFilter(new FileNameExtensionFilter("*."+ext,ext));
        return dialog;
    }
    public Path chooseOpen() {
        JFileChooser dialog = chooser("draw");
        return dialog.showOpenDialog(owner)==JFileChooser.APPROVE_OPTION ? dialog.getSelectedFile().toPath() : null;
    }
    public Path chooseSave(String ext) {
        JFileChooser dialog = chooser(ext);
        dialog.setSelectedFile(new java.io.File("new."+ext));
        if (dialog.showSaveDialog(owner)!=JFileChooser.APPROVE_OPTION) return null;
        Path path = dialog.getSelectedFile().toPath();
        return path.toString().toLowerCase(java.util.Locale.ROOT).endsWith("."+ext) ? path : Path.of(path+"."+ext);
    }
    public boolean overwrite(Path path) {
        return JOptionPane.showConfirmDialog(owner,"Заменить " + path + "?",
                "Сохранение",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;
    }
    public Choice confirmChanges() {
        return switch (JOptionPane.showConfirmDialog(owner,"Сохранить изменения?",
                "Draw",JOptionPane.YES_NO_CANCEL_OPTION)) {
            case JOptionPane.YES_OPTION -> Choice.SAVE;
            case JOptionPane.NO_OPTION -> Choice.DISCARD;
            default -> Choice.CANCEL;
        };
    }
    public Recovery recover(Path path, String message) {
        Object[] options = {"Повторить","Другой файл","Отмена"};
        return switch (JOptionPane.showOptionDialog(owner,path+"\n"+message,"Ошибка",JOptionPane.DEFAULT_OPTION,
                JOptionPane.ERROR_MESSAGE,null,options,options[2])) {
            case 0 -> Recovery.RETRY;
            case 1 -> Recovery.OTHER;
            default -> Recovery.CANCEL;
        };
    }
}
