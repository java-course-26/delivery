package src.main.java.delivery;

import java.util.Arrays;

/**
 * Модуль 8. ОТЗЫВЫ И РЕЙТИНГ.
 */
public class Reviews {
    static void bench() {
        int[] sizes = {10,100,1000,10000,100000};
        System.out.println("n\tмедленный\tбыстрый");
        for (int n : sizes) {
            int [] data = BigData.randomArray(n,1,6,42);
            long slow = -1;
            if (n<=10000) {ops = 0; medianRating(data); slow = ops;}
            ops = 0;medianRatingFast(data);
            System.out.println(n + "\t" + slow + "\t" + ops);
        }
    }
    public static long ops = 0;
    public static Review[] loadReviews() {
        Review[] reviews;
        reviews = new Review[DeliveryData.reviewRestaurant.length];

        for (int i=0;i<reviews.length; i++) {
            Review review1 = new Review(DeliveryData.reviewRestaurant[i],DeliveryData.reviewStars[i]);
            reviews[i] = review1;
        }
        return reviews;
    }
    public static int countPositive(Review[] reviews,int restaurantId) {
        int count = 0;
        for (int i = 0; i<reviews.length;i++) {
            if (reviews[i].restaurantId == restaurantId) {
                if (reviews[i].isPositive()) {
                    count +=1;
                }
            }
        }
        return count;
    }



    /** Средняя оценка ресторана. */
    public static double averageRating(int restaurantId) {
        int sum = 0, count = 0;
        for (int i = 0; i < DeliveryData.reviewRestaurant.length; i++) {
            if (DeliveryData.reviewRestaurant[i] == restaurantId) {
                sum += DeliveryData.reviewStars[i];
                count++;
            }
        }
        return count == 0 ? 0 : (double) sum / count;
    }
    public static double averageRating(Review[] reviews,int restaurantId) {
        int sum = 0, count = 0;
        for (int i = 0; i < reviews.length; i++) {
            if (reviews[i].restaurantId == restaurantId) {
                sum += reviews[i].stars;
                count ++;
            }
        }
        return count == 0 ? 0 : (double) sum / count;   
    }

    /** Сколько у ресторана отзывов с оценкой stars. */
    public static int countByStars(int restaurantId, int stars) {
        int count = 0;
        for (int i = 0; i < DeliveryData.reviewRestaurant.length; i++) {
            if (DeliveryData.reviewRestaurant[i] == restaurantId
                    && DeliveryData.reviewStars[i] == stars) {
                count++;
            }
        }
        return count;
    }

    /** Ресторан с лучшей средней оценкой (минимум 3 отзыва). */
    public static int bestRestaurant() {
        int best = -1;
        double bestAvg = -1;
        for (int r = 0; r < DeliveryData.restaurantNames.length; r++) {
            int count = 0;
            for (int i = 0; i < DeliveryData.reviewRestaurant.length; i++) {
                if (DeliveryData.reviewRestaurant[i] == r) count++;   
            }
            double c = averageRating(r);
            if (count >= 3 && c > bestAvg) {
                bestAvg = c;
                best = r;
            }
        }
        return best;
    }

    /** Медиана оценок ресторана. */
    public static double medianRating(int restaurantId) {
        int count = 0;
        for (int i = 0; i < DeliveryData.reviewRestaurant.length; i++) {
            if (DeliveryData.reviewRestaurant[i] == restaurantId) count++;
        }
        if (count == 0) return 0;
        int[] ratings = new int[count];  /**Создание нового массива */
        int k = 0;
        for (int i = 0; i < DeliveryData.reviewRestaurant.length; i++) {
            if (DeliveryData.reviewRestaurant[i] == restaurantId) {
                ratings[k] = DeliveryData.reviewStars[i];
                k++;
            }
        }
        double result = medianRating(ratings);
        return result;   
    }
    public static double medianRatingFast(int[] stars) {
        int[] count = new int[6]; // используем индексы 1..5
        for (int x : stars) {
            ops++;
            if (x < 1 || x > 5) {
                throw new IllegalArgumentException("Ошибка ввода: недопустимое значение рейтинга");
            }
            count[x]++;
        }
    
        int n = stars.length;
        int mid1 = (n - 1) / 2; // позиция первого центрального (0-based)
        int mid2 = n / 2;       // позиция второго центрального

        int current = 0;
        int value1 = -1, value2 = -1;

        for (int v = 1; v <= 5; v++) {
            ops++;
            current += count[v];
            if (value1 == -1 && current > mid1) value1 = v;
            if (value2 == -1 && current > mid2) value2 = v;
            if (value1 != -1 && value2 != -1) break;
        }
        if (value1 == -1 || value2 == -1) {
        return 0.0;
        }

        return (value1 + value2) / 2.0;
    }



            
            
    


