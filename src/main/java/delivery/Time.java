package src.main.java.delivery;

/**
 * Модуль 5. ВРЕМЯ.
 * Время хранится в минутах от полуночи: 545 = 09:05.
 */
public class Time {

    /**
     * Минуты → "ЧЧ:ММ". Если минут больше суток, переходим на следующие сутки.
     */
    public static String formatTime(int minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("Минуты не могут быть отрицательными: " + minutes);
        }
        minutes = minutes % 1440;

        int hours = minutes / 60;
        int mins = minutes % 60;
        String hoursStr = (hours < 10) ? "0" + hours : "" + hours;
        String minsStr = (mins < 10) ? "0" + mins : "" + mins;
        return hoursStr + ":" + minsStr;
    }

    /**
     * Открыт ли ресторан в момент minute. Время открытия включительно, закрытия — нет.
     * Если open > close, ресторан работает через полночь (например, 10:00–02:00).
     */
    public static boolean isOpen(int restaurantId, int minute) {
        // Избавление от дублирования кода: используем общую логику из WorkingHours
        return new WorkingHours(DeliveryData.restaurantOpen[restaurantId], DeliveryData.restaurantClose[restaurantId]).isOpen(minute);
    }

    /**
     * Сколько минут готовится корзина.Кухня готовит все блюда одновременно,
     * поэтому время — это время самого долгого блюда.
     */
    public static int cookTime(int[] cart) {
        int max = 0;
        for (int dishId : cart) {
            int dishTime = DeliveryData.dishCookMinutes[dishId];
            if (dishTime > max) {
                max = dishTime;
            }
        }
        return max;
    }

    /** Сколько минут до открытия ресторана. Если он открыт — 0. */
    public static int minutesUntilOpen(int restaurantId, int minute) {
        // Избавление от дублирования кода: вызов через объект WorkingHours
        return new WorkingHours(DeliveryData.restaurantOpen[restaurantId], DeliveryData.restaurantClose[restaurantId]).minutesUntilOpen(minute);
    }

    /**
     * Интеграция с другим модулем (Delivery).
     * Во сколько привезут заказ: now + время готовки + 4 минуты на каждый км пути.
     * Расстояние от ресторана до (x, y) считай через Delivery.distance(...).
     * Ответ — строкой "ЧЧ:ММ".
     */
    public static String eta(int[] cart, int restaurantId, int x, int y, int now) {
        int cooking = cookTime(cart);
        int rx = DeliveryData.restaurantX[restaurantId];
        int ry = DeliveryData.restaurantY[restaurantId];
        int dist = Delivery.distance(rx, ry, x, y);
        int travelTime = dist * 4;
        return formatTime(now + cooking + travelTime);
    }
    public static WorkingHours[] loadHours() {
        int count = DeliveryData.restaurantOpen.length;
        WorkingHours[] hours = new WorkingHours[count];
        for (int i = 0; i < count; i++) {
            hours[i] = new WorkingHours(DeliveryData.restaurantOpen[i], DeliveryData.restaurantClose[i]);
        }
        return hours;
    }

    public static int countOpen(WorkingHours[] hours, int minute) {
        int count = 0;
        for (WorkingHours wh : hours) {
            if (wh.isOpen(minute)) {
                count++;
            }
        }
        return count;
    }

    public static int minutesUntilOpen(WorkingHours hours, int minute) {
        return hours.minutesUntilOpen(minute);
    }

    public static void shiftOpenEarlier(WorkingHours wh, int shiftMinutes) {
        wh.open = wh.open - shiftMinutes;
        if (wh.open < 0) {
            wh.open += 1440;
        }
    }

    public static int sameMinutePairs(int[] minutes) {
        int count = 0;
        for (int i = 0; i < minutes.length; i++) {
            for (int j = i + 1; j < minutes.length; j++) {
                if (minutes[i] == minutes[j]) {
                    count++;
                }
            }
        }
        return count;
    }

    public static int parseTime(String s){
        if (s == null) {
            throw new IllegalArgumentException("Строка не должна быть null");
        }
        String[] parts = s.split(":", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Ожидается формат ЧЧ:ММ");
        }
        int hours;
        int minutes;
        try {
            hours = Integer.parseInt(parts[0]);
            minutes = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Часы и минуты должны быть числами", e);
        }
        if (hours < 0 || hours > 23 || minutes < 0 || minutes > 59) {
            throw new IllegalArgumentException("Некорректный диапазон часов или минут");
        }
        return hours * 60 + minutes;
    }

    public static WorkingHours parseHours(String s) {
        if (s == null) {
            throw new IllegalArgumentException("Строка не должна быть null");
        }
        String[] parts = s.split("-", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Ожидается формат ЧЧ:ММ-ЧЧ:ММ: " + s);
        }
        int open = parseTime(parts[0].trim());
        int close = parseTime(parts[1].trim());
        return new WorkingHours(open, close);
    }

    public static int countOpenFromText(String[] lines, int minute) {
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            try {
                WorkingHours wh = parseHours(lines[i]);
                if (wh.isOpen(minute)) {
                    count++;
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Строка " + i + " пропущена: " + e.getMessage());
            }
        }
        return count;
    }

    public static int countNight(WorkingHours[] hours) {
        int count = 0;
        for (WorkingHours wh : hours) {
            if (wh != null && wh.isNight()) {
                count++;
            }
        }
        return count;
    }

    public static void main(String[] args) {
        Check.eq("formatTime(545)", formatTime(545), "09:05");
        Check.eq("formatTime(1500)", formatTime(1500), "01:00");
        Check.eq("formatTime(0)", formatTime(0), "00:00");
        Check.eq("isOpen(0, 720)", isOpen(0, 720), true);
        Check.eq("isOpen(0, 1320)", isOpen(0, 1320), false);
        Check.eq("isOpen(2, 1430)", isOpen(2, 1430), true);
        Check.eq("isOpen(2, 60)", isOpen(2, 60), true);
        Check.eq("isOpen(2, 300)", isOpen(2, 300), false);
        Check.eq("isOpen(3, 200)", isOpen(3, 200), true);
        Check.eq("cookTime({0, 2, 3})", cookTime(new int[]{0, 2, 3}), 15);
        Check.eq("cookTime({})", cookTime(new int[]{}), 0);

        Check.eq("minutesUntilOpen(0, 540)", minutesUntilOpen(0, 540), 60);
        Check.eq("minutesUntilOpen(0, 1380)", minutesUntilOpen(0, 1380), 660);
        Check.eq("minutesUntilOpen(3, 100)", minutesUntilOpen(3, 100), 0);

        System.out.println("--- Интеграция ---");
        Check.eq("eta({0, 2}, 0, 5, 7, 1200)", eta(new int[]{0, 2}, 0, 5, 7, 1200), "20:43");
        Check.eq("eta({8}, 2, 5, 6, 1430)", eta(new int[]{8}, 2, 5, 6, 1430), "00:07");

        System.out.println("--- Крайние случаи ---");
        Check.eq("formatTime(1440)", formatTime(1440), "00:00");
        Check.eq("formatTime(599)", formatTime(599), "09:59");
        Check.eq("isOpen(0,600)", isOpen(0,600), true);
        Check.eq("isOpen(2,120)", isOpen(2,120), false);
        Check.eq("isOpen(3,1439)", isOpen(3,1439), true);
        Check.eq("minutesUntilOpen(4,1200)", minutesUntilOpen(4,1200), 720);

        System.out.println("--- Классы и методы класса ---");
        WorkingHours day = new WorkingHours(600, 1320);
        WorkingHours night = new WorkingHours(600, 120);
        Check.eq("day.isOpen(720)", day.isOpen(720), true);
        Check.eq("day.isOpen(1320)", day.isOpen(1320), false);
        Check.eq("night.isOpen(1430)", night.isOpen(1430), true);
        Check.eq("night.isOpen(60)", night.isOpen(60), true);
        Check.eq("night.isOpen(300)", night.isOpen(300), false);
        Check.eq("day.isNight()", day.isNight(), false);
        Check.eq("night.isNight()", night.isNight(), true);
        Check.eq("day.minutesOpen()", day.minutesOpen(), 720);
        Check.eq("night.minutesOpen()", night.minutesOpen(), 960);

        System.out.println("--- Функции ---");
        WorkingHours[] hours = loadHours();
        Check.eq("hours.length", hours.length, 5);
        Check.eq("hours[2].isOpen(1430)", hours[2].isOpen(1430), true);
        Check.eq("countOpen(hours, 60)", countOpen(hours, 60), 2);
        Check.eq("countOpen(hours, 720)", countOpen(hours, 720), 5);
        Check.eq("minutesUntilOpen(hours[0], 540)", minutesUntilOpen(hours[0], 540), 60);
        Check.eq("minutesUntilOpen(hours[0], 1380)", minutesUntilOpen(hours[0], 1380), 660);
        Check.eq("minutesUntilOpen(hours[0], 720)", minutesUntilOpen(hours[0], 720), 0);

        System.out.println("--- Объекты и ссылки ---");
        WorkingHours refA = new WorkingHours(600, 1320);
        WorkingHours refB = refA;
        refB.close = 1200;
        System.out.println("Шаг 1: Поле close у refA = " + refA.close);

        WorkingHours refV = new WorkingHours(600, 1320);
        System.out.println("Шаг 2: refA == refV — " + (refA == refV));
        System.out.println("Шаг 2: refA == refB — " + (refA == refB));

        WorkingHours[] arrayM = new WorkingHours[3];
        arrayM[0] = refA;
        System.out.println("Шаг 3: Поле close первой ячейки = " + arrayM[0].close);
        System.out.println("Шаг 3: Вторая ячейка целиком = " + arrayM[1]);

        System.out.println("Шаг 4: Было open у refA = " + refA.open);
        shiftOpenEarlier(refA, 60);
        System.out.println("Шаг 4: Стало open у refA = " + refA.open);

        System.out.println("--- Замер ---");
        Check.eq("sameMinutePairs({600, 600, 601, 600})", sameMinutePairs(new int[]{600, 600, 601, 600}), 3);
        Check.eq("sameMinutePairs({5, 5})", sameMinutePairs(new int[]{5, 5}), 1);
        Check.eq("sameMinutePairs({0, 1439})", sameMinutePairs(new int[]{0, 1439}), 0);
        Check.eq("sameMinutePairs({})", sameMinutePairs(new int[]{}), 0);

        System.out.println("--- Проект: Restaurant ---");
        Restaurant[] rests = Restaurant.loadAll();
        Restaurant pizza = rests[2];
        Check.eq("pizza.isOpen(1290)", pizza.isOpen(1290), true);
        Check.eq("ещё раз isOpen(1290)", pizza.isOpen(1290), true);
        Check.eq("pizza.isOpen(60)", pizza.isOpen(60), true);
        Check.eq("pizza.isOpen(300)", pizza.isOpen(300), false);
        Check.eq("pizza.isOpen(600)", pizza.isOpen(600), true);
        Check.eq("pizza.isOpen(120)", pizza.isOpen(120), false);
        Check.eq("pizza.minutesUntilOpen(300)", pizza.minutesUntilOpen(300), 300);
        Check.eq("pizza.minutesUntilOpen(1290)", pizza.minutesUntilOpen(1290), 0);
        Check.eq("rests[0].minutesUntilOpen(1350)", rests[0].minutesUntilOpen(1350), 690);

        // --- Исключения ---
        System.out.println("--- Исключения ---");
        Check.fails("WorkingHours: открытие 1500", () -> new WorkingHours(1500, 600));
        Check.fails("WorkingHours: закрытие -1", () -> new WorkingHours(600, -1));
        Check.fails("WorkingHours: открытие = закрытие", () -> new WorkingHours(600, 600));
        Check.fails("formatTime(-30)", () -> formatTime(-30));

        try {
            new WorkingHours(600, 2000);
        } catch (IllegalArgumentException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }

        System.out.println("--- Строки ---");
        Check.eq("parseTime(\"21:30\")", parseTime("21:30"), 1290);
        Check.eq("parseTime(\"9:05\")", parseTime("9:05"), 545);
        Check.eq("parseTime(formatTime(1439))", parseTime(formatTime(1439)), 1439);
        Check.fails("parseTime(\"24:00\")", () -> parseTime("24:00"));
        Check.fails("parseTime(\"9-30\")", () -> parseTime("9-30"));
        Check.fails("parseTime(\"ab:cd\")", () -> parseTime("ab:cd"));
        Check.fails("parseTime(\"10:75\")", () -> parseTime("10:75"));
        Check.eq("parseHours(\"10:00-02:00\").open", parseHours("10:00-02:00").open, 600);
        String[] textHours = {"10:00-02:00", "09:00-21:00", "утро-вечер", "12:00-23:00"};
        Check.eq("countOpenFromText(textHours, 1290)", countOpenFromText(textHours, 1290), 2);
        Check.eq("countNight(loadHours())", countNight(loadHours()), 1);
    }
}
