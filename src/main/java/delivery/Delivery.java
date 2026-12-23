package src.main.java.delivery;

/**
 * Модуль 4. СТОИМОСТЬ ДОСТАВКИ.
 * Город — сетка клеток, расстояние считаем «по кварталам» (манхэттенское):
 * |x1 - x2| + |y1 - y2|. Одна клетка = 1 км.
 */
public class Delivery {
    static int cost(Point from, Point to, int minute, int total) {
        if (from == null || to == null) {
            return -1;
        }
        
        if (from.distanceTo(to) > 10) {
            return -1;
        }
        if (total >= 150000) {
            return 0;
        }
        return nightPrice(deliveryCost(from.distanceTo(to)), minute);
    }
    /** Манхэттенское расстояние между точками. */
    public static int distance(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    /**
     * Стоимость доставки в копейках по расстоянию:
     * до 3 км включительно — 9900; дальше +2000 за каждый км сверх трёх;
     * больше 10 км — не доставляем, вернуть -1.
     */
    public static int deliveryCost(int distance) {
        if (distance < 0){
            throw new IllegalArgumentException("Дистанция не может быть меньше нуля");
        }
        if (distance <= 3){
            return 9900;
        }
        else if (distance <= 10){
            return 9900 + ((distance - 3) * 2000);
        }
        else {
            return -1;
        }
    }

    /**
     * Ночная надбавка: с 23:00 до 06:00 (minute >= 1380 или minute < 360) цена растёт на 30%.
     */
    public static int nightPrice(int cost, int minute) {
        if (minute < 0){
            throw new IllegalArgumentException("Время не может быть отрицательным");
        }
        if (cost == -1){
            return -1;
        }
        if (minute > 1440){
            minute = minute % 1440;
        }
        if (minute >= 1380 || minute < 360) {
            return (int) Math.round((double) cost * 1.3);
        }
        return cost;
    }

    /** Лежит ли точка внутри карты города: 0..10 по обеим координатам. */
    public static boolean isInCity(int x, int y) {
        if (x >= 0 && y >= 0 && x <= 10 && y <= 10) {
            return true;
        }
        return false;
    }
    /**
     * Интеграция с другим модулем (Cart).
     * Полная стоимость доставки корзины из ресторана restaurantId в точку (x, y) в момент minute.
     * Если сумма корзины (Cart.cartTotal) от 1500 ₽ (150000 коп.) — доставка бесплатная (0).
     * Иначе: расстояние от ресторана → deliveryCost → nightPrice.
     */
    public static int deliveryCostForCart(int[] cart, int restaurantId, int x, int y, int minute) {
        if (Cart.cartTotal(cart) >= 150000){
            return 0;
        }

        int rx = DeliveryData.restaurantX[restaurantId];
        int ry = DeliveryData.restaurantY[restaurantId];

        int dist = distance(rx, ry, x, y);

        int cost = deliveryCost(dist);
        if (cost == -1){
            return -1;
        }
        return nightPrice(cost, minute);
    }

    public static int maxDistance(int[] xs, int[] ys){
        int maxXY = 0;
        for (int i = 0; i < xs.length; i++) {
            for (int j = i + 1; j < xs.length; j++){
                int dist = distance(xs[i], ys[i], xs[j], ys[j]);
                if (dist > maxXY) {
                    maxXY = dist;
                }
            }
        }
        return maxXY;
    }

    public static int maxDistanceFast(int[]xs, int[]ys){
        if (xs.length == 0){
            return 0;
        }

        int maxPlus = xs[0] + ys[0];
        int minPlus = xs[0] + ys[0];

        int maxMinus = xs[0] - ys[0];
        int minMinus = xs[0] - ys[0];

        for (int i = 0; i < xs.length; i++){
            int plus = xs[i] + ys[i];
            int minus = xs[i] - ys[i];

            if (plus > maxPlus){
                maxPlus = plus;
            }

            if (plus < minPlus){
                minPlus = plus;
            }

            if (minus < minMinus){
                minMinus = minus;
            }

            if (minus > maxMinus) {
                maxMinus = minus;
            }
        }
        int diffPlus = maxPlus - minPlus;
        int diffMinus = maxMinus - minMinus;

        if (diffPlus > diffMinus){
            return diffPlus;
        }
        return diffMinus;
    }

    public static Point[] loadRestaurants(){
        Point[] points = new Point[DeliveryData.restaurantX.length];
        for (int i = 0; i < DeliveryData.restaurantX.length; i++){
            int x = DeliveryData.restaurantX[i];
            int y = DeliveryData.restaurantY[i];
            points[i] = new Point(x, y);
        }
        return points;
    }

    public static int deliveryCost(Point from, Point to){
        return deliveryCost(from.distanceTo(to));
    }

    public static int nearestRestaurant(Point[] restaurants, Point p){
        int minDist = Integer.MAX_VALUE;
        if (restaurants.length == 0){
            return -1;
        }
        int index = 0;
        for (int i = 0; i < restaurants.length; i++){
            int dist = restaurants[i].distanceTo(p);
            if (dist < minDist){
                minDist = dist;
                index = i;
            }
        }
        return index;
    }

    public static void shiftRight(Point p){
        p.x = p.x + 1;
    }

    public static Point parsePoint(String s) {
        if (s == null) {
            throw new IllegalArgumentException("Строка адреса не может быть null");
        }
        String[] parts = s.split(",");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Ожидаются два числа через запятую: " + s);
        }
        try {
            int x = Integer.parseInt(parts[0].trim());
            int y = Integer.parseInt(parts[1].trim());
            return new Point(x, y);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Некорректные числа в строке: " + s, e);
        }
    }

