package src.main.java.delivery;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.lang.reflect.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * СИМУЛЯТОР ДОСТАВКИ.
 *
 * Запустить main — в браузере откроется страница. Кнопки на странице вызывают
 * настоящие методы из этого проекта, а справа печатается лента: чья функция
 * сработала, с какими аргументами и что вернула.
 *
 */
public class Simulator {

    private final Path web;
    private final SimCalls calls;
    private final SimSource source;

    // ---------- Состояние города ----------
    private int now;                    // минуты от полуночи
    private Restaurant[] restaurants;
    private Dish[] dishes;
    private Courier[] couriers;
    private Review[] reviews;
    private OrderRecord[] orders;
    private WorkingHours[] hours;
    private Point[] points;
    private int selected;               // выбранный ресторан
    private ShoppingCart cart;
    private Point client;
    private Promocode promo;
    private Review[] morning;           // отзывы из данных проекта
    private Review[] mine;              // своя оценка: не больше одной на ресторан
    private List<Map<String, Object>> history;   // все заказы, новые сверху
    /** Скидка дня: номер блюда и проценты. «Начать день заново» берёт следующую строку. */
    private static final int[][] DEALS = {{8, 20}, {4, 10}, {13, 10}, {9, 10}};
    private String hint = "";           // подсказка под полем промокода
    private int day = -1;
    private int[] deal;
    private final Map<String, Object> view = new LinkedHashMap<>();
    private String message;

    private Simulator(Path root) throws IOException {
        web = root.resolve("simulator");
        Map<String, String> authors = new HashMap<>();
        for (String line : Files.readAllLines(web.resolve("authors.txt"), StandardCharsets.UTF_8)) {
            int eq = line.lastIndexOf('=');
            if (eq > 0) authors.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
        }
        calls = new SimCalls(authors);
        source = new SimSource(root.resolve("src/main/java/delivery"));
    }

    public static void main(String[] args) throws IOException {
        Path root = findRoot();
        if (root == null) {
            System.out.println("Не нашлась папка simulator. Она должна лежать в корне проекта, рядом с src.");
            return;
        }
        boolean traced = false;
        try {
            traced = SimTrace.run(root, args);
        } catch (LinkageError e) {
            // в этой Java нет компилятора — обойдёмся без отметок
        }
        if (!traced) start(root, args);
    }

    /** Поднять сайт. Обычно работает на копии проекта с отметками, см. SimTrace. */
    static void start(Path root, String[] args) throws IOException {
        Simulator sim = new Simulator(root);
        HttpServer server = null;
        int port = 8080;
        while (server == null) {
            try {
                server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
            } catch (BindException e) {
                if (++port > 8099) throw e;
            }
        }
        server.createContext("/", sim::handle);
        server.start();
        String url = "http://127.0.0.1:" + port + "/";
        System.out.println("Симулятор запущен: " + url);
        System.out.println("Чтобы остановить, нажмите красный квадрат в IntelliJ.");
        if (args.length == 0 && !openBrowser(url)) {
            System.out.println("Браузер сам не открылся — откройте адрес вручную.");
        }
    }

    /** Windows и macOS открывают адрес через Desktop, на Linux он есть не везде — там пробуем xdg-open. */
    private static boolean openBrowser(String url) {
        try {
            java.awt.Desktop.getDesktop().browse(URI.create(url));
            return true;
        } catch (Exception | Error e) {
            try {
                new ProcessBuilder("xdg-open", url).start();
                return true;
            } catch (Exception | Error noCommand) {
                return false;
            }
        }
    }

