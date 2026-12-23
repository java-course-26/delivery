package src.main.java.delivery;

public class OrderRecord {
    int hour;
    int total;
    int clientId;
    int restaurantId;
    public OrderRecord(int hour,int total, int clientId,int restaurantId){
        this.hour=hour;
        if (0 >hour || hour>23){
            throw new IllegalArgumentException("Неверный часовой формат, получено: "+hour);
        }
        this.total= total;
        if (total <=0){
            throw new IllegalArgumentException("Неверная сумма заказаб получено: "+total);
        }
        this.clientId= clientId;
        if (clientId <0){
            throw new IllegalArgumentException("Неверный Id клиента, получено: "+clientId);
        }
        this.restaurantId=restaurantId;
        if (restaurantId <0){
            throw new IllegalArgumentException("Неверный Id ресторана, получено: " + restaurantId);
        }
    }
    public boolean isEvening(){
        return (18 <= hour && hour<= 22);
    }
    public boolean isBig(){
        return (total >=100000);
    }
    public boolean sameClient(OrderRecord comparativeOrderRecord){
        int comparativeClientId = comparativeOrderRecord.clientId;
        return (clientId == comparativeClientId);//класс это как тип данных(типа инт)
    }
}
