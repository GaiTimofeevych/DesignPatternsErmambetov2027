package view;

import java.util.*;
import shapes.*;

public final class Tools {
    private final Map<Class<?>, Tool<?>> tools = new LinkedHashMap<>();

    private boolean sealed;
    public void seal(Set<Class<?>> types) {
        if (tools.isEmpty() || !types.equals(tools.keySet()))
            throw new IllegalArgumentException("Состав инструментов и формата различается");
        sealed = true;
    }

    public void register(Tool<?> tool) {
        if (sealed) throw new IllegalStateException("Палитра уже собрана");
        if (tools.putIfAbsent(tool.type(), tool)!=null)
            throw new IllegalArgumentException("Повторная регистрация " + tool.name());
    }

    public List<Tool<?>> all() { return List.copyOf(tools.values()); }

    public Tool<?> forShape(Shape s) {
        Tool<?> tool = tools.get(s.getClass());
        if (tool==null) throw new IllegalArgumentException("Нет инструмента " + s.getClass());
        return tool;
    }

    public void paint(Shape s, Ink ink) { forShape(s).render(s,ink); }

}
