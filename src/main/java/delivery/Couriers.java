package src.main.java.delivery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Модуль 6. КУРЬЕРЫ.
 * Данные — DeliveryData.courierNames, courierX, courierY, courierBusy, courierOrdersToday.
 */
public class Couriers {

    public static Courier[] loadCouriers() {
        int sumCouriers = DeliveryData.courierNames.length;
        Courier[] cour = new Courier[sumCouriers];
        for(int i=0;i<sumCouriers;i++){
            cour[i] = new Courier(DeliveryData.courierNames[i],DeliveryData.courierX[i], DeliveryData.courierY[i],DeliveryData.courierBusy[i],DeliveryData.courierOrdersToday[i]);
        }
        return cour;
    }

    public static Courier[] loadCouriers(String[] lines) {
        List<Courier> cour = new ArrayList<>();
        for(int i=0;i<lines.length;i++){
            String[] array = lines[i].split(";");
            try{
                String name = array[0];
                int x = Integer.parseInt(array[1]);
                int y = Integer.parseInt(array[2]);
                int cupOrders = Integer.parseInt(array[3]);
                cour.add(new Courier(name,x,y,false,cupOrders));
            }catch(IllegalArgumentException e){
                System.out.println(e);
            }
        }
        Courier[] array = new Courier[cour.size()];
        for (int i=0;i<cour.size();i++){
            array[i] = cour.get(i);
        }
        return array;
    }

    /** Сколько курьеров сейчас свободны. */
    public static int freeCount() {
        int counter = 0;
        for (boolean n:DeliveryData.courierBusy){
            if (n == false){
                counter++;
            }
        }
        return counter;
    }
    public static int freeCount(Courier[] cour) {
        int counter = 0;
        for (Courier c : cour){
            if (c.busy==false){
                counter++;
            }
        }
        return counter;
    }
    /** Свободный курьер с наименьшим числом заказов за день. Нет свободных — -1. */
    public static int leastLoadedFree() {
        int naimZakaz = Integer.MAX_VALUE;
        int figovyKurier = -1;
        for (int i=0;i<DeliveryData.courierNames.length;i++){
            if ((DeliveryData.courierBusy[i]==false) &&  (naimZakaz > DeliveryData.courierOrdersToday[i])){
                naimZakaz = DeliveryData.courierOrdersToday[i];
                figovyKurier = i;
            }
        }
        return figovyKurier;
    }
    public static int leastLoadedFree(Courier[] couriers) {
        int naimZakaz = Integer.MAX_VALUE;
        int figovyKurier = 0;
        boolean Flag = true;
        for (int i=0;i<couriers.length;i++){
            if (couriers[i].busy){
                continue;
            }
            if ((couriers[i].busy==false) &&  (naimZakaz > couriers[i].currentOrders)){
                naimZakaz = couriers[i].currentOrders;
                figovyKurier = i;
                Flag=false;
            }
        }
        if(Flag==true){
            return -1;
        }
        return figovyKurier;
    }

    /** Заработок курьера за день в копейках: 150 ₽ за заказ + бонус 500 ₽, если заказов 10 и больше. */
    public static int earnings(int courierIndex) {
        if (courierIndex < 0 || courierIndex >= DeliveryData.courierNames.length){
            return 0;
        }
        int bonus = DeliveryData.courierOrdersToday[courierIndex] >= 10?500:0;
        int money = DeliveryData.courierOrdersToday[courierIndex] * 150 + bonus;
        return money*100;
    }

    /**
     * Раздать k новых заказов свободным курьерам: каждый заказ получает свободный курьер
     * с наименьшей ТЕКУЩЕЙ загрузкой (заказы за день + уже выданные новые).
     * Вернуть массив: сколько новых заказов получил каждый курьер.
     * DeliveryData не менять — загрузку копируем в свой массив.
     */