    /** Корень проекта: ищем папку simulator вверх от папки запуска, а потом от скомпилированных классов. */
    private static Path findRoot() {
        List<Path> starts = new ArrayList<>();
        starts.add(Paths.get("").toAbsolutePath());
        try {
            starts.add(Paths.get(Simulator.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        } catch (Exception e) {
            // не узнали, где лежат классы, — хватит и папки запуска
        }
        for (Path start : starts) {
            for (Path p = start; p != null; p = p.getParent()) {
                if (Files.exists(p.resolve("simulator").resolve("index.html"))) return p;
            }
        }
        return null;
    }

    // ==================== Сервер ====================

    private synchronized void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        try {
            if (path.startsWith("/api/")) {
                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                send(ex, 200, "application/json", json(answer(path.substring(5), parse(body))).getBytes(StandardCharsets.UTF_8));
                return;
            }
            Path file = web.resolve(path.equals("/") ? "index.html" : path.substring(1)).normalize();
            if (!file.startsWith(web) || !Files.isRegularFile(file)) {
                send(ex, 404, "text/plain", "Нет такого файла".getBytes(StandardCharsets.UTF_8));
                return;
            }
            send(ex, 200, type(file.toString()), Files.readAllBytes(file));
        } finally {
            ex.close();
        }
    }

    private static String type(String name) {
        if (name.endsWith(".html")) return "text/html";
        if (name.endsWith(".css")) return "text/css";
        if (name.endsWith(".js")) return "text/javascript";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".woff2")) return "font/woff2";
        if (name.endsWith(".webp")) return "image/webp";
        return "text/plain";
    }

    private static void send(HttpExchange ex, int code, String type, byte[] data) throws IOException {
        boolean picture = type.startsWith("font") || type.equals("image/webp");
        ex.getResponseHeaders().set("Content-Type", picture ? type : type + "; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", picture ? "max-age=3600" : "no-store");
        ex.sendResponseHeaders(code, data.length);
        ex.getResponseBody().write(data);
    }

    private static Map<String, String> parse(String body) {
        Map<String, String> result = new HashMap<>();
        for (String pair : body.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                result.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
            }
        }
        return result;
    }

    private Map<String, Object> answer(String action, Map<String, String> p) {
        Map<String, Object> out = new LinkedHashMap<>();
        message = null;
        try {
            Object data = act(action, p);
            if (data != null) out.put("data", data);
        } catch (SimCalls.Failed e) {
            out.put("error", String.valueOf(e.error.getMessage()));
            out.put("errorType", e.error.getClass().getSimpleName());
            out.put("own", SimCalls.isOwn(e.error));
            out.put("where", calls.where(e.error, calls.lastId()));
        } catch (NumberFormatException e) {
            out.put("error", "Здесь нужно целое число");
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.put("error", String.valueOf(e.getMessage()));
        } catch (RuntimeException | StackOverflowError e) {
            // функция отработала, но вернула то, с чем сайт не справился: например, null
            out.put("error", String.valueOf(e.getMessage()));
            out.put("errorType", e.getClass().getSimpleName());
            out.put("own", false);
            out.put("where", calls.where(e, calls.lastId()));
        }
        if (message != null) out.put("message", message);
        out.put("log", calls.takeLog());
        out.put("used", calls.used);
        out.put("view", view);
        return out;
    }

    private static int num(Map<String, String> p, String key) {
        return Integer.parseInt(p.getOrDefault(key, "").trim());
    }

    // ==================== Действия ====================

    private Object act(String action, Map<String, String> p) {
        switch (action) {
            case "start":
                if (!ready) reset();
                return functions();
            case "reset":
                reset();
                return null;
            case "time":
                now = num(p, "now");
                refreshTime();
                refreshReach();
                refreshQuote();
                return null;

            // ---------- Заказ ----------
            case "order/restaurant":
                selected = num(p, "id");
                refreshMenu();
                return null;
            case "order/add":
                return addDish(num(p, "dish"), num(p, "count"));
            case "order/set":
                setCount(num(p, "dish"), num(p, "count"));
                return null;
            case "order/again":
                again(num(p, "no"));
                return null;
            case "order/clear":
                cart = null;
                promo = null;
                refreshPromo();
                refreshCart();
                return null;
            case "order/client":
                client = (Point) calls.create("Point", num(p, "x"), num(p, "y"));
                int near = calls.asInt(calls.call("Delivery.nearestRestaurant", points, client));
                message = "Ближе всего к этому адресу «" + restaurants[near].name + "»";
                refreshReach();
                refreshQuote();
                return null;
            case "order/promo":
                return enterPromo(p.getOrDefault("code", "").trim());
            case "order/best":
                return bestPromo();
            case "order/find":
                return findDish(p.getOrDefault("name", "").trim());
            case "order/range":
                int count = calls.asInt(calls.call("Menu.countInPriceRange", num(p, "min") * 100, num(p, "max") * 100));
                message = "Блюд в этих пределах: " + count;
                return null;
            case "order/details":
                return cartDetails();
            case "order/place":
                return placeOrder();
            case "order/delivered":
                delivered(num(p, "no"));
                return null;

            // ---------- Диспетчер ----------
            case "disp/nearest":
                selected = num(p, "id");
                view.put("selected", selected);
                Courier c = (Courier) calls.call("Couriers.nearestFree", couriers, restaurants[selected].location);
                message = c == null ? "Свободных курьеров нет" : c.name + " ближе всех к ресторану «" + restaurants[selected].name + "»";
                return map("courier", indexOf(c));
            case "disp/least":
                int least = calls.asInt(calls.call("Couriers.leastLoadedFree", (Object) couriers));
                message = least == -1 ? "Свободных курьеров нет" : "Меньше всех заказов у свободного курьера: " + couriers[least].name;
                return map("courier", least);
            case "disp/take":
                Courier taken = couriers[num(p, "courier")];
                calls.on(taken, "takeOrder");
                refreshCouriers();
                message = "Заказ выдан. Курьер: " + taken.name;
                return null;
            case "disp/free":
                couriers[num(p, "courier")].busy = false;
                refreshCouriers();
                return null;
            case "disp/compare":
                return compare(couriers[num(p, "a")], couriers[num(p, "b")]);
            case "disp/new":
                Courier fresh = (Courier) calls.create("Courier", p.getOrDefault("name", ""), num(p, "x"), num(p, "y"), false, num(p, "orders"));
                couriers = Arrays.copyOf(couriers, couriers.length + 1);
                couriers[couriers.length - 1] = fresh;
                refreshCouriers();
                message = "На смене новый курьер: " + fresh.name;
                return map("courier", couriers.length - 1);
            case "disp/share":
                return map("share", calls.call("Couriers.distribute", num(p, "k")));
            case "disp/route":
                return route(num(p, "id"), p.getOrDefault("stops", ""));

            case "analytics":
                return analytics();
            case "analytics/add":
                OrderRecord r = (OrderRecord) calls.create("OrderRecord", num(p, "hour"), num(p, "total"), num(p, "client"), num(p, "restaurant"));
                orders = (OrderRecord[]) calls.call("Analytics.addOrder", orders, r);
                refreshLoad();
                return analytics();
            case "reviews":
                return reviews(num(p, "id"));
            case "reviews/add":
                // новая оценка заменяет прежнюю, а не прибавляется к ней
                Review review = (Review) calls.create("Review", num(p, "id"), num(p, "stars"));
                mine[num(p, "id")] = review;
                collectReviews();
                return reviews(num(p, "id"));
            case "reviews/remove":
                mine[num(p, "id")] = null;
                collectReviews();
                return reviews(num(p, "id"));
            case "lab":
                return lab(p.getOrDefault("pair", ""), num(p, "n"));

            // ---------- Все функции ----------
            case "fn/info":
                return info(p.get("id"));
            case "fn/run":
                return runFunction(p);
            default:
                throw new IllegalArgumentException("Неизвестное действие: " + action);
        }
    }

    private boolean ready;              // день начался без ошибок

    private void reset() {
        ready = false;
        now = 1110;
        selected = 2;
        cart = null;
        promo = null;
        restaurants = (Restaurant[]) calls.call("Restaurant.loadAll");
        points = (Point[]) calls.call("Delivery.loadRestaurants");
        hours = (WorkingHours[]) calls.call("Time.loadHours");
        dishes = (Dish[]) calls.call("Menu.loadDishes");
        day++;
        deal = DEALS[day % DEALS.length];
        calls.on(dishes[deal[0]], "discount", deal[1]);
        couriers = (Courier[]) calls.call("Couriers.loadCouriers");
        morning = (Review[]) calls.call("Reviews.loadReviews");
        reviews = morning;
        mine = new Review[restaurants.length];
        history = new ArrayList<>();
        orders = (OrderRecord[]) calls.call("Analytics.loadOrders");
        client = new Point(7, 8);
        view.clear();
        view.put("history", history);
        List<Object> list = new ArrayList<>();
        for (Restaurant r : restaurants) {
            list.add(map("id", r.id, "name", r.name, "x", r.location.x, "y", r.location.y,
                    "open", r.openTime, "close", r.closeTime, "minOrder", rub(r.minOrder)));
        }
        view.put("restaurants", list);
        List<Object> all = new ArrayList<>();
        for (int i = 0; i < dishes.length; i++) {
            all.add(map("id", i, "name", dishes[i].name, "kop", dishes[i].price, "price", rub(dishes[i].price), "restaurant", dishes[i].restaurantId));
        }
        view.put("catalog", all);
        view.put("deal", map("dish", deal[0], "percent", deal[1], "old", rub(DeliveryData.dishPrices[deal[0]])));
        refreshReach();
        refreshTime();
        refreshRatings();
        refreshMenu();
        refreshCouriers();
        refreshCart();
        refreshLoad();
        refreshPromo();
        ready = true;
    }

    // ---------- Что видно на странице ----------

    /** Цена словами: через Menu.formatPrice. */
    private String rub(int kopecks) {
        return (String) calls.call("Menu.formatPrice", kopecks);
    }

    private void refreshTime() {
        view.put("now", now);
        view.put("clock", calls.call("Time.formatTime", now));
        view.put("openCount", calls.call("Time.countOpen", hours, now));
        view.put("nightCount", calls.call("Time.countNight", (Object) hours));
        List<Object> list = new ArrayList<>();
        for (Restaurant r : restaurants) {
            boolean open = calls.asBool(calls.on(r, "isOpen", now));
            list.add(map("open", open, "wait", open ? 0 : calls.on(r, "minutesUntilOpen", now)));
        }
        view.put("status", list);
    }

    /** Сколько стоит доставка от каждого ресторана до выбранного адреса. */
    private void refreshReach() {
        List<Object> list = new ArrayList<>();
        for (Restaurant r : restaurants) {
            int cost = calls.asInt(calls.call("Delivery.cost", r.location, client, now, 0));
            list.add(map("km", calls.on(r.location, "distanceTo", client), "far", cost == -1, "cost", cost == -1 ? "" : rub(cost)));
        }
        view.put("reach", list);
    }

    /** Все отзывы: утренние и свои оценки, по одной на ресторан. */
    private void collectReviews() {
        List<Review> all = new ArrayList<>(Arrays.asList(morning));
        for (Review r : mine) {
            if (r != null) all.add(r);
        }
        reviews = all.toArray(new Review[0]);
        refreshRatings();
    }

    private void refreshRatings() {
        int[] stars = new int[mine.length];
        for (int i = 0; i < mine.length; i++) stars[i] = mine[i] == null ? 0 : mine[i].stars;
        view.put("mine", stars);
        List<Object> list = new ArrayList<>();
        for (Restaurant r : restaurants) {
            list.add(map("rating", calls.on(r, "rating", (Object) reviews), "count", calls.on(r, "reviewsCount", (Object) reviews)));
        }
        view.put("ratings", list);
    }

    private void refreshMenu() {
        view.put("selected", selected);
        int[] order = (int[]) calls.call("Menu.sortedByPrice", selected);
        int cheapest = calls.asInt(calls.call("Menu.cheapestInRestaurant", dishes, selected));
        List<Object> list = new ArrayList<>();
        for (int i : order) {
            Dish d = dishes[i];
            list.add(map("id", i, "name", d.name, "price", rub(d.price), "cook", d.cookMinutes,
                    "drink", calls.on(d, "isDrink"), "cheapest", i == cheapest));
        }
        view.put("menu", list);
    }

    /** Загруженность для главной страницы: сколько заказов в каждый час и когда их больше всего. */
    private void refreshLoad() {
        int[] orderHours = new int[orders.length];
        for (int i = 0; i < orders.length; i++) orderHours[i] = orders[i].hour;
        view.put("load", map(
                "byHour", calls.call("Analytics.countByHour", orderHours),
                "peak", calls.call("Analytics.peakHour", (Object) orders)));
    }

    private void refreshCouriers() {
        List<Object> list = new ArrayList<>();
        for (Courier c : couriers) {
            list.add(map("name", c.name, "x", c.location.x, "y", c.location.y, "busy", c.busy,
                    "orders", c.currentOrders, "earned", rub(calls.asInt(calls.on(c, "earnings")))));
        }
        view.put("couriers", list);
        view.put("freeCount", calls.call("Couriers.freeCount", (Object) couriers));
        int[] load = new int[couriers.length];
        for (int i = 0; i < load.length; i++) load[i] = couriers[i].currentOrders;
        view.put("gap", calls.call("Couriers.minLoadGapFast", load));
    }

    private void refreshCart() {
        hint = "";
        // в корзине у каждого блюда своя цена, скидку дня применяем и там
        for (CartItem item : cart == null ? new CartItem[0] : cart.items) {
            if (item.dishIndex == deal[0] && item.dish.price == DeliveryData.dishPrices[deal[0]]) {
                calls.on(item.dish, "discount", deal[1]);
            }
        }
        List<Object> list = new ArrayList<>();
        if (cart != null) {
            for (CartItem item : cart.items) {
                list.add(map("id", item.dishIndex, "name", calls.on(item, "name"),
                        "count", calls.call("Cart.countOf", cart.items, item.dishIndex),
                        "total", rub(calls.asInt(calls.on(item, "total")))));
            }
        }
        view.put("cart", list);
        view.put("cartRestaurant", cart == null ? -1 : cart.rest.id);
        if (cart != null) {
            view.put("different", calls.call("Cart.distinctCountFast", cartNumbers()));
            view.put("main", calls.call("Cart.mostExpensive", cartNumbers()));
        }
        refreshQuote();
    }

    /** Чек: каждую строку считает функция своего модуля, итог складывает Order. */
    private void refreshQuote() {
        view.put("client", map("x", client.x, "y", client.y));
        view.put("promo", promo == null ? "" : promo.code);
        if (cart == null || cart.items.length == 0) {
            view.put("quote", null);
            return;
        }
        int sum = calls.asInt(calls.on(cart, "total"));
        int full = calls.asInt(calls.call("Cart.cartTotal", cartNumbers()));     // по ценам без скидки дня
        int discount = promo == null || !fits(promo.code) ? 0 : calls.asInt(calls.on(promo, "discountFor", sum));
        int delivery = calls.asInt(calls.call("Delivery.cost", cart.rest.location, client, now, sum));
        Object eta = calls.call("Time.eta", cartNumbers(), cart.rest.id, client.x, client.y, now);
        int total = calls.asInt(calls.on(order(), "total"));
        view.put("quote", map(
                "sum", rub(sum),
                "saved", full > sum ? rub(full - sum) : "",
                "left", sum >= 150000 ? "" : rub(150000 - sum),
                "enough", calls.on(cart, "isMinOrderReached"),
                "discount", discount == 0 ? "" : rub(discount),
                "promoHint", hint,
                "promoNote", promo == null || discount > 0 ? "" : !fits(promo.code) ? promo.code + " действует только " + rule(promo.code)
                        : promo.code + " действует от " + rub(promo.minTotal),
                "delivery", delivery == -1 ? "" : delivery == 0 ? "бесплатно" : rub(delivery),
                "far", delivery == -1,
                "distance", calls.on(cart.rest.location, "distanceTo", client),
                "total", total == -1 ? "" : rub(total),
                "eta", eta));
    }

    private Order order() {
        Order order = (Order) calls.create("Order", cart.rest, cart.items, client, now);
        if (promo != null && fits(promo.code)) calls.on(order, "setPromo", promo);
        return order;
    }

    // ---------- Заказ ----------

    private Object addDish(int dish, int count) {
        ShoppingCart target = cart != null ? cart : (ShoppingCart) calls.create("ShoppingCart", restaurants[selected]);
        boolean added = calls.asBool(calls.on(target, "add", dish, count));
        if (!added) {
            message = "Не добавилось: в корзине блюда из «" + target.rest.name + "», а это из другого ресторана";
            return null;
        }
        cart = target;
        refreshCart();
        return null;
    }

    /** Кнопки «−» и «+» в корзине. */
    private void setCount(int dish, int count) {
        for (CartItem item : cart.items) {
            if (item.dishIndex == dish && count == item.quantity + 1) {
                calls.call("Cart.addOne", item);
                refreshCart();
                return;
            }
        }
        // порций стало меньше: выписываем номера блюд заново и собираем из них корзину
        List<Integer> list = new ArrayList<>();
        for (CartItem item : cart.items) {
            int n = item.dishIndex == dish ? count : item.quantity;
            for (int i = 0; i < n; i++) list.add(item.dishIndex);
        }
        cart = list.isEmpty() ? null : collect(cart.rest, toArray(list));
        refreshCart();
    }

    /** Корзина из номеров блюд, например {8, 10, 10}. */
    private ShoppingCart collect(Restaurant rest, int[] numbers) {
        CartItem[] items = (CartItem[]) calls.call("Cart.toItems", numbers);
        return (ShoppingCart) calls.create("ShoppingCart", rest, items);
    }

    /** Повторить заказ из истории. */
    private void again(int no) {
        for (Map<String, Object> trip : history) {
            if ((int) trip.get("no") != no) continue;
            List<Integer> list = new ArrayList<>();
            for (Object row : (List<?>) trip.get("items")) {
                Map<?, ?> item = (Map<?, ?>) row;
                for (int i = 0; i < (int) item.get("count"); i++) list.add((Integer) item.get("id"));
            }
            int[] numbers = toArray(list);
            if (!calls.asBool(calls.call("Cart.isSingleRestaurant", numbers))) {
                message = "В этом заказе блюда из разных ресторанов";
                return;
            }
            promo = null;
            selected = (int) trip.get("restaurantId");
            cart = collect(restaurants[selected], numbers);
            message = calls.asBool(calls.call("Cart.isMinOrderReached", numbers)) ? "Собрали такую же корзину"
                    : "Собрали такую же корзину, но до минимального заказа не хватает";
            refreshPromo();
            refreshMenu();
            refreshCart();
        }
    }

    private static int[] toArray(List<Integer> list) {
        int[] a = new int[list.size()];
        for (int i = 0; i < a.length; i++) a[i] = list.get(i);
        return a;
    }

    private int[] cartNumbers() {
        List<Integer> list = new ArrayList<>();
        if (cart != null) {
            for (CartItem item : cart.items) {
                for (int i = 0; i < item.quantity; i++) list.add(item.dishIndex);
            }
        }
        return toArray(list);
    }

    private Object cartDetails() {
        int[] numbers = cartNumbers();
        int best = calls.asInt(calls.call("Cart.mostExpensive", numbers));
        Map<String, Object> result = map(
                "different", calls.call("Cart.distinctCount", numbers),
                "expensive", best == -1 ? "" : dishes[best].name,
                "single", calls.call("Cart.isSingleRestaurant", numbers));
        if (cart != null) {
            result.put("cook", calls.on(cart, "cookTime"));
            calls.on(cart, "print");
        }
        return result;
    }

    // ---------- Условия промокодов ----------
    // В DeliveryData у промокода есть только минимальная сумма. Остальные условия проверяет сайт.

    /** Условие словами, как на карточке промокода. */
    private static String rule(String code) {
        switch (code) {
            case "WELCOME10": return "на первый заказ";
            case "PIZZA300": return "на заказ с пиццей";
            case "COFFEE50": return "в «Кофе и точка»";
            default: return "";
        }
    }

    /** Промокод на первый заказ после первого заказа больше не действует. */
    private boolean spent(String code) {
        return code.equals("WELCOME10") && !history.isEmpty();
    }

    /** Подходит ли корзина под условие промокода. Сумму здесь не проверяем. */
    private boolean fits(String code) {
        if (spent(code) || cart == null) return false;
        if (code.equals("COFFEE50")) return cart.rest.id == 4;
        if (code.equals("PIZZA300")) return Arrays.stream(cart.items).anyMatch(i -> i.dishIndex == 8 || i.dishIndex == 9);
        return true;
    }

    /** Цена каждого блюда с промокодом. Только для процентов: скидка в рублях даётся на заказ, а не на блюдо. */
    private void refreshPromo() {
        Map<String, Object> prices = new LinkedHashMap<>();
        for (int i = 0; promo != null && promo.type == 0 && i < dishes.length; i++) {
            if (i == deal[0]) continue;             // у блюда дня уже своя цена
            int price = calls.asInt(calls.call("Promo.finalPrice", new int[]{i}, promo.code));
            if (price < dishes[i].price) prices.put("" + i, rub(price));
        }
        view.put("promoPrice", prices);
        List<Object> codes = new ArrayList<>();
        for (int i = 0; i < DeliveryData.promoCodes.length; i++) {
            codes.add(map("code", DeliveryData.promoCodes[i], "percent", DeliveryData.promoType[i] == 0,
                    "value", DeliveryData.promoValue[i], "min", DeliveryData.promoMinTotal[i],
                    "rule", rule(DeliveryData.promoCodes[i]), "spent", spent(DeliveryData.promoCodes[i])));
        }
        view.put("promos", codes);
    }

    private Object enterPromo(String code) {
        promo = null;
        hint = "";
        if (!calls.asBool(calls.call("Promo.isValidFormat", code))) {
            message = "Неправильный формат: нужны заглавные буквы и цифры, от 5 до 12 знаков";
        } else {
            promo = (Promocode) calls.call("Promocode.find", code);
            if (promo == null) {
                message = "Такого промокода нет";
            } else if (spent(code)) {
                promo = null;
                message = code + " действует только " + rule(code);
            } else if (cart != null && !fits(code)) {
                message = code + " действует только " + rule(code);
            } else if (cart != null && !calls.asBool(calls.on(promo, "appliesTo", cart.total()))) {
                message = "Промокод есть, но действует от " + rub(promo.minTotal);
            } else {
                message = "Промокод " + promo.code + " принят";
            }
        }
        refreshPromo();
        refreshQuote();
        return null;
    }

    /** Ни один промокод не подошёл: подсказать тот, до которого осталось добрать меньше всего. */
    private String nearestPromo(int total) {
        int nearest = -1;
        for (int i = 0; i < DeliveryData.promoCodes.length; i++) {
            if (fits(DeliveryData.promoCodes[i]) && DeliveryData.promoMinTotal[i] > total
                    && (nearest == -1 || DeliveryData.promoMinTotal[i] < DeliveryData.promoMinTotal[nearest])) {
                nearest = i;
            }
        }
        String text = "Сейчас ни один промокод не подходит.";
        return nearest == -1 ? text : text + " До " + DeliveryData.promoCodes[nearest] + " не хватает "
                + rub(DeliveryData.promoMinTotal[nearest] - total) + ".";
    }

    private Object bestPromo() {
        int total = cart == null ? 0 : cart.total();
        int best = calls.asInt(calls.call("Promo.bestPromo", total));
        if (best != -1 && !fits(DeliveryData.promoCodes[best])) {
            // самый выгодный не подошёл по условию — ищем лучший из остальных
            best = -1;
            int max = 0;
            for (int i = 0; i < DeliveryData.promoCodes.length; i++) {
                if (!fits(DeliveryData.promoCodes[i])) continue;
                int discount = calls.asInt(calls.call("Promo.discountFor", i, total));
                if (discount > max) {
                    max = discount;
                    best = i;
                }
            }
        }
        if (best == -1) {
            promo = null;
            refreshPromo();
            hint = nearestPromo(total);
            refreshQuote();
            return null;
        }
        enterPromo(DeliveryData.promoCodes[best]);
        message = "Выгоднее всего " + DeliveryData.promoCodes[best];
        return null;
    }

    private Object findDish(String name) {
        int index = calls.asInt(calls.call("Menu.findDish", dishes, name));
        if (index == -1) {
            message = "Блюда «" + name + "» нет ни в одном ресторане";
            return null;
        }
        int open = calls.asInt(calls.call("Menu.findOpenDish", name, now));
        selected = dishes[open == -1 ? index : open].restaurantId;
        message = "«" + name + "» есть в «" + restaurants[selected].name + "»" + (open == -1 ? ", но сейчас там закрыто" : ", сейчас открыто");
        refreshMenu();
        return map("dish", open == -1 ? index : open);
    }

    private Object placeOrder() {
        if (cart == null || cart.items.length == 0) {
            message = "Сначала нужно положить что-нибудь в корзину";
            return null;
        }
        Restaurant r = cart.rest;
        if (!calls.asBool(calls.on(r, "isOpen", now))) {
            int left = calls.asInt(calls.on(r, "minutesUntilOpen", now));
            message = "«" + r.name + "»: сейчас закрыто. Откроется через " + (left >= 60 ? left / 60 + " ч " : "") + (left % 60 > 0 ? left % 60 + " мин" : "");
            return null;
        }
        if (!calls.asBool(calls.on(cart, "isMinOrderReached"))) {
            message = "Минимальный заказ здесь " + rub(r.minOrder);
            return null;
        }
        Order order = order();
        int total = calls.asInt(calls.on(order, "total"));
        if (total == -1) {
            message = "Дальше 10 км не доставляем";
            return null;
        }
        Courier courier = (Courier) calls.call("Couriers.nearestFree", couriers, r.location);
        if (courier == null) {
            message = "Все курьеры заняты. Подождите, пока кто-нибудь доедет, или освободите курьера в отладке";
            return null;
        }
        int toRestaurant = calls.asInt(calls.on(courier, "distanceTo", r.location));
        // время доставки считает Time.eta, и по нему же потом идут часы на сайте
        String eta = (String) calls.call("Time.eta", cartNumbers(), r.id, client.x, client.y, now);
        int arrive = calls.asInt(calls.call("Time.parseTime", eta));
        calls.on(courier, "takeOrder");
        OrderRecord record = (OrderRecord) calls.on(order, "toRecord", 14);
        orders = (OrderRecord[]) calls.call("Analytics.addOrder", orders, record);
        refreshLoad();
        int who = indexOf(courier);
        Map<String, Object> trip = map("no", history.size() + 1, "delivered", false,
                "clock", calls.call("Time.formatTime", now), "items", view.get("cart"), "quote", view.get("quote"), "promo", view.get("promo"),
                "courier", who, "name", courier.name,
                "from", at(courier.location), "restaurant", at(r.location), "client", at(client),
                "restaurantId", r.id, "restaurantName", r.name, "total", rub(total), "eta", eta,
                "arrive", arrive, "km", toRestaurant);
        history.add(0, trip);
        cart = null;
        promo = null;
        refreshPromo();
        refreshCart();
        refreshCouriers();
        return trip;
    }

    /** Курьер доехал: он снова свободен и стоит у клиента, часы переходят на время доставки. */
    private void delivered(int no) {
        for (Map<String, Object> trip : history) {
            if ((int) trip.get("no") != no || (boolean) trip.get("delivered")) continue;
            trip.put("delivered", true);
            Map<?, ?> to = (Map<?, ?>) trip.get("client");
            Courier done = couriers[(int) trip.get("courier")];
            done.busy = false;
            done.location = new Point((int) to.get("x"), (int) to.get("y"));
            int arrive = (int) trip.get("arrive");
            if ((arrive - now + 1440) % 1440 < 720) now = arrive;   // часы не идут назад
            refreshTime();
            refreshReach();
            refreshCouriers();
            refreshQuote();
        }
    }

    private static Map<String, Object> at(Point p) {
        return map("x", p.x, "y", p.y);
    }

    private int indexOf(Courier c) {
        for (int i = 0; i < couriers.length; i++) {
            if (couriers[i] == c) return i;
        }
        return -1;
    }

    // ---------- Диспетчер ----------

    private Object compare(Courier a, Courier b) {
        boolean busier = calls.asBool(calls.on(a, "busierThan", b));
        int da = calls.asInt(calls.on(a, "distanceTo", client));
        int db = calls.asInt(calls.on(b, "distanceTo", client));
        message = "Заказов больше у первого курьера (" + a.name + "), чем у второго (" + b.name + "): " + (busier ? "да" : "нет")
                + ". До клиента: " + da + " и " + db + " км";
        return null;
    }

    private Object route(int id, String text) {
        List<Point> stops = new ArrayList<>();
        for (String s : text.split(";")) {
            if (!s.trim().isEmpty()) stops.add((Point) calls.call("Delivery.parsePoint", s));
        }
        if (stops.isEmpty()) throw new IllegalArgumentException("Сначала нужно отметить адреса на карте");
        int[] xs = new int[stops.size()], ys = new int[stops.size()];
        for (int i = 0; i < xs.length; i++) {
            xs[i] = stops.get(i).x;
            ys[i] = stops.get(i).y;
        }
        Point start = restaurants[id].location;
        int[] order = (int[]) calls.call("Route.greedyOrder", start.x, start.y, xs, ys);
        Map<String, Object> result = map("order", order, "length", calls.call("Route.routeLengthFromRestaurant", id, xs, ys, order));
        if (xs.length == 4) {
            result.put("best", calls.call("Route.bestLength4", start.x, start.y, xs, ys));
        }
        return result;
    }

    // ---------- Аналитика ----------

    private Object analytics() {
        int[] orderHours = new int[orders.length], clients = new int[orders.length];
        int evening = 0;
        for (int i = 0; i < orders.length; i++) {
            orderHours[i] = orders[i].hour;
            clients[i] = orders[i].clientId;
            if (calls.asBool(calls.on(orders[i], "isEvening"))) evening++;
        }
        List<Object> byRestaurant = new ArrayList<>();
        for (Restaurant r : restaurants) {
            int sum = calls.asInt(calls.call("Analytics.revenueByRestaurant", orders, r.id));
            byRestaurant.add(map("name", r.name, "sum", sum, "text", rub(sum)));
        }
        return map(
                "count", orders.length,
                "revenue", rub(calls.asInt(calls.call("Analytics.totalRevenue", (Object) orders))),
                "peak", calls.call("Analytics.peakHour", (Object) orders),
                "byHour", calls.call("Analytics.countByHour", orderHours),
                "byRestaurant", byRestaurant,
                "big", calls.call("Analytics.countBig", (Object) orders),
                "evening", evening,
                "repeat", calls.call("Analytics.repeatClients", clients),
                "average", rub((int) Math.round((Double) calls.call("Analytics.averageCheck"))),
                "best", rub(calls.asInt(calls.call("Analytics.revenueOfBestRestaurant"))));
    }

    // ---------- Отзывы ----------

    private Object reviews(int id) {
        List<Integer> stars = new ArrayList<>();
        int bad = 0;
        for (Review r : reviews) {
            if (r.restaurantId != id) continue;
            stars.add(r.stars);
            if (calls.asBool(calls.on(r, "isNegative"))) bad++;
        }
        int[] a = new int[stars.size()];
        for (int i = 0; i < a.length; i++) a[i] = stars.get(i);
        // Reviews.countByStars считает утренние отзывы, свою оценку прибавляем к её строке
        int[] histogram = new int[5];
        for (int s = 1; s <= 5; s++) histogram[s - 1] = calls.asInt(calls.call("Reviews.countByStars", id, s));
        if (mine[id] != null) histogram[mine[id].stars - 1]++;
        int best = calls.asInt(calls.call("Reviews.bestRestaurant"));
        return map(
                "id", id,
                "count", calls.on(restaurants[id], "reviewsCount", (Object) reviews),
                "average", calls.call("Reviews.averageRating", reviews, id),
                "median", calls.call("Reviews.medianRatingFast", a),
                "positive", calls.call("Reviews.countPositive", reviews, id),
                "negative", bad,
                "histogram", histogram,
                "best", best == -1 ? "" : restaurants[best].name,
                "bestDish", calls.call("Reviews.cheapestDishInBestRestaurant"));
    }

    // ---------- Медленно и быстро ----------

    private Object lab(String pair, int n) {
        if (n < 100 || n > 20000) throw new IllegalArgumentException("n — от 100 до 20000");
        String[] names;
        switch (pair) {
            case "cart": names = new String[]{"Cart.distinctCount", "Cart.distinctCountFast"}; break;
            case "delivery": names = new String[]{"Delivery.maxDistance", "Delivery.maxDistanceFast"}; break;
            case "couriers": names = new String[]{"Couriers.minLoadGap", "Couriers.minLoadGapFast"}; break;
            case "reviews": names = new String[]{"Reviews.medianRating", "Reviews.medianRatingFast"}; break;
            case "analytics": names = new String[]{"Analytics.repeatClientsSlow", "Analytics.repeatClients"}; break;
            default: throw new IllegalArgumentException("Нет такой пары: " + pair);
        }
        for (int i = 0; i < 4; i++) {
            measure(names, pair, 3000);     // прогрев: первые запуски в Java всегда медленнее
        }
        calls.takeLog();
        List<Object> rows = new ArrayList<>();
        for (int part = 1; part <= 4; part++) {
            if (part < 4) {
                rows.add(measure(names, pair, n * part / 4));
                calls.takeLog();
            } else {
                rows.add(measure(names, pair, n));
            }
        }
        return map("slow", names[0], "fast", names[1], "rows", rows);
    }

    private Map<String, Object> measure(String[] names, String pair, int n) {
        Object[] args;
        if (pair.equals("delivery")) {
            args = new Object[]{BigData.randomArray(n, 0, 100000, 1), BigData.randomArray(n, 0, 100000, 2)};
        } else if (pair.equals("reviews")) {
            args = new Object[]{BigData.randomArray(n, 1, 6, 1)};
        } else if (pair.equals("couriers")) {
            args = new Object[]{BigData.randomArray(n, 0, 1000000000, 1)};
        } else {
            args = new Object[]{BigData.randomArray(n, 0, n, 1)};
        }
        long t0 = System.nanoTime();
        Object slow = calls.call(names[0], args);
        long t1 = System.nanoTime();
        Object fast = calls.call(names[1], args);
        long t2 = System.nanoTime();
        return map("n", n, "slow", (t1 - t0) / 1e6, "fast", (t2 - t1) / 1e6, "same", slow.equals(fast),
                "answer", SimCalls.describe(fast), "slowAnswer", SimCalls.describe(slow));
    }

    // ---------- Все функции ----------

    private List<String> ids() {
        List<String> ids = new ArrayList<>();
        for (Executable e : calls.all()) ids.add(SimCalls.id(e));
        return ids;
    }

    private Object functions() {
        List<Object> list = new ArrayList<>();
        for (Executable e : calls.all()) {
            String id = SimCalls.id(e);
            SimSource.Found f = source.find(id);
            list.add(map("id", id, "cls", e.getDeclaringClass().getSimpleName(), "author", calls.author(e), "line", f.line,
                    "inner", source.inner(id, f.body, ids())));
        }
        list.sort(Comparator.comparingInt(o -> (Integer) ((Map<?, ?>) o).get("line")));
        return map("functions", list);
    }

    private Object info(String id) {
        Executable e = calls.byId(id);
        SimSource.Found f = source.find(id);
        List<Object> fields = new ArrayList<>();
        if (e instanceof Method && !Modifier.isStatic(e.getModifiers())) {
            String type = e.getDeclaringClass().getSimpleName();
            fields.add(map("name", "объект", "type", type, "hint", hint(type), "value", sample(type, "", id)));
        }
        Class<?>[] types = e.getParameterTypes();
        for (int i = 0; i < types.length; i++) {
            String type = types[i].getSimpleName();
            String name = i < f.params.size() ? f.params.get(i) : "аргумент " + (i + 1);
            fields.add(map("name", name, "type", type, "hint", hint(type), "value", sample(type, name, id)));
        }
        return map("id", id, "author", calls.author(e), "file", e.getDeclaringClass().getSimpleName() + ".java", "line", f.line,
                "code", f.code, "inner", source.inner(id, f.body, ids()), "fields", fields,
                "returns", e instanceof Method ? ((Method) e).getReturnType().getSimpleName() : e.getDeclaringClass().getSimpleName());
    }

    private Object runFunction(Map<String, String> p) {
        Executable e = calls.byId(p.get("id"));
        int shift = 0;
        Object target = null;
        if (e instanceof Method && !Modifier.isStatic(e.getModifiers())) {
            target = value(e.getDeclaringClass(), p.getOrDefault("a0", ""));
            if (target == null) throw new IllegalArgumentException("У null нельзя вызвать метод: нужен объект");
            shift = 1;
        }
        Class<?>[] types = e.getParameterTypes();
        Object[] args = new Object[types.length];
        for (int i = 0; i < args.length; i++) {
            args[i] = value(types[i], p.getOrDefault("a" + (i + shift), ""));
        }
        calls.invoke(e, target, args);
        return null;
    }

    private static String hint(String type) {
        switch (type) {
            case "int": case "long": return "целое число";
            case "double": return "число";
            case "boolean": return "true или false";
            case "String": return "текст; слово null — пустая ссылка";
            case "int[]": return "числа через запятую";
            case "String[]": return "по одной строке; null — пустая ссылка";
            case "Point": return "x, y от 0 до 10";
            case "Point[]": return "точки: x,y; x,y";
            case "Restaurant": return "номер ресторана, 0–4";
            case "WorkingHours": return "номер ресторана, 0–4";
            case "Dish": return "номер блюда, 0–18";
            case "Courier": return "номер курьера, с 0";
            case "Promocode": return "промокод";
            case "CartItem": case "CartItem[]": case "ShoppingCart": case "Order": return "номера блюд через запятую";
            case "Review": return "номер отзыва, с 0";
            case "OrderRecord": return "номер заказа, с 0";
            default: return "все, кто сейчас в симуляторе";
        }
    }

    private static String sample(String type, String name, String id) {
        if (type.equals("String")) {
            if (id.startsWith("Delivery.parsePoint")) return "7, 8";
            if (id.startsWith("Cart.parseCart")) return "8, 10, 10, 11";
            if (id.startsWith("Analytics.parseOrder")) return "21;132500;5;2";
            if (id.startsWith("Couriers.parseCourier")) return "Тимур;5;5;4";
            if (id.startsWith("Menu.parsePrice")) return "310,00 ₽";
            if (id.startsWith("Reviews.parseReview")) return "2;5";
            if (id.startsWith("Time.parseTime")) return "21:30";
            if (id.startsWith("Time.parseHours")) return "10:00-02:00";
            if (id.startsWith("Promo")) return "WELCOME10";
            if (id.startsWith("Restaurant")) return "Блинная";
            return name.equals("name") && id.startsWith("Courier") ? "Гульнара" : "Борщ";
        }
        if (type.equals("String[]")) {
            if (id.startsWith("Delivery")) return "7,8\n0,0\nx,1";
            if (id.startsWith("Cart.bestCart")) return "0, 3\n8, 9\nx";
            if (id.startsWith("Cart")) return "Борщ\nМаргарита";
            if (id.startsWith("Analytics")) return "21;132500;5;2\n25;100;1;1";
            if (id.startsWith("Couriers")) return "Тимур;5;5;4\nОля;x;9;2";
            if (id.startsWith("Menu")) return "Борщ;310,00 ₽\nМорс;90,00 ₽";
            if (id.startsWith("Reviews")) return "2;5\n2;3\n2;7";
            return "10:00-22:00\n20:00-02:00\n25:00-10:00";
        }
        switch (type) {
            case "int[]":
                if (name.equals("order")) return "2, 0, 1";
                if (name.equals("xs")) return "4, 1, 5, 2";
                if (name.equals("ys")) return "1, 3, 5, 0";
                if (id.contains("Hour") || id.contains("Minute")) return "19, 12, 19, 21";
                if (id.startsWith("Reviews")) return "5, 1, 4, 4";
                return "8, 10, 10, 11";
            case "Point": return name.equals("from") || name.equals("restaurant") ? "5, 6" : "7, 8";
            case "Point[]": return "2,3; 8,1; 5,6";
            case "boolean": return "false";
            case "Restaurant": case "WorkingHours": return "2";
            case "Dish": return name.equals("other") ? "2" : "8";
            case "Courier": return name.equals("other") ? "1" : "2";
            case "Review": case "OrderRecord": return "0";
            case "Promocode": return "WELCOME10";
            case "CartItem": return "10";
            case "CartItem[]": case "ShoppingCart": case "Order": return "8, 10, 10, 11";
            case "int": break;
            default: return "";
        }
        String n = name.toLowerCase();
        if (n.contains("minute") || n.equals("now") || n.equals("time")) return n.startsWith("shift") ? "30" : n.startsWith("cook") ? "15" : "1290";
        if (n.contains("open")) return "600";
        if (n.contains("close")) return "1320";
        if (n.contains("total") || n.equals("cost") || n.equals("price") || n.equals("kopecks")) return "134000";
        if (n.contains("restaurant") || n.equals("id")) return "2";
        if (n.startsWith("min")) return "20000";
        if (n.equals("max")) return "35000";
        if (n.equals("amount")) return "5000";
        if (n.equals("percent") || n.equals("value")) return "10";
        if (n.equals("stars") || n.equals("distance") || n.equals("y2")) return "5";
        if (n.equals("x") || n.equals("x2")) return "7";
        if (n.equals("y")) return "8";
        if (n.equals("hour")) return "21";
        if (n.equals("dishindex")) return "10";
        if (n.equals("type") || n.equals("startx") || n.equals("starty")) return "0";
        return "3";
    }

    /** Превратить то, что ввели в поле, в значение нужного типа. */
    private Object value(Class<?> type, String text) {
        String t = text.replace("\r", "");
        if (!type.isPrimitive() && t.trim().equals("null")) return null;
        String name = type.getSimpleName();
        switch (name) {
            case "int": return Integer.parseInt(t.trim());
            case "long": return Long.parseLong(t.trim());
            case "double": return Double.parseDouble(t.trim());
            case "boolean": return t.trim().equals("true");
            case "String": return t;
            case "int[]": return numbers(t);
            case "String[]":
                if (t.isEmpty()) return new String[0];
                String[] lines = t.split("\n", -1);
                for (int i = 0; i < lines.length; i++) if (lines[i].equals("null")) lines[i] = null;
                return lines;
            case "Point": {
                int[] a = numbers(t);
                if (a.length != 2) throw new IllegalArgumentException("Точка — это два числа через запятую");
                return calls.create("Point", a[0], a[1]);
            }
            case "Point[]": {
                List<Point> list = new ArrayList<>();
                for (String s : t.split(";")) if (!s.trim().isEmpty()) list.add((Point) value(Point.class, s));
                return list.toArray(new Point[0]);
            }
            case "Restaurant": return pick(restaurants, t);
            case "WorkingHours": return pick(hours, t);
            case "Dish": return pick(dishes, t);
            case "Courier": return pick(couriers, t);
            case "Review": return pick(reviews, t);
            case "OrderRecord": return pick(orders, t);
            case "Promocode": return calls.call("Promocode.find", t.trim());
            case "CartItem": return calls.create("CartItem", numbers(t)[0], 1);
            case "CartItem[]": return calls.call("Cart.toItems", (Object) numbers(t));
            case "ShoppingCart": return calls.create("ShoppingCart", owner(t), value(CartItem[].class, t));
            case "Order": return calls.create("Order", owner(t), value(CartItem[].class, t), client, now);
            case "Restaurant[]": return restaurants;
            case "WorkingHours[]": return hours;
            case "Dish[]": return dishes;
            case "Courier[]": return couriers;
            case "Review[]": return reviews;
            case "OrderRecord[]": return orders;
            default: throw new IllegalArgumentException("Не знаю, как ввести " + name);
        }
    }

    private Restaurant owner(String cartText) {
        int[] a = numbers(cartText);
        return restaurants[a.length == 0 || a[0] < 0 || a[0] >= dishes.length ? selected : dishes[a[0]].restaurantId];
    }

    private static Object pick(Object[] all, String text) {
        int i = Integer.parseInt(text.trim());
        if (i < 0 || i >= all.length) throw new IllegalArgumentException("Номер от 0 до " + (all.length - 1));
        return all[i];
    }

    private static int[] numbers(String text) {
        if (text.trim().isEmpty()) return new int[0];
        String[] parts = text.split(",");
        int[] a = new int[parts.length];
        for (int i = 0; i < a.length; i++) a[i] = Integer.parseInt(parts[i].trim());
        return a;
    }

    // ==================== JSON ====================

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], pairs[i + 1]);
        return m;
    }

    private static String json(Object v) {
        if (v == null) return "null";
        if (v instanceof Number || v instanceof Boolean) return v.toString();
        if (v instanceof Map) {
            StringBuilder sb = new StringBuilder("{");
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
                sb.append(sb.length() > 1 ? "," : "").append(json(e.getKey())).append(':').append(json(e.getValue()));
            }
            return sb.append('}').toString();
        }
        if (v instanceof Collection || v.getClass().isArray()) {
            StringBuilder sb = new StringBuilder("[");
            int n = v instanceof Collection ? ((Collection<?>) v).size() : Array.getLength(v);
            Iterator<?> it = v instanceof Collection ? ((Collection<?>) v).iterator() : null;
            for (int i = 0; i < n; i++) {
                sb.append(i > 0 ? "," : "").append(json(it != null ? it.next() : Array.get(v, i)));
            }
            return sb.append(']').toString();
        }
        StringBuilder sb = new StringBuilder("\"");
        for (char ch : v.toString().toCharArray()) {
            if (ch == '"' || ch == '\\') sb.append('\\').append(ch);
            else if (ch < 32) sb.append(String.format("\\u%04x", (int) ch));
            else sb.append(ch);
        }
        return sb.append('"').toString();
    }
}
