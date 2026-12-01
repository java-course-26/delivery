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
        return DeliveryData.dishPrices[dishIndex] * quantity;
    }
    public String name(){
        return DeliveryData.dishNames[dishIndex];
    }
    public int time() {return DeliveryData.dishCookMinutes[dishIndex] * quantity;}

    public int restaurantId(){
        return DeliveryData.dishRestaurant[dishIndex];
    } 

    public void add(int count){
        this.quantity += count;
    }
}
