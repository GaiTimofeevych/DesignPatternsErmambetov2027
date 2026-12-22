package logic;

@FunctionalInterface
public interface Subscriber {
    void changed(Diff diff);
}
