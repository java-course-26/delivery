package src.main.java.delivery;




/**
 * Модуль 9. АНАЛИТИКА.
 * Заказ номер i за день: час DeliveryData.orderHour[i], сумма orderTotal[i],
 * клиент orderClient[i], ресторан orderRestaurant[i].
 */
public class Analytics {

    /** Выручка за день в копейках. */
    public static int totalRevenue() {
        int sumTotal =0;
        for (int x: DeliveryData.orderTotal){
            sumTotal += x;
        }
        return sumTotal;
    }

    /** Средний чек в копейках (double). */
    public static double averageCheck() {
        double chillitel = totalRevenue();
        double srArif = chillitel/DeliveryData.orderTotal.length;
        return srArif;
    }
    public static int[] countByHour() {
        int[] hourStat = new int[24];
        for (int i : DeliveryData.orderHour){
            if (0>i && i>23){
                throw new IllegalArgumentException("Неверный формат времени, получено:"+i);
            }
            hourStat[i]++;
        }
        return hourStat;
    }
    public static int[] countByHour(int[] mass) {
        int[] hourStat = new int[24];
        for (int i : mass){
            if (0>i || i>23){
                throw new IllegalArgumentException("Неверный формат времени, получено:"+i);
            }
            hourStat[i]++;
        }
        return hourStat;
    }

    /**
     * Пиковый час — час, в который было больше всего заказов.
     * Заведи массив на 24 ячейки и посчитай заказы по часам. 
     */
    public static int peakHour() {
        int maxx = 0;
        boolean usl = true;
        int nuzhnHour=0;
        int[] fph= countByHour();
        for (int i=0;i< fph.length;i++){
            if (maxx<fph[i]){
                usl=false;
                nuzhnHour= i;
                maxx = fph[i];
            }
        }
        if (usl){
            throw new IllegalArgumentException("Пустой массив");
        }
        return nuzhnHour;
    }
    public static int peakHour(int[] arr) {
        int maxx = 0;
        int nuzhnHour=0;
        int[] fph= countByHour(arr);
        for (int i=0;i< fph.length;i++){
            if (maxx<fph[i]){
                nuzhnHour= i;
                maxx = fph[i];
            }
        }
        return nuzhnHour;
    }
    /** Выручка одного ресторана за день. */
    public static int revenueByRestaurant(int restaurantId) {
        int u = restaurantId;
        int sumRevenue=0;
        for (int i=0;i<DeliveryData.orderRestaurant.length;i++){
            if(DeliveryData.orderRestaurant[i]==u){
                sumRevenue+=DeliveryData.orderTotal[i];
            }
        }
        return sumRevenue;
    }
    /** Сколько клиентов сделали 2 и больше заказов за день. */
    public static int repeatClients() {
        int[] zakazClients= new int[maxFromArray(DeliveryData.orderClient)+1];
        for(int i=0;i<DeliveryData.orderClient.length;i++) {
            int g = DeliveryData.orderClient[i];
            zakazClients[g]++;
        }
        int sum=0;
        for (int i:zakazClients){
            if(i>1){
                sum++;
            }
        }
        return sum;
    }
    public static int maxFromArray(int [] arr) {
        int max = 0;
        for (int i : arr) {
            if (max < i) {
                max = i;
            }
        }
        return max;
    }
    /** Сколько клиентов сделали 2 и больше заказов за день. */
    public static int repeatClients(int[] clients){
        if (clients.length>1) {
            int p = maxFromArray(clients)+1;
            int[] zakazClients = new int[p];
            for (int i:clients) {
                zakazClients[i]++;
            }
            int sum = 0;
            for (int i : zakazClients) {
                if (i > 1) {
                    sum++;
                }
            }
            return sum;
        }
        return 0;
        }

    public static int repeatClientsSlow(int[] clients){
        int count=0;
        for(int i=0;i<clients.length;i++) {
            boolean isCounted = false;
            for (int g = 0; g < i; g++) {
                if (clients[i] == clients[g]) {
                    isCounted = true;
                    break;
                }
            }
            if (!isCounted){
                for (int r= i+1; r<clients.length;r++){
                    if (clients[i] == clients[r]){
                        count+=1;
                        break;
                    }
                }

            }
        }
        return count;
    }

