package src.main.java.delivery;

public class WorkingHours {
    int open;
    int close;

    public WorkingHours(int open, int close) {
        if (open < 0 || open >= 1440) {
            throw new IllegalArgumentException("Некорректное время открытия: " + open + ". Должно быть от 0 до 1439.");
        }
        if (close < 0 || close >= 1440) {
            throw new IllegalArgumentException("Некорректное время закрытия: " + close + ". Должно быть от 0 до 1439.");
        }
        if (open == close) {
            throw new IllegalArgumentException("Время открытия не может быть равно времени закрытия: " + open + " == " + close + ".");
        }
        this.open = open;
        this.close = close;
    }
    public boolean isOpen(int minute) {
        if (open < close) {
            return minute >= open && minute < close;
        } else {
            return minute >= open || minute < close;
        }
    }
    public boolean isNight() {
        return (open > close);
    }
    public int minutesOpen() {
        if (open <= close) {
            return close - open;
        } else {
            return (1440 - open) + close;
        }
    }
    public int minutesUntilOpen(int minute) {
        if (isOpen(minute)) {
            return 0;
        }
        if (minute < open) {
            return open - minute;
        } else {
            return (1440 - minute) + open;
        }
    }

    @Override
    public String toString() {
        return "WorkingHours{" + "open=" + open + ", close=" + close + '}';
    }
}
