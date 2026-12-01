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
            return max;
        }
    }
}
