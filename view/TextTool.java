package view;

import java.util.Optional;
import java.util.function.Supplier;
import shapes.*;

public final class TextTool extends Tool<Text> {
    public record Caption(String value, int size, int width) {}
    private final Supplier<Optional<Caption>> prompt;

    public TextTool(Supplier<Optional<Caption>> prompt) {
        super("Текст",Text.class);
        this.prompt = prompt;
    }

    public Optional<Draft<Text>> begin(Pt start, Style style) {
        return prompt.get().map(c -> {
            Text text = new Text(start,start.plus(c.width(),-c.size()),style.rgb(),c.size(),c.value());
            return () -> Optional.of(text);
        });
    }

    public void paint(Text text, Ink ink) {
        ink.text(text.lowerLeft(), text.upperRight(), text.value(), text.size(), text.rgb());
    }
}
