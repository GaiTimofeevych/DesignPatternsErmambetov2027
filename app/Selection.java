package app;

import java.util.Set;
import java.util.TreeSet;
import logic.Drawing;
import logic.Diff;

/** Индексы выделенных слоёв относятся к конкретной версии рисунка. */
public record Selection(Drawing.Read document, long version, Set<Integer> indices) {
    public Selection { indices = Set.copyOf(indices); }

    static Selection empty(Drawing.Read document) {
        return new Selection(document, document.version(), Set.of());
    }

    Selection all() {
        var layers = new TreeSet<Integer>();
        for (int i = 0; i < document.size(); i++) layers.add(i);
        return new Selection(document, document.version(), layers);
    }

    Selection pick(int hit, boolean extend) {
        var layers = new TreeSet<>(indices);
        if (!extend && !layers.contains(hit)) layers.clear();
        if (hit >= 0) layers.add(hit);
        return new Selection(document, document.version(), layers);
    }

    Selection after(Diff change) {
        return change.structural() ? empty(document) : new Selection(document, change.to(), indices);
    }

    boolean canFill() {
        return indices.stream().anyMatch(i -> document.get(i).fillable());
    }
}