   public static double medianRating(int[] stars) {
        int[] sorted=Arrays.copyOf(stars,stars.length);

        int count = sorted.length;
        if (count ==0) {
            return 0;
        }
        for (int i = 0; i < count - 1; i++) {
            for (int j = 0; j < count - 1 - i; j++) {
                ops++;
                if (sorted[j] > sorted[j + 1]) {
                    int t = sorted[j];
                    sorted[j] = sorted[j + 1];
                    sorted[j + 1] = t;
                }
            }
        }
        if (count % 2 == 1) return sorted[(count / 2)];
        return (sorted[count / 2 - 1] + sorted[count / 2]) / 2.0;
    }

    /** Самое дешёвое блюдо в лучшем ресторане. */
    public static String cheapestDishInBestRestaurant() {
        int best = bestRestaurant();
        if (best == -1) return "0";
        int chp = Menu.cheapestInRestaurant(best);
        return DeliveryData.dishNames[chp];
    } 
    public static Review parseReview(String s) {
        if (s == null) {
            throw new IllegalArgumentException("Пустая строка");
        }
        String[] parts = s.split(";");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Нужен ресторан;оценка: " + s);
        }
        try {
            int restaurantId = Integer.parseInt(parts[0].trim());
            int stars = Integer.parseInt(parts[1].trim());
            return new Review(restaurantId, stars);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Не число: " + s);
        }
    }
    public static double averageFromText(String[] lines, int restaurantId) {
        if (lines == null) {
            return 0.0;
        }
        int sum = 0;
        int count = 0;
        for (int i = 0; i < lines.length; i++) {
            try {
                Review r = parseReview(lines[i]);
                if (r.restaurantId == restaurantId) {
                    sum += r.stars;
                    count++;
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Строка " + i + " пропущена: " + e.getMessage());
            }
        }
        return count == 0 ? 0.0 : (double) sum / count;
    }
    

    public static void main(String[] args) {
        Check.eq("averageRating(0)", averageRating(0), 4.4);
        Check.eq("averageRating(3)", averageRating(3), 3.5);
        Check.eq("averageRating(1)", averageRating(1), 4.17);
        Check.eq("countByStars(1, 5)", countByStars(1, 5), 4);
        Check.eq("countByStars(3, 4)", countByStars(3, 4), 0);
        Check.eq("bestRestaurant()", bestRestaurant(), 0);

        Check.eq("medianRating(1)", medianRating(1), 5.0);
        Check.eq("medianRating(2)", medianRating(2), 4.0);
        Check.eq("medianRating(4)", medianRating(4), 4.0);

        System.out.println("--- Интеграция ---");
        Check.eq("cheapestDishInBestRestaurant()", cheapestDishInBestRestaurant(), "Морс клюквенный");
        System.out.println("--- Крайние случаи ---");
        Check.eq("averageRating(9)", averageRating(9),0.0);
        Check.eq("averageRating(4)", averageRating(4),4.33);
        Check.eq("countByStars(0,5)", countByStars(0,5),3);
        Check.eq("medianRating(0)", medianRating(0),5.0);
        Check.eq("medianRating(3)", medianRating(3),3.5);
        Check.eq("medianRating(9)", medianRating(9),0.0);
        System.out.println("Замер");
        Check.eq("medianRating({5,1,3})",medianRating(new int[]{5,1,3}),3.0);
        Check.eq("medianRating({4,5})",medianRating(new int[]{4,5}),4.5);
        Check.eq("medianRating({2,5,1,5})",medianRating(new int[]{2,5,1,5}),3.5);
        Check.eq("medianRating(new int[]{})",medianRating(new int[]{}),0.0);
        Check.eq("new Review(0,5).is Positive()",new Review(0, 5).isPositive(),true);
        Check.eq("new Review(1,4).is Positive()",new Review(1, 4).isPositive(),true);
        Check.eq("new Review(3,3).is Positive()",new Review(3, 3).isPositive(),false);
        Check.eq("new Review(3,2).is Positive()",new Review(3, 2).isPositive(),false);
        System.out.println("---Методы класса---");
        Check.eq("new Review(0,1).is Negative()",new Review(0, 1).isNegative(),true);
        Check.eq("new Review(0,2).is Negative()",new Review(0, 2).isNegative(),true);
        Check.eq("new Review(0,3).is Negative()",new Review(0, 3).isNegative(),false);
        Review a = new Review(2,5);
        Check.eq("a.sameRestaurant(new Review(2,1))",a.sameRestaurant(new Review(2, 1)),true);
        Check.eq("a.sameRestaurant(new Review(3,5))",a.sameRestaurant(new Review(3, 5)),false);
        System.out.println("--Функции--");
        Review[] reviews = loadReviews();
        Check.eq("reviews.length",reviews.length,20);
        Check.eq("reviews[0].isPositive()",reviews[0].isPositive(),true);
        Check.eq("reviews[10].isNegative()",reviews[10].isNegative(),true);
        Check.eq("averageRating(reviews,0)",averageRating(reviews,0),4.4);
        Check.eq("averageRating(reviews,3)",averageRating(reviews,3),3.5);
        Check.eq("averageRating(reviews,9)",averageRating(reviews,9),0.0);
        Check.eq("countPositive(reviews,1)",countPositive(reviews,1),5);
        System.out.println("--- Пара 5---");
        Check.eq("medianRatingFast({5,1,3})",medianRatingFast(new int[]{5,1,3}),3.0);
        Check.eq("medianRatingFast({4,5})",medianRatingFast(new int[]{4,5}),4.5);
        Check.eq("medianRatingFast({2,5,1,5})",medianRatingFast(new int[]{2,5,1,5}),3.5);
        Check.eq("medianRatingFast(new int[]{})",medianRatingFast(new int[]{}),0.0);

        for (int seed = 0;seed < 100;seed++) {
            int[] data = BigData.randomArray(1000 + seed % 2,1,6, seed);
            if (medianRating(data) != medianRatingFast(data)) {
                System.out.println("FAIL");
                System.out.println(seed);
            }

        }
        System.out.println("--- Проект:рейтинг ресторана---");
        Restaurant[] rests = Restaurant.loadAll();
        Review[] all = loadReviews();
        Check.eq("rests[2].rating(all)",rests[2].rating(all),4.0);
        Check.eq("rests[2].reviewsCount(all)",rests[2].reviewsCount(all),4);
        Check.eq("rests[0].rating(all)",rests[0].rating(all),4.4);
        Check.eq("rests[0].reviewsCount(all)",rests[0].reviewsCount(all),5);
        Check.eq("нет отзывов:rating",rests[2].rating(new Review[0]),0.0);
        Check.eq("нет отзывов:reviewsCount",rests[2].reviewsCount(new Review[0]),0);
        bench();
        System.out.println("---Исключения---");
        Check.fails("Review: 0 звёзд", () -> new Review(0, 0));
        Check.fails("Review: 6 звёзд", () -> new Review(0, 6));
        Check.fails("Review: ресторан -1", () -> new Review(-1, 3));
        Check.fails("medianRatingFast({6})", () -> medianRatingFast(new int[]{6}));
        Check.fails("medianRatingFast({0,5})", () -> medianRatingFast(new int[]{0,5}));
        try {
            Review zxc = new Review(2, 10);
        }
        catch (IllegalArgumentException e) {
            System.out.println("<<Ошибка:IllegalArgumentException>>");
            System.out.println(e.getMessage());
        }
        System.out.println("--- Строки ---");
        Review pr = parseReview("2;5");
        Check.eq("parseReview(\"2;5\").restaurantId", pr.restaurantId, 2);
        Check.eq("parseReview(\"2;5\").stars", pr.stars, 5);
        Check.fails("parseReview(\"2\")", () -> parseReview("2"));
        Check.fails("parseReview(\"2;пять\")", () -> parseReview("2;пять"));
        Check.fails("parseReview(\"2;7\")", () -> parseReview("2;7"));

        String[] textReviews = {"2;5", "2;3", "1;4", "2;x", "2;7"};
        Check.eq("averageFromText(textReviews, 2)", averageFromText(textReviews, 2), 4.0);
        Check.eq("averageFromText(textReviews, 0)", averageFromText(textReviews, 0), 0.0);
    














        
    }
}
