import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.*;

public class Main {

    private static final MathContext PRECISION  = new MathContext(10, RoundingMode.HALF_UP);
    private static final int         DECIMALS   = 4;

    static class ConversionLink {
        String toCurrency;
        BigDecimal conversionRate;

        ConversionLink(String toCurrency, BigDecimal conversionRate) {
            this.toCurrency = toCurrency;
            this.conversionRate = conversionRate;

        }
    }


    static Map<String, List<ConversionLink>> buildConversionMap(List<Object[]> rates) {
        Map<String, List<ConversionLink>> conversionMap = new HashMap<>();

        for (Object[] rate : rates) {
            String     fromCurrency = (String) rate[0];
            String     toCurrency   = (String) rate[1];

            BigDecimal directRate   = new BigDecimal(String.valueOf(rate[2]));
            BigDecimal inverseRate  = BigDecimal.ONE.divide(directRate, PRECISION);

            conversionMap
                    .computeIfAbsent(fromCurrency, k -> new ArrayList<>())
                    .add(new ConversionLink(toCurrency, directRate));

            conversionMap
                    .computeIfAbsent(toCurrency, k -> new ArrayList<>())
                    .add(new ConversionLink(fromCurrency, inverseRate));
        }

        return conversionMap;
    }

    static BigDecimal findConversionRate(Map<String, List<ConversionLink>> conversionMap, String fromCurrency,String toCurrency) {
        if (fromCurrency.equals(toCurrency)) return BigDecimal.ONE;

        if(!conversionMap.containsKey(fromCurrency) || !conversionMap.containsKey(toCurrency)) return BigDecimal.valueOf(-1);

        Queue<AbstractMap.SimpleEntry<String,BigDecimal>> pendingConversions = new LinkedList<>();

        Set<String> alreadyConverted = new HashSet<>();

        pendingConversions.add(new AbstractMap.SimpleEntry<>(fromCurrency, BigDecimal.ONE));
        alreadyConverted.add(fromCurrency);

        while (!pendingConversions.isEmpty()) {
            AbstractMap.SimpleEntry<String, BigDecimal> current = pendingConversions.poll();
            String     currentCurrency = current.getKey();
            BigDecimal rateAccumulated = current.getValue();

            List<ConversionLink> links = conversionMap.getOrDefault(currentCurrency, Collections.emptyList());

            for (ConversionLink link : links) {

                BigDecimal rateUpToHere = rateAccumulated.multiply(link.conversionRate, PRECISION);
                if (link.toCurrency.equals(toCurrency)) {
                    return rateUpToHere.setScale(DECIMALS, RoundingMode.HALF_UP);
                }

                if(!alreadyConverted.contains(link.toCurrency)) {
                    alreadyConverted.add(link.toCurrency);
                    pendingConversions.add(new AbstractMap.SimpleEntry<>(currentCurrency, rateUpToHere));
                }
            }
        }
        return BigDecimal.valueOf(-1);
    }

    static BigDecimal convert(List<Object[]> rates, String fromCurrency, String toCurrency) {
        Map<String, List<ConversionLink>> conversionMap = buildConversionMap(rates);
        return findConversionRate(conversionMap, fromCurrency, toCurrency);
    }
    
    public static void main(String[] args) {
        List<Object[]> rates = new ArrayList<>();
        rates.add(new Object[]{"USD", "JPY", 110});
        rates.add(new Object[]{"USD", "AUD", 1.45});
        rates.add(new Object[]{"JPY", "GBP", 0.0070});

        System.out.println("GBP → AUD : " + convert(rates, "GBP", "AUD")); // 1.8909
        System.out.println("USD → GBP : " + convert(rates, "USD", "GBP")); // 0.7700
        System.out.println("AUD → JPY : " + convert(rates, "AUD", "JPY")); // 75.8621
        System.out.println("USD → USD : " + convert(rates, "USD", "USD")); // 1
        System.out.println("EUR → USD : " + convert(rates, "EUR", "USD")); // -1
    }
}