    public static int countDeliverable(String[] addresses, Point restaurant) {
        int deliverableCount = 0;
        for (int i = 0; i < addresses.length; i++) {
            Point p;
            try {
                p = parsePoint(addresses[i]);
            } catch (IllegalArgumentException e) {
                System.out.println("Строка " + i + " пропущена: " + e.getMessage());
                continue;
            }
            if (deliveryCost(restaurant, p) != -1) {
                deliverableCount++;
            }
        }
        return deliverableCount;
    }


    public static void main(String[] args){
        Check.eq("distance(2, 3, 5, 7)", distance(2, 3, 5, 7), 7);
        Check.eq("distance(5, 7, 2, 3)", distance(5, 7, 2, 3), 7);
        Check.eq("distance(4, 4, 4, 4)", distance(4, 4, 4, 4), 0);
        Check.eq("deliveryCost(2)", deliveryCost(2), 9900);
        Check.eq("deliveryCost(3)", deliveryCost(3), 9900);
        Check.eq("deliveryCost(7)", deliveryCost(7), 17900);
        Check.eq("deliveryCost(11)", deliveryCost(11), -1);
        Check.eq("nightPrice(17900, 1400)", nightPrice(17900, 1400), 23270);
        Check.eq("nightPrice(9900, 720)", nightPrice(9900, 720), 9900);
        Check.eq("nightPrice(9900, 360)", nightPrice(9900, 360), 9900);
        Check.eq("nightPrice(-1, 1400)", nightPrice(-1, 1400), -1);
        Check.eq("nightPrice(1000, 1740)", nightPrice(1000, 1740), 1300);

        Check.eq("isInCity(10, 0)", isInCity(10, 0), true);
        Check.eq("isInCity(11, 5)", isInCity(11, 5), false);
        Check.eq("isInCity(-1, 3)", isInCity(-1, 3), false);

        System.out.println("--- Интеграция ---");
        Check.eq("deliveryCostForCart({8}, 2, 1, 1, 1410)", deliveryCostForCart(new int[]{8}, 2, 1, 1, 1410), 28470);
        Check.eq("deliveryCostForCart({9, 9, 8}, 2, 1, 1, 1410)", deliveryCostForCart(new int[]{9, 9, 8}, 2, 1, 1, 1410), 0);

        System.out.println("--- Крайние случаи ---");
        Check.eq("nightPrice(9900, 2000)", nightPrice(9900, 2000), 9900);
        Check.eq("nightPrice(10000, 1800)", nightPrice(10000, 1800), 10000);
        Check.eq("deliveryCostForCart({0},0,2,3,2000)", deliveryCostForCart(new int[]{0},0,2,3,2000),9900);
        Check.eq("nightPrice(10000, 1380)", nightPrice(10000, 1380), 13000);
        Check.eq("nightPrice(10000, 360)", nightPrice(10000, 360), 10000);
        Check.eq("deliveryCost(10)", deliveryCost(10), 23900);

        System.out.println("--- Замер ---");
        Check.eq("maxDistance(рестораны)", maxDistance(DeliveryData.restaurantX, DeliveryData.restaurantY), 14);
        Check.eq("maxDistance({0,3}, {0,4})", maxDistance(new int[]{0,3}, new int[]{0,4}), 7);
        Check.eq("maxDistance({}, {})", maxDistance(new int[]{}, new int[]{}), 0);

        System.out.println("--Пара 5--");
        Check.eq("maxDistanceFast(рестораны)", maxDistanceFast(DeliveryData.restaurantX, DeliveryData.restaurantY), 14);
        Check.eq("maxDistanceFast({0, 3}, {0, 4})", maxDistanceFast(new int[] {0,3}, new int[] {0,4}), 7);
        Check.eq("maxDistanceFast({5}, {5})", maxDistanceFast(new int[] {5}, new int[] {5}), 0);
        Check.eq("maxDistanceFast({}, {})", maxDistanceFast(new int[] {}, new int[] {}), 0);


        for (int seed = 0; seed <= 99; seed++){
            int[] xs = BigData.randomArray(1000, 0, 1000, seed);
            int[] ys = BigData.randomArray(1000, 0, 1000, seed+1000);
            if (maxDistance(xs, ys) != maxDistanceFast(xs, ys)){
                System.out.println("FAIL" + seed);
            }
        }

        System.out.println("---Классы---");
        Point a = new Point(2,3);
        Point b = new Point(5, 7);
        Check.eq("a.distanceTo(b)", a.distanceTo(b), 7);
        Check.eq("b.distanceTo(a)", b.distanceTo(a), 7);
        Check.eq("a.distanceTo(a)", a.distanceTo(a), 0);


        System.out.println("---Методы класса---");
        Point p = new Point(2, 3);
        Point q = new Point(2, 3);
        Check.eq("p.sameAs(q)", p.sameAs(q), true);
        Check.eq("p.sameAs(new Point(3, 2))", p.sameAs(new Point(3, 2)),false);


        System.out.println("---Функции---");
        Point[] rs = loadRestaurants();
        Check.eq("rs[1].x", rs[1].x, 8);
        Check.eq("rs[1].y", rs[1].y, 1);
        Check.eq("deliveryCost(rs[0], new Point(4, 4))", deliveryCost(rs[0], new Point(4, 4)), 9900);
        Check.eq("deliveryCost(rs[0], new Point(9, 9))", deliveryCost(rs[0], new Point(9, 9)), -1);
        Check.eq("nearestRestaurant(rs, new Point(7, 1))", nearestRestaurant(rs, new Point(7, 1)), 1);
        Check.eq("nearestRestaurant(rs, new Point(0, 9))", nearestRestaurant(rs, new Point(0, 9)), 3);
        Check.eq("nearestRestaurant(new Point[0], ...)", nearestRestaurant(new Point[0], new Point(0, 0)), -1);

        System.out.println("--- Объекты и ссылки ---");

        Point A = new Point(2, 3);
        Point B = A;
        B.x = 10;
        System.out.println(A.x);

        Point V = new Point(2, 3);
        System.out.println(A == V);
        System.out.println(A == B);

        Point[] M = new Point[3];
        M[0] = A;
        System.out.println(M[0].x);
        System.out.println(M[1]);

        shiftRight(A);
        System.out.println(A.x);

        System.out.println("--- Исключения ---");
        Check.fails("Point: (11, 5)", () -> new Point(11, 5));
        Check.fails("Point: (-1, 0)", () -> new Point(-1, 0));
        Check.fails("deliveryCost(-5)", () -> deliveryCost(-5));
        Check.fails("nightPrice(9900, -60)", () -> nightPrice(9900, -60));
        ShoppingCart cart = new ShoppingCart(Restaurant.loadAll()[2]);
        Check.fails("ShoppingCart: add(8, 0)", () -> cart.add(8, 0));

        System.out.println("--- Строки ---");
        Check.eq("parsePoint(\"7,8\").x", parsePoint("7,8").x, 7);
        Check.eq("parsePoint(\" 7 , 8 \").y", parsePoint(" 7 , 8 ").y, 8);
        Check.fails("parsePoint(\"7;8\")", () -> parsePoint("7;8"));
        Check.fails("parsePoint(\"a,8\")", () -> parsePoint("a,8"));
        Check.fails("parsePoint(\"\")", () -> parsePoint(""));

        String[] textAddresses = {"7,8", "0,0", "x,1", "10,10", "5,6"};
        Check.eq("countDeliverable(textAddresses, (5, 6))", countDeliverable(textAddresses, new Point(5, 6)), 3);
        Check.eq("countDeliverable({})", countDeliverable(new String[0], new Point(5, 6)), 0);

        try{
            Point badPoint = new Point(12, 3);
        } catch (IllegalArgumentException e){
            System.out.println("Ошибка:" + e.getMessage());
        }
        System.out.println("--- Проект:Delivery.cost---");
        Point rest = new Point(5,6);
        Point cl = new Point(7,8);
        Check.eq("21:30, 1340 P", cost(rest, cl, 1290, 134000), 11900);
        Check.eq("23:20, 1340 ₽", cost(rest, cl, 1400, 134000), 15470);
        Check.eq("03:00, 1340 P", cost(rest, cl, 180, 134000), 15470);
        Check.eq("ровно 1500 ₽", cost(rest, cl, 1290, 150000), 0);
        Check.eq("та же точка", cost(rest, rest, 1290, 50000), 9900);
        Check.eq("дальше 10км", cost(new Point(0,0),new Point(10,10), 1290, 1000), - 1);
        Check.eq("дальше 10км, 2000 ₽", cost(new Point(0,0),new Point(10,10), 1290, 200000), - 1);
        
    }
}