    /** 
     * Интеграция с другим модулем (Reviews).
     * Выручка ресторана с лучшим рейтингом. Используй Reviews.bestRestaurant() напарника. 
     */
    public static int revenueOfBestRestaurant() {
        int sum=0;
        int bestRestaurant = Reviews.bestRestaurant();
        for (int i = 0; i< DeliveryData.orderTotal.length;i++){
            if (DeliveryData.orderRestaurant[i] == bestRestaurant){
                sum += DeliveryData.orderTotal[i];
            }
        }
        return sum;
    }
    public static OrderRecord[] loadOrders(){
        OrderRecord[] meow = new OrderRecord[DeliveryData.orderHour.length];
        for (int i=0; i<meow.length;i++){
            int hour= DeliveryData.orderHour[i];
            int order=DeliveryData.orderTotal[i];
            int client= DeliveryData.orderClient[i];
            int restaurant =DeliveryData.orderRestaurant[i];
            meow[i]= new OrderRecord(hour,order,client,restaurant);
        }
        return meow;
    }
    public static int totalRevenue(OrderRecord[] orders){
        int sum = 0;
        for (OrderRecord i:orders){
            sum+=i.total;
        }
        return sum;
    }
    public static int peakHour(OrderRecord[] orders){
        if (orders.length==0){
            return -1;
        }
        int[] arr= new int[orders.length];
        for (int i=0;i<orders.length;i++){
            arr[i]= orders[i].hour;
        }
        return peakHour(arr);
    }
    public static int countBig(OrderRecord[] orders) {
        int sum = 0;
        for (int i = 0; i < orders.length; i++) {
            if( orders[i].isBig()){
                sum++;
            }
        }
        return sum;
    }

    static OrderRecord[] addOrder (OrderRecord[] orders,OrderRecord r){
        OrderRecord[] blank = new OrderRecord[orders.length+1];
        for (int i = 0; i< blank.length-1;i++){
            blank[i]= orders[i];
        }
        blank[blank.length-1]=r;
        return blank;
    }
    static int revenueByRestaurant(OrderRecord[] orders, int restaurantId){
        int nasummiroval= 0;
        for (int i =0;i< orders.length;i++){
            if (orders[i].restaurantId == restaurantId){
                nasummiroval+=orders[i].total;
            }
        }
        return nasummiroval;
    }
    public static OrderRecord parseOrder(String s){
        int[] m = new int[4];
        int zapas= 0;
        if (s.isEmpty()){
            throw new IllegalArgumentException("Введена пустая строка");
        }
        String[] razrezal= s.split(";");
        if (razrezal.length !=4){
            throw new IllegalArgumentException("неверное количество аргументов");
        }
        for (String i:razrezal){
            if (i == "") {
                throw new IllegalArgumentException("неверный формат ввода");
            }
            try {
                i = i.trim();
                m[zapas] = Integer.parseInt(i);
                zapas++;
            }catch (NumberFormatException e){
                throw new IllegalArgumentException("неверный формат ввода");
            }
        }
        OrderRecord parsed = new OrderRecord(m[0],m[1],m[2],m[3]);
        return parsed;
    }
    public static OrderRecord[] loadOrders(String[] lines){
        OrderRecord[] orders= new OrderRecord[0];
        for (int i=0;i<lines.length;i++){
            try {
                orders = addOrder(orders, parseOrder(lines[i]));
            }catch (IllegalArgumentException e){
                System.out.println("Строка "+i+" пропущена: "+lines[i]);
            }
        }
        return orders;
    }

