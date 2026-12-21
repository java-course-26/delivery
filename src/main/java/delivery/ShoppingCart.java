package src.main.java.delivery;

public class ShoppingCart {
    Restaurant rest;
    CartItem[] items;

    public ShoppingCart(Restaurant rest){
        this.rest = rest;
        this.items = new CartItem[0];
    }

    public ShoppingCart(Restaurant rest, CartItem[] items){
        this.rest = rest;
        this.items = new CartItem[0];
        for (int i = 0; i < items.length; i++){
            add(items[i].dishIndex, items[i].quantity);
        }
    }

    public boolean add(int dishIndex, int count){
        if (count < 1){
            throw  new IllegalArgumentException("Количество должно быть не меньше 1: " + count);
        }

        if (DeliveryData.dishRestaurant[dishIndex] != rest.getId()) {
            return false;
        }
        for (int i = 0; i < items.length; i++){
            if (items[i].dishIndex == dishIndex){
                items[i].add(count);
                return true;
            }
        }
        CartItem[] newItems = new CartItem[items.length + 1];
        for (int i = 0; i < items.length; i++){
            newItems[i] = items[i];
        }
        newItems[items.length] = new CartItem(dishIndex, count);
        this.items = newItems;
        return true;
    }

    public int total(){
        return Cart.cartTotal(items);
    }

    public boolean isMinOrderReached(){
        return total() >= rest.getMinOrder();
    }

    public int cookTime(){
        int maxTime = 0;
        for (int i = 0; i < items.length; i++){
            if (items[i].time() > maxTime) {
                maxTime = items[i].time();
            }
        }
        return maxTime;
    }

    public void print(){
        for (int i = 0; i< items.length; i++){
            int index = items[i].dishIndex;
            int quantity = items[i].quantity;
            int price = items[i].total();
            System.out.println(items[i].name()+ " x " + quantity + " = " + Menu.formatPrice(price));
        }
        System.out.println("Сумма: " + Menu.formatPrice(total()));
    }

}
