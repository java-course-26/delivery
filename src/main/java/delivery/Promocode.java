package src.main.java.delivery;

public class Promocode {
    String code;
    int type;
    int value;
    int minTotal;

    public Promocode(String code, int type, int value, int minTotal) {
        this.code = code;
        this.type = type;
        this.value = value;
        this.minTotal = minTotal;
    }

    public int discountFor(int total) {
        if (total <= 0 || total < minTotal) {
            return 0;
        }
        int discount = 0;
        if (type == 0) {
            discount = (int) ((long) total * value / 100);
        } else {
            discount = value;
        }

        return Math.min(discount, total);
    }
    boolean appliesTo(int total){
        if(total < minTotal){
            return false;
        }
        return true;
    }
    static Promocode find(String code){
        boolean flag = false;
        int i =0;
        while(i< DeliveryData.promoCodes.length){
            if(DeliveryData.promoCodes[i].equals(code)){
                flag = true;
                break;
            }
            i++;
        }
        if (flag==false){
            return null;
        }
        return new Promocode(DeliveryData.promoCodes[i],
                DeliveryData.promoType[i],DeliveryData.promoValue[i],
                DeliveryData.promoMinTotal[i]);
    }

    public static void main(String[] args) {
        System.out.println("--- Проект: Promocode ---");
        Promocode w = Promocode.find("WELCOME10");
        Promocode p = Promocode.find("PIZZA300");
        Check.eq("WELCOME10: discountFor(134000)", w.discountFor(134000), 13400);
        Check.eq("WELCOME10: appliesTo(134000)", w.appliesTo(134000), true);
        Check.eq("PIZZA300: appliesTo(134000)", p.appliesTo(134000), false);
        Check.eq("PIZZA300: discountFor(134000)", p.discountFor(134000), 0);
        Check.eq("PIZZA300: appliesTo(150000)", p.appliesTo(150000), true);
        Check.eq("PIZZA300: discountFor(150000)", p.discountFor(150000), 30000);
        Check.eq("find(\"bad!\") == null", Promocode.find("bad!") == null, true);
        Check.eq("find(\"SALE2024\") == null", Promocode.find("SALE2024") == null, true);
    }
}