    public static void main(String[] args) {

        Check.eq("totalRevenue()", totalRevenue(), 1482000);
        Check.eq("averageCheck()", averageCheck(), 74100.0);
        Check.eq("peakHour()", peakHour(), 19);
        Check.eq("revenueByRestaurant(2)", revenueByRestaurant(2), 539000);
        Check.eq("revenueByRestaurant(7)", revenueByRestaurant(7), 0);

        Check.eq("repeatClients()", repeatClients(), 5);

        System.out.println("--- Интеграция ---");
        Check.eq("revenueOfBestRestaurant()", revenueOfBestRestaurant(), 254000);
        System.out.println("--- Крайние случаи ---");
        Check.eq("revenueByRestaurant(0)",revenueByRestaurant(0),254000);
        Check.eq("revenueByRestaurant(4)",revenueByRestaurant(4),124000);
        Check.eq("repeatClients({5})",repeatClients(new int[]{5}),0);
        Check.eq("repeatClients({1,2,3})",repeatClients(new int[]{1,2,3}),0);
        Check.eq("repeatClients({7,7,7})",repeatClients(new int[]{7,7,7}),1);
        Check.eq("repeatClients({5})",repeatClients(new int[]{5}),0);
        Check.eq("repeatClients({1,2,3})",repeatClients(new int[]{1,2,3}),0);
        System.out.println("--- Замер ---");
        Check.eq("repeatClients(клиенты за день)", repeatClients(DeliveryData.orderClient),5);
        Check.eq("repeatClients({25,25})", repeatClients(new int[]{25,25}),1);
        Check.eq("repeatClients({})", repeatClients(new int[]{}),0);
        Check.eq("repeatClientsSlow(клиенты за день)", repeatClientsSlow(DeliveryData.orderClient),5);
        Check.eq("repeatClientsSlow({7,7,7})", repeatClientsSlow(new int[]{7,7,7}),1);
        Check.eq("repeatClientsSlow({})", repeatClientsSlow(new int[]{}),0);
        for (int seed=0;seed<100;seed++){
            int[] data = BigData.randomArray(1000,0,1000,seed);
            if (repeatClients(data) != repeatClientsSlow(data)){
                System.out.println("FAIL"+ seed);
            }
        }
        System.out.println("-- Классы --");
        Check.eq("new OrderRecord(19,...).isEvening()", new OrderRecord(19,76000,1,2).isEvening(), true);
        Check.eq("new OrderRecord(18,...).isEvening()", new OrderRecord(18,187000,5,1).isEvening(), true);
        Check.eq("new OrderRecord(22,...).isEvening()", new OrderRecord(22,71000,10,0).isEvening(), true);
        Check.eq("new OrderRecord(23,...).isEvening()", new OrderRecord(23,62000,11,2).isEvening(), false);
        Check.eq("new OrderRecord(12,...).isEvening()", new OrderRecord(12,65000,0,0).isEvening(), false);
        
        System.out.println("-- Методы класса --");
        OrderRecord big= new OrderRecord(19,142000,2,1);
        OrderRecord small= new OrderRecord(13,45000,2,3);
        Check.eq("big.isBig()", big.isBig(),true);
        Check.eq("small.isBig()", small.isBig(),false);
        Check.eq("ровно 1000р",new OrderRecord(12,100000,0,0).isBig(),true);
        Check.eq("big.sameClient(small)",big.sameClient(small),true);
        Check.eq("лругой клиент",big.sameClient(new OrderRecord(19,142000,7,1)),false);
        
        System.out.println("-- Функции --");
        OrderRecord[] orders = loadOrders();
        Check.eq("orders.length",orders.length,20);
        Check.eq("orders[6].isEvening()",orders[6].isEvening(),true);
        Check.eq("orders[0].isEvening()",orders[0].isEvening(),false);
        Check.eq("orders[3].sameClient(orders[0])",orders[3].sameClient(orders[0]),true);
        Check.eq("totalRevenue(orders)",totalRevenue(orders),totalRevenue());
        Check.eq("peakHour(orders)",peakHour(orders),19);
        Check.eq("peakHour(new OrderRecord[0])",peakHour(new OrderRecord[0]),-1);
        Check.eq("countBig(orders)",countBig(orders),4);

        System.out.println("---Проект: новый заказ ---");
        OrderRecord[] day = loadOrders();
        OrderRecord fromScenario = new OrderRecord(21,132500,5,2);
        OrderRecord[] day2 = addOrder(day,fromScenario);
        Check.eq("длина было", day.length,20);
        Check.eq("длина стало", day2.length,21);
        Check.eq("последний - новый заказ", day2[20]== fromScenario,true);
        Check.eq("выручка стало", totalRevenue(day2),1614500);
        Check.eq("пиццерия было",revenueByRestaurant(day,2),539000);
        Check.eq("пиццерия стало",revenueByRestaurant(day2,2),671500);
        Check.eq("как старая функция",revenueByRestaurant(day,2),revenueByRestaurant(2));
        Check.eq("в пустой массив",addOrder(new OrderRecord[0],fromScenario).length,1);
        System.out.println("--- Исключения ---");
        Check.fails("OrderRecord: час 24", () -> new OrderRecord(24, 76000, 1, 2));
        Check.fails("OrderRecord: сумма 0", () -> new OrderRecord(19, 0, 1, 2));
        Check.fails("OrderRecord: клиент -1", () -> new OrderRecord(19, 76000, -1, 2));
        Check.fails("countByHour({25})", () -> countByHour(new int[]{25}));
        try{
            new OrderRecord (25,76000,1,2);
        }catch(IllegalArgumentException e){
            System.out.println(e.getMessage());
        }
        System.out.println("--- Строки ---");
        OrderRecord pr = parseOrder("21;132500;5;2");
        Check.eq("parseOrder(...).hour", pr.hour, 21);
        Check.eq("parseOrder(...).total", pr.total, 132500);
        Check.eq("parseOrder(...).restaurantId", pr.restaurantId, 2);
        Check.fails("parseOrder(\"21;132500;5\")", () -> parseOrder("21;132500;5"));
        Check.fails("parseOrder(\"21;сто;5;2\")", () -> parseOrder("21;сто;5;2"));
        String[] textOrders = {"21;132500;5;2", "19;76000;1;2", "ночь;5;1;0", "21;65000;3;0",
                "21;99000"};
        OrderRecord[] fromText = loadOrders(textOrders);
        Check.eq("fromText.length", fromText.length, 3);
        Check.eq("peakHour(fromText)", peakHour(fromText), 21);
        Check.eq("revenueByRestaurant(fromText, 2)", revenueByRestaurant(fromText, 2), 208500);
    }
}
