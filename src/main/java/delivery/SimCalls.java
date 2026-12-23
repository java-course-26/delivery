package src.main.java.delivery;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.*;
import java.util.*;

/**
 * Часть симулятора: вызывает методы модулей и записывает каждый вызов в ленту —
 * кто автор, какие были аргументы, что метод вернул, напечатал или какое исключение бросил.
 */
class SimCalls {

    /** Метод бросил исключение. */
    static class Failed extends RuntimeException {
        final Throwable error;

        Failed(Throwable error) {
            super(error.getMessage(), error);
            this.error = error;
        }
    }

    /** Классы проекта, методы которых показывает симулятор. */
    static final Class<?>[] CLASSES = {
        Menu.class, Dish.class, Cart.class, CartItem.class, ShoppingCart.class,
        Promo.class, Promocode.class, Delivery.class, Point.class,
        Time.class, WorkingHours.class, Restaurant.class,
        Couriers.class, Courier.class, Route.class,
        Reviews.class, Review.class, Analytics.class, OrderRecord.class, Order.class
    };

    private final Map<String, Class<?>> classes = new LinkedHashMap<>();
    private final Map<String, String> authors;
    private List<Map<String, Object>> log = new ArrayList<>();
    final Set<String> used = new LinkedHashSet<>();

    SimCalls(Map<String, String> authors) {
        this.authors = authors;
        for (Class<?> c : CLASSES) {
            classes.put(c.getSimpleName(), c);
        }
    }

    /** Забрать накопленные вызовы и начать новую группу. */
    List<Map<String, Object>> takeLog() {
        List<Map<String, Object>> result = log;
        log = new ArrayList<>();
        return result;
    }

    // ---------- Отметки о вложенных вызовах, их расставляет SimTrace ----------

    /** Отметки: hit[i] = true, если сработала функция ids[i]. */
    static boolean[] hit = new boolean[1000];
    /** Номера функций; null — отметок нет, проект запущен как обычно. */
    static String[] ids;

    static void clear() {
        Arrays.fill(hit, false);
    }

    /** Что сработало с последнего clear(), кроме самой вызванной функции. */
    static List<String> inside(String called) {
        List<String> result = new ArrayList<>();
        for (int i = 0; ids != null && i < ids.length; i++) {
            if (hit[i] && !ids[i].equals(called)) result.add(ids[i]);
        }
        return result;
    }

    /** Последняя вызванная функция. */
    String lastId() {
        return log.isEmpty() ? "" : (String) log.get(log.size() - 1).get("id");
    }

    /** Статический метод: call("Cart.cartTotal", cart). */
    Object call(String name, Object... args) {
        return invoke(find(name, args), null, args);
    }

    /** Метод объекта: on(courier, "takeOrder"). */
    Object on(Object target, String method, Object... args) {
        return invoke(find(target.getClass().getSimpleName() + "." + method, args), target, args);
    }

    /** Конструктор: create("Point", 7, 8). */
    Object create(String className, Object... args) {
        return invoke(find(className + ".new", args), null, args);
    }

    int asInt(Object value) {
        return ((Number) value).intValue();
    }

    boolean asBool(Object value) {
        return (Boolean) value;
    }

    // ---------- Поиск метода ----------

    /** Все методы и конструкторы классов проекта, кроме main и служебных. */
    List<Executable> all() {
        List<Executable> result = new ArrayList<>();
        for (Class<?> c : CLASSES) {
            result.addAll(Arrays.asList(c.getDeclaredConstructors()));
            result.addAll(Arrays.asList(c.getDeclaredMethods()));
        }
        result.removeIf(e -> e.isSynthetic() || e.getName().equals("main") || isDefaultConstructor(e));
        return result;
    }

    /** У классов вроде Cart свой конструктор не написан — его добавляет сама Java. */
    private static boolean isDefaultConstructor(Executable e) {
        return e instanceof Constructor && e.getParameterCount() == 0;
    }

