package logic;

public interface Publisher {
    void subscribe(Subscriber listener);
    void unsubscribe(Subscriber listener);
}
