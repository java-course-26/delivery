package src.main.java.delivery;

public class CartItem {
    int dishIndex;
    int quantity;
    Dish dish;

    public CartItem(int dishIndex, int quantity){
        this.dishIndex = dishIndex;
        this.quantity = quantity;
        this.dish = new Dish(
                DeliveryData.dishNames[dishIndex],
                DeliveryData.dishPrices[dishIndex],
                DeliveryData.dishRestaurant[dishIndex],
                DeliveryData.dishCategory[dishIndex],
                DeliveryData.dishCookMinutes[dishIndex]);
    }
    public int total(){
        return this.dish.price * quantity;
    }
    public String name(){
        return this.dish.name;
    }
    public int time(){
        return dish.cookMinutes * quantity;
    }

    public void add(int count){
        this.quantity += count;
    }
}
