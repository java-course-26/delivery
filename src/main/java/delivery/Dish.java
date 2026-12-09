package src.main.java.delivery;




public class Dish {
    String name;
    int price;
    int restaurantId;
    int category;
    int cookMinutes;

public Dish(String name, int price, int restaurantId, int category, int cookMinutes){
    if(name.isEmpty() || name.equals(null)){
        throw new IllegalArgumentException("Incorrect Name!");
    }
    else if(price <= 0){
        throw new IllegalArgumentException("InCorrect Num!");
    }
    else if(restaurantId < 0){
        throw new IllegalArgumentException("InCorrect Id!");
    }
    else if(category < 0 || category > 3){
        throw new IllegalArgumentException("InCorrect Category!");
    }
    else if(cookMinutes <= 0){
        throw new IllegalArgumentException("InCorrect Time!");
    }
    this.name = name;
    this.price = price;
    this.restaurantId = restaurantId;
    this.category = category;
    this.cookMinutes = cookMinutes;
    

}

    
public boolean isCheaperThan(Dish other){
    return price < other.price;
    
}
public boolean isDrink(){
    if(category == 3){
        return true;
    }
    return false;
}
public void discount(int percent){
    if(percent > 100){
        throw new IllegalArgumentException("InCorrect Num!");
    }
    price -= price * (percent / 100.0);
}
}

