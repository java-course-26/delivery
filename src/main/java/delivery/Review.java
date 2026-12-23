package src.main.java.delivery;

public class Review {
    int restaurantId;
    int stars;


    public Review(int restaurantId,int stars) {
        if (restaurantId < 0) {
            throw new IllegalArgumentException("ID ресторана не может быть отрицательным. Получено: " + restaurantId);
        }
         if (stars < 1 || stars > 5) {
            throw new IllegalArgumentException("Количество звезд должно быть от 1 до 5. Получено: " + stars);
        }
        this.restaurantId = restaurantId;
        this.stars = stars;
    }


    public boolean isPositive() {
        return stars>3;
        
        
    }

    public boolean isNegative() {
        return stars<3;
        
        
    }
    public boolean sameRestaurant(Review other) {

        return (restaurantId == other.restaurantId);

    }

}
