package src.main.java.delivery;

public class Order {
    Restaurant restaurant;
    CartItem[] items;
    Point client;
    int time;
    Promocode promocode;
    Courier courier;
    public Order(Restaurant restaurant, CartItem[] items, Point client, int time){
        this.restaurant= restaurant;
        this.items=items;
        this.client=client;
        this.time=time;
    }
    public int cartTotal(){
        int sum =0;
        for (int i=0; i< items.length;i++ ){
            sum+=items[i].total();
        }
        return sum;
    }
    public int cookTime(){
        int max=0;
        for (int i =0;i<items.length;i++){
            if (max<DeliveryData.dishCookMinutes[items[i].dishIndex]){
                max=DeliveryData.dishCookMinutes[items[i].dishIndex];
            }
        }
        return max;
    }
    public OrderRecord toRecord(int clientId){
        OrderRecord narecordil = new OrderRecord(time,cartTotal(),0,0);
        //не нашел чтобы в классе до этого где то было присвоение айди клиента?
        for (int i=0;i<DeliveryData.restaurantNames.length;i++){
            if (restaurant.equals(DeliveryData.restaurantNames[i])){
                narecordil.restaurantId = i;
            }
        }
        return narecordil;

    }



    /*public static void main(String[] args) {
        Restaurant pizza = Restaurant.loadAll()[2];
        Point client = new Point(7, 8);
        CartItem[] items = Cart.toItems(new int[]{8, 10, 10, 11});
        Order order = new Order(pizza, items, client, 1290);
        Check.eq("cartTotal()", order.cartTotal(), 134000);
        Check.eq("cookTime()", order.cookTime(), 17);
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
        items[1].add(1);
        Check.eq("ещё Тирамису: deliveryCost()", order.deliveryCost(), 0);
        Check.eq("ещё Тирамису: total()", order.total(), 149400);
        Order late = new Order(pizza, Cart.toItems(new int[]{9, 9, 9}), client, 1400);
        late.setPromo(Promocode.find("PIZZA300"));
        Check.eq("3 Пепперони, PIZZA300: total()", late.total(), 156000);
        Check.eq("в 23:20: eta()", late.eta(), "23:53");
    }*/

}
