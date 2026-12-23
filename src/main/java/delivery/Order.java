package src.main.java.delivery;

/**
 * Заказ: связывает модули всех групп. Общая часть проекта — написана преподавателем.
 * Каждый метод опирается на функции из модулей студентов.
 */
public class Order {
    Restaurant restaurant;
    CartItem[] items;
    Point client;
    int time;              // минуты от полуночи, когда сделан заказ
    Promocode promocode;   // null — без промокода
    Courier courier;       // null — курьер ещё не назначен

    public Order(Restaurant restaurant, CartItem[] items, Point client, int time) {
        if (restaurant == null) {
            throw new IllegalArgumentException("Не выбран ресторан");
        }
        if (items == null || items.length == 0) {
            throw new IllegalArgumentException("Корзина пуста");
        }
        if (client == null) {
            throw new IllegalArgumentException("Не указан адрес клиента");
        }
        if (time < 0 || time >= 1440) {
            throw new IllegalArgumentException("Время не от 0 до 1439: " + time);
        }
        this.restaurant = restaurant;
        this.items = items;
        this.client = client;
        this.time = time;
    }

    /** Сумма корзины без скидки и доставки. */
    public int cartTotal() {
        return Cart.cartTotal(items);
    }

    /** Время готовки — самое долгое блюдо в заказе. */
    public int cookTime() {
        int max = 0;
        for (CartItem item : items) {
            int minutes = DeliveryData.dishCookMinutes[item.dishIndex];
            if (minutes > max) {
                max = minutes;
            }
        }
        return max;
    }

    /** Набрана ли минимальная сумма ресторана. */
    public boolean isMinOrderReached() {
        return cartTotal() >= restaurant.getMinOrder();
    }

    public void setPromo(Promocode promocode) {
        this.promocode = promocode;
    }

    /** Скидка по промокоду от суммы корзины; без промокода — 0. */
    public int discount() {
        if (promocode == null) {
            return 0;
        }
        return promocode.discountFor(cartTotal());
    }

    /** Доставка от ресторана до клиента: ночью дороже, от 1500 ₽ (до скидки) бесплатно, дальше 10 км — -1. */
    public int deliveryCost() {
        return Delivery.cost(restaurant.getLocation(), client, time, cartTotal());
    }

    /** Итого: корзина − скидка + доставка. Дальше 10 км — -1, такой заказ не оформить. */
    public int total() {
        int delivery = deliveryCost();
        if (delivery == -1) {
            return -1;
        }
        return cartTotal() - discount() + delivery;
    }

    /** Время прибытия: заказ + готовка + дорога (4 минуты на 1 км). */
    public String eta() {
        int travel = restaurant.getLocation().distanceTo(client) * 4;
        return Time.formatTime(time + cookTime() + travel);
    }

    public void setCourier(Courier courier) {
        this.courier = courier;
    }

    /** Назначить ближайшего к ресторану свободного курьера; свободных нет — false. */
    public boolean assignCourier(Courier[] couriers) {
        Courier found = Couriers.nearestFree(couriers, restaurant.getLocation());
        if (found == null) {
            return false;
        }
        found.takeOrder();
        courier = found;
        return true;
    }

    /** Запись для аналитики: час, итоговая сумма, клиент, ресторан. */
    public OrderRecord toRecord(int clientId) {
        return new OrderRecord(time / 60, total(), clientId, restaurant.getId());
    }

    public static void main(String[] args) {
        System.out.println("--- Order ---");
        Restaurant pizza = Restaurant.loadAll()[2];
        Point client = new Point(7, 8);
        CartItem[] items = Cart.toItems(new int[]{8, 10, 10, 11});
        Order order = new Order(pizza, items, client, 1290);
        Check.eq("cartTotal()", order.cartTotal(), 134000);
        Check.eq("cookTime()", order.cookTime(), 17);
        Check.eq("isMinOrderReached()", order.isMinOrderReached(), true);
        Check.eq("без промокода: discount()", order.discount(), 0);
        Check.eq("без промокода: total()", order.total(), 145900);
        order.setPromo(Promocode.find("WELCOME10"));
        Check.eq("discount()", order.discount(), 13400);
        Check.eq("deliveryCost()", order.deliveryCost(), 11900);
        Check.eq("total()", order.total(), 132500);
        Check.eq("eta()", order.eta(), "22:03");
        OrderRecord r = order.toRecord(5);
        Check.eq("запись: час", r.hour, 21);
        Check.eq("запись: сумма", r.total, 132500);
        Check.eq("запись: ресторан", r.restaurantId, 2);
        Check.eq("запись: isEvening()", r.isEvening(), true);
        Courier[] team = Couriers.loadCouriers();
        Check.eq("assignCourier(team)", order.assignCourier(team), true);
        Check.eq("курьер занят", order.courier.busy, true);
        items[1].add(1);
        Check.eq("ещё Тирамису: deliveryCost()", order.deliveryCost(), 0);
        Check.eq("ещё Тирамису: total()", order.total(), 149400);
        Order late = new Order(pizza, Cart.toItems(new int[]{9, 9, 9}), client, 1400);
        late.setPromo(Promocode.find("PIZZA300"));
        Check.eq("3 Пепперони, PIZZA300: total()", late.total(), 156000);
        Check.eq("в 23:20: eta()", late.eta(), "23:53");
        Order far = new Order(Restaurant.loadAll()[0], Cart.toItems(new int[]{0}), new Point(10, 10), 720);
        Check.eq("дальше 10 км: total()", far.total(), -1);
        Check.fails("пустая корзина", () -> new Order(pizza, new CartItem[0], client, 1290));
        Check.fails("время 1440", () -> new Order(pizza, items, client, 1440));
        Check.fails("без ресторана", () -> new Order(null, items, client, 1290));
    }
}
