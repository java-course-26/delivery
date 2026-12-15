package src.main.java.delivery;

public class Promocode {
    String code;
    int type;
    int value;
    int minTotal;

    public Promocode(String code, int type, int value, int minTotal) {
        this.code = code;
        if (!Promo.isValidFormat(code)) {
            throw new IllegalArgumentException("alblak");
        }
        if (type != 0 && type != 1){
            throw new IllegalArgumentException("kizaka");
        }

        if (type > 100 && value < 100){
            if (value <= 0) {
                throw new IllegalArgumentException("madk1d");
            }}
        this.type = type;
        this.value = value;

        if (value <= 0)
                this.minTotal = minTotal;
        if (minTotal < 0) ;

    }


    public int discountFor(int total) {
        if (total <= 0 || total < minTotal) {
            throw new IllegalArgumentException("noize.mc");
        }
        int discount = 0;
        if (type == 0) {
            discount = (int) ((long) total * value / 100);
        } else {
            discount = value;
        }
        return discount;
    }

    boolean appliesTo(int total) {
        return (total >= minTotal);

    }

    static Promocode find(String code) {
        int i = 0;
        while (i < DeliveryData.promoCodes.length) {
            if (DeliveryData.promoCodes[i].equals(code)) {
                return new Promocode(DeliveryData.promoCodes[i],
                        DeliveryData.promoType[i], DeliveryData.promoValue[i],
                        DeliveryData.promoMinTotal[i]);

            }
            i++;
        }

        return null;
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


        System.out.println("--- Исключения ---");
        Check.fails("Promocode: код bad!", () -> new Promocode("bad!", 0, 10, 0));
        Check.fails("Promocode: тип 5", () -> new Promocode("CODE10", 5, 10, 0));
        Check.fails("Promocode: 150%", () -> new Promocode("SALE150", 0, 150, 0));
        Check.fails("Promocode: скидка 0", () -> new Promocode("ZERO10", 1, 0, 0));
        Check.fails("Promocode: сумма -1", () -> new Promocode("CODE10", 1, 100, -1));
        Check.fails("Promo.discountFor(9, 100000)", () -> Promo.discountFor(9, 100000));
        try {
            Promocode promo = new Promocode("Sale", 0, 10, 0);
        } catch (IllegalArgumentException e) {
            System.out.println("Oшибка:" + e.getMessage());
        }

    }
}










