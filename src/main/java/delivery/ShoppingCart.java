package src.main.java.delivery;

import java.util.Arrays;

public class ShoppingCart {
    Restaurant rest;
    CartItem[] items;

    public ShoppingCart(Restaurant rest, CartItem[] items){
        boolean flag = false;
        int[] dish = new int[items.length];
        for (int i = 0; i < items.length; i++){
            if (rest.name == items[i].restaurantName()){
                flag = true;
                dish[i] = 1;
            }
            else{
                flag = false;
                dish[i] = 0;
            }
        }
        CartItem[] newItems = new CartItem[Arrays.stream(dish).sum()];
        int k = 0;
        for (int i = 0; i < dish.length; i++){
            if (dish[i] == 1){
                newItems[k] = items[i];
                k ++;
            }
        }

        if (flag){
            this.rest = rest;
            this.items = items;
        }
        
    }

    

}
