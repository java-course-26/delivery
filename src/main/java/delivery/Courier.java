package src.main.java.delivery;

public class Courier {
    public String name;
    public Point location;
    public boolean busy;
    public int currentOrders;

    public Courier(String name, int x, int y, boolean busy, int currentOrders){
        if(name == null || name.equals("") || currentOrders<0){
            throw new IllegalArgumentException("Некорректные аргументы");
        }
        this.name = name;
        this.location = new Point(x,y);
        if(!location.isInCity()){
            throw new IllegalArgumentException("Некорректные аргументы");
        }
        this.busy = busy;
        this.currentOrders = currentOrders;
    }

    public int earnings() {
        int bonus = currentOrders >= 10?500:0;
        int money = currentOrders * 150 + bonus;
        return money*100;
    }

    public void takeOrder(){
        if (busy){
            throw new IllegalStateException("Курьер занят");
        }
        busy = true;
        currentOrders++;
    }

    public boolean busierThan(Courier other){
        return (currentOrders > other.currentOrders) ? true : false;
    }

    int distanceTo(Point point){
        return point.distanceTo(location);
    }
}
