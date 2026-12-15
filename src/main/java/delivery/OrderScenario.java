package src.main.java.delivery;

/**
 * Один заказ от начала до конца — таким, каким должен быть код,
 * когда в сервисе появятся все нужные классы.
 */
public class OrderScenario {
    public static void main(String[] args) {
        int now = 1290;                    // 21:30 — минут от полуночи
        Point client = new Point(7, 8);
        int clientId = 5;                  // номер клиента для записи заказа

        // 1. Клиент открывает «Пиццу Паоло» и видит, открыта ли она.
        Restaurant pizza = Restaurant.loadAll()[2];
        boolean open = pizza.isOpen(now);
        System.out.println("Ресторан: " + pizza.getName() + ", " + (open ? "открыт" : "закрыт"));
        Review[] reviews = Reviews.loadReviews();
        System.out.println("Рейтинг: " + pizza.rating(reviews) + ", отзывов: " + pizza.reviewsCount(reviews));
        if (!open) {
            System.out.println("Ресторан закрыт, заказ не оформить");
            return;
        }

        // 2. В корзину: Маргарита, 2 Тирамису, Лимонад. Клиент видит, что в корзине.
        //    ? Какой класс хранит корзину и что он получает при создании?
        //    ? Каким методом положить блюдо: что передаём — номер блюда или объект Dish, и
        //      количество?
        //    ? Тирамису положили ещё раз — появится вторая позиция или станет 3 шт.?
        ShoppingCart cart = new ShoppingCart(pizza);
        cart.add(8, 1);
        cart.add(10, 2);
        cart.add(11, 1);
        cart.print();

        // 3. Сумма корзины и минимальный заказ ресторана.
        //    ? Каким методом получить сумму корзины?
        //    ? Какой класс хранит минимальный заказ и какой класс сравнивает с ним сумму?
        //    ? Минимальный заказ не набран — что происходит: только сообщение или заказ
        //      нельзя оформить?
        int cartTotal = cart.total();
        System.out.println("Минимальный заказ " + Menu.formatPrice(pizza.getMinOrder())
                + " набран: " + cart.isMinOrderReached());
        if (!cart.isMinOrderReached()) {
            System.out.println("Заказ нельзя оформить");
            return;
        }

        // 4. Промокод WELCOME10.
        //    ? Промокод в коде — объект (код, вид скидки, размер, минимальная сумма) или
        //      просто строка?
        //    ? Какой класс применяет промокод? Метод возвращает скидку или новую сумму?
        //    ? Промокод не подходит (PIZZA300 действует от 1 500 ₽) — что будет?
        Promocode promo = Promocode.find("WELCOME10");
        int discount = 0;
        if (promo != null && promo.appliesTo(cartTotal)) {
            discount = promo.discountFor(cartTotal);
        }
        System.out.println("Промокод WELCOME10, скидка: " + Menu.formatPrice(discount));
        Promocode pizza300 = Promocode.find("PIZZA300");
        System.out.println("PIZZA300 подходит: " + pizza300.appliesTo(cartTotal));

        // 5. Доставка до клиента.
        //    ? Какой класс отвечает за цену доставки?
        //    ? Что ему нужно знать: откуда, куда, который час, сумму заказа?
        //    ? Бесплатно от 1 500 ₽ — от суммы до скидки или после?
        // Пункт 5: когда появится Delivery.cost(from, to, minute, total), заменить этот блок одной строкой.
        int delivery = 0;
        if (cartTotal < 150000) {
            delivery = Delivery.nightPrice(Delivery.deliveryCost(pizza.getLocation(), client), now);
        }
        if (delivery == -1) {
            System.out.println("Дальше 10 км, не доставляем");
            return;
        }
        System.out.println("Доставка: " + Menu.formatPrice(delivery));

        // 6. Курьер.
        //    ? Какой класс хранит всех курьеров и каким методом найти ближайшего свободного
        //      к ресторану?
        //    ? Как отметить, что курьер взял заказ, — что у него меняется?
        //    ? Свободных курьеров нет — что вернёт метод и что будет с заказом?
        Courier[] couriers = Couriers.loadCouriers();
        Courier courier = Couriers.nearestFree(couriers, pizza.getLocation());
        if (courier == null) {
            System.out.println("Свободных курьеров нет, заказ ждёт");
            return;
        }
        courier.takeOrder();
        System.out.println("Курьер: " + courier.name + ", заказов за день: " + courier.currentOrders);

        // 7. Заказ целиком: итого, время, чек.
        //    ? Есть ли объект «заказ», который хранит корзину, промокод, доставку, курьера?
        //    ? Какой класс отвечает за «Итого», время готовки (самое долгое блюдо), дорогу
        //      и время прибытия?
        // Пункт 7: когда класс Order будет готов, считать итого и время прибытия через него.
        int total = cartTotal - discount + delivery;
        int arrival = now + cart.cookTime() + pizza.getLocation().distanceTo(client) * 4;
        System.out.println("Итого: " + Menu.formatPrice(total));
        System.out.println("Привезут в " + Time.formatTime(arrival));

        // 8. Сервис сохраняет каждый заказ, чтобы потом считать выручку и часы пик:
        //    new OrderRecord(час, сумма, номер клиента, номер ресторана).
        //    ? Какую сумму записать — до скидки, со скидкой или вместе с доставкой?
        //    ? Откуда взять номер клиента?
        //    ? Какой класс создаёт OrderRecord?
        OrderRecord record = new OrderRecord(now / 60, total, clientId, pizza.getId());
        OrderRecord[] orders = Analytics.addOrder(Analytics.loadOrders(), record);
        System.out.println("Заказов за день: " + orders.length + ", выручка пиццерии: "
                + Menu.formatPrice(Analytics.revenueByRestaurant(orders, pizza.getId())));

        System.out.println("--- Проверка сценария ---");
        Check.eq("сумма корзины", cartTotal, 134000);
        Check.eq("скидка WELCOME10", discount, 13400);
        Check.eq("доставка", delivery, 11900);
        Check.eq("курьер", courier.name, "Тимур");
        Check.eq("итого без промокода", cartTotal + delivery, 145900);
        Check.eq("итого", total, 132500);
        Check.eq("прибытие", Time.formatTime(arrival), "22:03");
        Check.eq("запись: час", record.hour, 21);
        Check.eq("запись: ресторан", record.restaurantId, 2);
        Check.eq("запись: вечерний", record.isEvening(), true);
        Check.eq("запись: крупный", record.isBig(), true);
        Check.eq("выручка пиццерии", Analytics.revenueByRestaurant(orders, 2), 671500);
    }
}