    public static int[] distribute(int k) {
        int[] currentLoad = DeliveryData.courierOrdersToday.clone();
        int[] result = new int[DeliveryData.courierNames.length];
        for (int order = 0; order < k; order++) {
            int minCourier = -1;
            for (int i = 0; i < currentLoad.length; i++) {
                if (DeliveryData.courierBusy[i]==false) {
                    if (minCourier == -1 || currentLoad[i] < currentLoad[minCourier]) {
                        minCourier = i;
                    }
                }
            }
            if (minCourier == -1) {
                break;
            }
            result[minCourier]++;
            currentLoad[minCourier]++;
        }
        return result;
    }

    /**
     * Интеграция с другим модулем (Delivery).
     * Ближайший к точке (x, y) свободный курьер. Расстояние — через Delivery.distance(...).
     * При равном расстоянии — тот, у кого меньше заказов за день.
     */
    public static Courier nearestFree(Courier[] couriers, Point p) {
        boolean isBusy = true;
        for (int j = 0; j < couriers.length;j++){
            if (couriers[j].busy==false){
                isBusy = false;
                break;
            }
        }
        if (isBusy){
            return null;
        }
        int nearest = Integer.MAX_VALUE;
        int index_courier = 0;
        for (int i=0;i<couriers.length;i++){
            int dist = p.distanceTo(couriers[i].location);
            if (couriers[i].busy){
                continue;
            }
            if(dist == nearest){
                if(couriers[index_courier].currentOrders < couriers[i].currentOrders){
                    continue;
                }else{
                    index_courier = i;
                }
            }
            if((couriers[i].busy==false) && (dist < nearest)){
                index_courier = i;
                nearest = dist;
            }
        }
        return couriers[index_courier];
    }

    public static int minLoadGap(int[] orders) {
        if (orders.length < 2) {
            return -1;
        }
        int minLoad = Integer.MAX_VALUE;
        for (int i = 0; i < orders.length - 1; i++) {
            for (int j = i + 1; j < orders.length; j++) {
                int diff = Math.abs(orders[i] - orders[j]);
                if (diff < minLoad) {
                    minLoad = diff;
                }
            }
        }
        return minLoad;
    }

    public static int minLoadGapFast(int[] orders) {
        if (orders.length < 2) {
            return -1;
        }
        int[] sorted = orders.clone();
        Arrays.sort(sorted);

        int minGap = Integer.MAX_VALUE;
        for (int i = 0; i < sorted.length - 1; i++) {
            int diff = sorted[i + 1] - sorted[i];
            if (diff < minGap) {
                minGap = diff;
            }
        }
        return minGap;
    }

    public static Courier parseCourier(String s){
        String[] array = s.split(";");
        String name = array[0];
        int x = Integer.parseInt(array[1]);
        int y = Integer.parseInt(array[2]);
        int cupOrders = Integer.parseInt(array[3]);
        return new Courier(name,x,y,false,cupOrders);
    }

