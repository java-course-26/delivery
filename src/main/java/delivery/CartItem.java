package src.main.java.delivery;

public class CartItem {
    int dishIndex;
    int quantity;
    Dish dish;

    public CartItem(int dishIndex, int quantity){
        if (dishIndex < 0 || dishIndex >= DeliveryData.dishNames.length) {
            throw new IllegalArgumentException("Блюда с таким номером нет в меню: " + dishIndex);
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("Количество не может быть меньше 1, передано:  " + quantity);
        }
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
        if (count < 1) {
            throw new IllegalArgumentException("Добавляемое количество не может быть меньше 1, передано: " + count);
        }
        this.quantity += count;
    }
}
