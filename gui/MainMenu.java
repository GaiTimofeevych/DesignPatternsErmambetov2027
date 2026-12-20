package gui;

import app.Controller;
import app.Controller.Action;
import java.util.EnumMap;
import static app.Controller.Action.*;
import javax.swing.*;

final class MainMenu extends JMenuBar {
    private final EnumMap<Action,JMenuItem> items = new EnumMap<>(Action.class);
    private final DrawGUI window;

    MainMenu(DrawGUI window) {
        this.window = window;
        JMenu file = add(new JMenu("Файл"));
        item(file,NEW,"Создать","ctrl N");
        item(file,OPEN,"Открыть…","ctrl O");
        item(file,SAVE,"Сохранить","ctrl S");
        item(file,SAVE_AS,"Сохранить как…","ctrl shift S");
        item(file,EXPORT,"Экспорт PNG…","ctrl E");
        item(file,QUIT,"Выход","ctrl Q");
        JMenu edit = add(new JMenu("Правка"));
        item(edit,UNDO,"Отменить","ctrl Z");
        item(edit,REDO,"Повторить","ctrl Y");
        JMenu selection = add(new JMenu("Выделение"));
        item(selection,ALL,"Выделить всё","ctrl A");
        item(selection,CLEAR,"Снять выделение","ctrl C");
        item(selection,DELETE,"Удалить","DELETE");
        add(new JMenu("Справка")).add("О программе").addActionListener(e ->
                javax.swing.JOptionPane.showMessageDialog(window,"Draw · Векторный редактор"));
    }

    private void item(JMenu menu, Action action, String label, String key) {
        JMenuItem item = menu.add(label);
        item.setAccelerator(KeyStroke.getKeyStroke(key));
        item.addActionListener(e -> window.perform(action));
        items.put(action,item);
    }

    void sync(Controller controller) {
        items.forEach((action,item) -> item.setEnabled(controller.available(action)));
    }
}
