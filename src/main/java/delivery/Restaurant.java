package src.main.java.delivery;

public class Restaurant {
    String name;
    int closeTime;
    int openTime;
    int id;
    Point location;
    int minOrder;
    WorkingHours hours;

    public Restaurant(String name, int openTime, int closeTime, int id, Point location, int minOrder) {
        this.name = name;
        this.openTime = openTime;
        this.closeTime = closeTime;
        this.id = id;
        this.location = location;
        this.minOrder = minOrder;
        this.hours = new WorkingHours(openTime, closeTime);
    }

    static public Restaurant[] loadAll() {
        Restaurant[] rests = new Restaurant[DeliveryData.restaurantNames.length];
        for (int i = 0; i < DeliveryData.restaurantNames.length; i++) {
            rests[i] = new Restaurant(
                    DeliveryData.restaurantNames[i],
                    DeliveryData.restaurantOpen[i],
                    DeliveryData.restaurantClose[i],
                    i,
                    new Point(DeliveryData.restaurantX[i], DeliveryData.restaurantY[i]),
                    DeliveryData.restaurantMinOrder[i]
            );
        }
        return rests;
    }

    public String getName() {
        return name;
    }

    double rating(Review[] reviews) {
        int sum = 0, count = 0;
        for (int i = 0; i < reviews.length; i++) {
            if (reviews[i].restaurantId == id) {
                sum += reviews[i].stars;
                count++;
            }
        }
        return count == 0 ? 0 : (double) sum / count;
    }

    int reviewsCount(Review[] reviews) {
        int count = 0;
        for (int i = 0; i < reviews.length; i++) {
            if (reviews[i].restaurantId == id) {
                count++;
            }
        }
        return count;
    }

    boolean isOpen(int now) {
        return this.hours.isOpen(now);
    }

    public int minutesUntilOpen(int now) {
        return this.hours.minutesUntilOpen(now);
    }

    public int getId() {
        return id;
    }

    public Point getLocation() {
        return location;
    }

    public int getMinOrder() {
        return minOrder;
    }
}
