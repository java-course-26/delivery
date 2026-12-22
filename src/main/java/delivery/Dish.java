package src.main.java.delivery;




public class Dish {
    String name;
    int price;
    int restaurantId;
    int category;
    int cookMinutes;

public Dish(String name, int price, int restaurantId, int category, int cookMinutes){
    if(name == null){
        throw new IllegalArgumentException("Имя равно null!");
    }
    if(name.isEmpty()){
        throw new IllegalArgumentException("Пустое имя!");
    }
    if(price <= 0){
        throw new IllegalArgumentException("Цена должна быть больше нуля!");
    }
    if(restaurantId < 0){
        throw new IllegalArgumentException("Id должно быть больше нуля!");
    }
    if(category < 0 || category > 3){
        throw new IllegalArgumentException("Категория должна быть от 1 до 3!");
    }
    if(cookMinutes <= 0){
        throw new IllegalArgumentException("Время не может быть меньше нуля!");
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
        throw new IllegalArgumentException("Проценты не могут быть больше ста!");
    }
    else if(percent < 0){
        throw new IllegalArgumentException("Проценты не могут быть отрицательными");
    }
    price -= price * (percent / 100.0);
}
}