    public static void main(String[] args) {

        System.out.println("--Классы--");
        Check.eq("Гарик, 7 заказов",new Courier("Гарик",3,3,false,7).earnings(),105000);
        Check.eq("Гульпихнур, 12 заказов",new Courier("Гульпихнур",7,2,true,12).earnings(),230000);
        Check.eq("Диса, 3 заказов",new Courier("Диса",9,9,true,3).earnings(),45000);
        Check.eq("Ровно 10 заказов",new Courier("Новый",0,0,false,10).earnings(),200000);


        Check.eq("freeCount()", freeCount(), 4);
        Check.eq("leastLoadedFree()", leastLoadedFree(), 2);
        Check.eq("earnings(1)", earnings(1), 230000);
        Check.eq("earnings(2)", earnings(2), 60000);
        Check.eq("earnings(4)", earnings(4), 45000);

        Check.eq("distribute(5)", distribute(5), new int[]{1, 0, 4, 0, 0, 0});
        Check.eq("distribute(0)", distribute(0), new int[]{0, 0, 0, 0, 0, 0});

        System.out.println("--- Интеграция ---");

        System.out.println("---Крайние случаи---");
        Check.eq("earnings(5)",earnings(5),215000);
        Check.eq("distribute(4)",distribute(4),new int[]{1,0,3,0,0,0});
        Check.eq("distribute(10)",distribute(10),new int[]{3,0,6,1,0,0});

        System.out.println("---Замер---");
        Check.eq("minLoadGap(заказы курьеров)",minLoadGap(DeliveryData.courierOrdersToday),1);
        Check.eq("minLoadGapFAST({10,4})",minLoadGapFast(new int[]{10,4}),6);
        Check.eq("minLoadGap({5})",minLoadGap(new int[]{5}),-1);
        Check.eq("minLoadGap([])", minLoadGap(new int[]{}), -1);

        System.out.println("--Методы класса--");
        Courier c = new Courier("Timur",5,5,false,4);
        c.takeOrder();
        Check.eq("После takeOrder: c.busy",c.busy,true);
        Check.eq("После takeOrder: c.currentOrders",c.currentOrders,5);
        Courier m = new Courier("MArina",7,2,true,12);
        Check.eq("m.busiertahn(c)",m.busierThan(c),true);
        Check.eq("c.busiertahn(m)",c.busierThan(m),false);

        System.out.println("--Функции--");
        Courier[] couriers = loadCouriers();
        Check.eq("length",couriers.length,6);
        Check.eq("couriers[1].name",couriers[1].name,"Марина");
        Check.eq("freeCount(couriers)",freeCount(couriers),freeCount());
        Check.eq("leastLoadedFree(couriers)",leastLoadedFree(couriers),2);
        couriers[2].takeOrder();
        Check.eq("после takeOrder [2]",leastLoadedFree(couriers),0);
        Check.eq("leastLoadedFree(new Courier[0])",leastLoadedFree(new Courier[0]),-1);

        System.out.println("--- Проект: nearestFree ---");
        Courier[] list = loadCouriers();
        Point pz = new Point(5, 6);
        Check.eq("Тимур до пиццерии", list[2].distanceTo(pz), 1);
        Courier first = nearestFree(list, pz);
        Check.eq("ближайший к пиццерии", first.name, "Тимур");
        first.takeOrder();
        Check.eq("после takeOrder: busy", first.busy, true);
        Check.eq("после takeOrder: заказов", first.currentOrders, 5);
        Check.eq("следующий", nearestFree(list, pz).name, "Алексей");
        Check.eq("пустой массив", nearestFree(new Courier[0], pz) == null, true);
        for (Courier k : list) {
            k.busy = true;
        }
        Check.eq("все заняты", nearestFree(list, pz) == null, true);

        Check.fails("takeOrder() занятому", () -> first.takeOrder());
        System.out.println("--- Исключения ---");
        Check.fails("Courier: пустое имя", () -> new Courier("", 1, 1, false, 0));
        Check.fails("Courier: x = 11", () -> new Courier("Оля", 11, 1, false, 0));
        Check.fails("Courier: заказов -1", () -> new Courier("Оля", 1, 1, false, -1));
        try{
            Courier olya = new Courier("Оля", 1, 1, false, -5);
        }catch(IllegalArgumentException e){
            System.out.println("Ошибка: " + e.getMessage());
        }


        System.out.println("--- Строки ---");
        Courier pc = parseCourier("Тимур;5;5;4");
        Check.eq("parseCourier(...).name", pc.name, "Тимур");
        Check.eq("parseCourier(...).currentOrders", pc.currentOrders, 4);
        Check.eq("parseCourier(...).busy", pc.busy, false);
        Check.fails("parseCourier(\"Тимур;5;5\")", () -> parseCourier("Тимур;5;5"));
        Check.fails("parseCourier(\"Тимур;пять;5;4\")", () -> parseCourier("Тимур;пять;5;4"));

        String[] textCouriers = {"Тимур;5;5;4", "Оля;1;9;0", "Алексей;x;3;2", "Диса;4;3;3"};
        Courier[] team = loadCouriers(textCouriers);
        Check.eq("team.length", team.length, 3);
        Check.eq("nearestFree(team, (4, 3))", nearestFree(team, new Point(4, 3)).name, "Диса");
        Check.eq("nearestFree(team, (1, 8))", nearestFree(team, new Point(1, 8)).name, "Оля");

    }
}