    Executable byId(String id) {
        for (Executable e : all()) {
            if (id(e).equals(id)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Такой функции в проекте нет: " + id);
    }

    static String id(Executable e) {
        StringBuilder sb = new StringBuilder(e.getDeclaringClass().getSimpleName()).append('.');
        sb.append(e instanceof Constructor ? "new" : e.getName()).append('(');
        Class<?>[] types = e.getParameterTypes();
        for (int i = 0; i < types.length; i++) {
            sb.append(i == 0 ? "" : ",").append(types[i].getSimpleName());
        }
        return sb.append(')').toString();
    }

    String author(Executable e) {
        return authors.getOrDefault(id(e), "Автор не указан");
    }

    private Executable find(String name, Object[] args) {
        int dot = name.indexOf('.');
        Class<?> c = classes.get(name.substring(0, dot));
        String method = name.substring(dot + 1);
        Executable[] list = method.equals("new") ? c.getDeclaredConstructors() : c.getDeclaredMethods();
        for (Executable e : list) {
            if ((method.equals("new") || e.getName().equals(method)) && fits(e.getParameterTypes(), args)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Такой функции в проекте нет: " + name);
    }

    private static boolean fits(Class<?>[] types, Object[] args) {
        if (types.length != args.length) {
            return false;
        }
        for (int i = 0; i < types.length; i++) {
            if (args[i] == null) {
                if (types[i].isPrimitive()) return false;
            } else if (!wrap(types[i]).isInstance(args[i])) {
                return false;
            }
        }
        return true;
    }

    private static Class<?> wrap(Class<?> t) {
        if (t == int.class) return Integer.class;
        if (t == long.class) return Long.class;
        if (t == double.class) return Double.class;
        if (t == boolean.class) return Boolean.class;
        return t;
    }

    // ---------- Вызов ----------

    Object invoke(Executable e, Object target, Object... args) {
        Map<String, Object> entry = new LinkedHashMap<>();
        String owner = target == null ? e.getDeclaringClass().getSimpleName() : describe(target);
        entry.put("id", id(e));
        entry.put("cls", e.getDeclaringClass().getSimpleName());
        entry.put("name", e instanceof Constructor ? "new" : e.getName());
        entry.put("author", author(e));
        entry.put("target", target == null ? "" : owner);
        List<String> argText = new ArrayList<>(), argShort = new ArrayList<>();
        for (Object a : args) {
            argText.add(describe(a));
            argShort.add(brief(a));
        }
        entry.put("args", String.join(", ", argText));
        entry.put("argsShort", String.join(", ", argShort));
        log.add(entry);
        used.add(id(e));

        PrintStream realOut = System.out;
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(console, true, "UTF-8"));
            e.setAccessible(true);
            clear();
            Object result = e instanceof Constructor
                    ? ((Constructor<?>) e).newInstance(args)
                    : ((Method) e).invoke(target, args);
            inside(entry, id(e));
            boolean isVoid = e instanceof Method && ((Method) e).getReturnType() == void.class;
            entry.put("result", isVoid ? "" : describe(result));
            entry.put("resultShort", isVoid ? "" : brief(result));
            entry.put("isVoid", isVoid);
            if (isVoid && target != null) {
                entry.put("after", describe(target));
            } else if (isVoid && args.length > 0 && args[0] != null) {
                entry.put("after", describe(args[0]));
            }
            return result;
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            inside(entry, id(e));
            entry.put("error", String.valueOf(cause.getMessage()));
            entry.put("errorType", cause.getClass().getSimpleName());
            entry.put("own", isOwn(cause));
            throw new Failed(cause);
        } catch (Exception ex) {
            throw new IllegalStateException("Не получилось вызвать " + id(e) + ": " + ex, ex);
        } finally {
            System.setOut(realOut);
            String printed = new String(console.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            if (!printed.isEmpty()) {
                entry.put("console", printed.length() > 4000 ? printed.substring(0, 4000) + "…" : printed);
            }
        }
    }

    /** Записать функции, которые сработали внутри этого вызова. */
    private void inside(Map<String, Object> entry, String called) {
        if (ids == null) return;
        List<String> inner = inside(called);
        entry.put("inner", inner);
        used.addAll(inner);
    }

    /** Такие исключения Java бросает сама, когда программа сломалась. */
    private static final Set<String> BROKEN = new HashSet<>(Arrays.asList(
            "NullPointerException", "ArrayIndexOutOfBoundsException", "StringIndexOutOfBoundsException",
            "IndexOutOfBoundsException", "ArithmeticException", "ClassCastException", "NegativeArraySizeException",
            "NumberFormatException", "ArrayStoreException", "StackOverflowError", "OutOfMemoryError"));

    /** true — исключение бросила проверка в коде проекта (throw new ...), false — неожиданная ошибка. */
    static boolean isOwn(Throwable t) {
        StackTraceElement[] trace = t.getStackTrace();
        return !BROKEN.contains(t.getClass().getSimpleName())
                && trace.length > 0 && trace[0].getClassName().startsWith(PACKAGE);
    }

    /** Строка проекта, на которой случилась ошибка: файл, номер строки, функция и её автор. */
    Map<String, Object> where(Throwable t, String calledId) {
        for (StackTraceElement line : t.getStackTrace()) {
            String cls = line.getClassName();
            if (!cls.startsWith(PACKAGE) || cls.startsWith(PACKAGE + "Sim")) continue;
            cls = cls.substring(PACKAGE.length());
            String start = cls + "." + (line.getMethodName().equals("<init>") ? "new" : line.getMethodName()) + "(";
            Executable found = null;
            for (Executable e : all()) {
                if (id(e).startsWith(start) && (found == null || id(e).equals(calledId))) found = e;
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("file", line.getFileName());
            result.put("line", line.getLineNumber());
            result.put("id", found == null ? "" : id(found));
            result.put("author", found == null ? "" : author(found));
            return result;
        }
        return null;
    }

    private static final String PACKAGE = SimCalls.class.getPackage().getName() + ".";

    // ---------- Как показать значение ----------

    /** Коротко, для ленты: длинные массивы — только тип и размер. */
    static String brief(Object v) {
        if (v != null && v.getClass().isArray()) {
            int n = Array.getLength(v);
            Class<?> part = v.getClass().getComponentType();
            boolean simple = part.isPrimitive() || part == Point.class || part == CartItem.class;
            if (n > (simple ? 8 : 0)) return part.getSimpleName() + "[" + n + "]";
        }
        if (v instanceof Courier) return ((Courier) v).name;
        return describe(v);
    }

    static String describe(Object v) {
        if (v == null) return "null";
        if (v instanceof String) return "\"" + v + "\"";
        if (v.getClass().isArray()) {
            int n = Array.getLength(v);
            StringBuilder sb = new StringBuilder("{");
            boolean objects = !v.getClass().getComponentType().isPrimitive() && !(v instanceof String[]);
            int max = objects ? 6 : 24;
            for (int i = 0; i < Math.min(n, max); i++) {
                sb.append(i == 0 ? "" : ", ").append(describe(Array.get(v, i)));
            }
            return sb.append(n > max ? ", … всего " + n + "}" : "}").toString();
        }
        if (v instanceof Point) return "(" + ((Point) v).x + ", " + ((Point) v).y + ")";
        if (v instanceof Dish) return ((Dish) v).name + " за " + ((Dish) v).price;
        if (v instanceof CartItem) return ((CartItem) v).dish.name + " × " + ((CartItem) v).quantity;
        if (v instanceof ShoppingCart) return "корзина" + describe(((ShoppingCart) v).items);
        if (v instanceof Restaurant) return ((Restaurant) v).name;
        if (v instanceof WorkingHours) return ((WorkingHours) v).open + "–" + ((WorkingHours) v).close;
        if (v instanceof Promocode) return ((Promocode) v).code;
        if (v instanceof Review) return ((Review) v).stars + "★ ресторану " + ((Review) v).restaurantId;
        if (v instanceof Order) return "заказ из «" + ((Order) v).restaurant.name + "»";
        if (v instanceof Courier) {
            Courier c = (Courier) v;
            return c.name + "[заказов " + c.currentOrders + ", busy=" + c.busy + "]";
        }
        if (v instanceof OrderRecord) {
            OrderRecord r = (OrderRecord) v;
            return "запись[" + r.hour + " ч, " + r.total + ", клиент " + r.clientId + ", ресторан " + r.restaurantId + "]";
        }
        return String.valueOf(v);
    }
}
