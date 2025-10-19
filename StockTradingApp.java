package codealpha;
import java.util.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class StockTradingApp {
    // ---- Models ----
    static class Stock {
        String symbol;
        String name;
        double price;

        Stock(String symbol, String name, double price) {
            this.symbol = symbol;
            this.name = name;
            this.price = price;
        }

        @Override
        public String toString() {
            return String.format("%-6s %-20s %8.2f", symbol, name, price);
        }
    }

    static class Transaction {
        enum Type { BUY, SELL }
        Type type;
        String symbol;
        int quantity;
        double pricePerShare;
        LocalDateTime timestamp;

        Transaction(Type type, String symbol, int quantity, double pricePerShare) {
            this.type = type; this.symbol = symbol; this.quantity = quantity;
            this.pricePerShare = pricePerShare; this.timestamp = LocalDateTime.now();
        }

        @Override
        public String toString() {
            return String.format("%s %s x%d @ %.2f on %s",
                type, symbol, quantity, pricePerShare,
                timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        }
    }

    static class Portfolio {
        Map<String, Integer> holdings = new HashMap<>(); // symbol -> qty
        double cash;

        Portfolio(double initialCash) { this.cash = initialCash; }

        void add(String symbol, int qty) { holdings.put(symbol, holdings.getOrDefault(symbol,0)+qty); }
        boolean remove(String symbol, int qty) {
            int have = holdings.getOrDefault(symbol,0);
            if (have < qty) return false;
            if (have == qty) holdings.remove(symbol); else holdings.put(symbol, have-qty);
            return true;
        }

        double portfolioValue(Map<String, Stock> market) {
            double total=0;
            for (Map.Entry<String,Integer> e: holdings.entrySet()) {
                Stock s = market.get(e.getKey());
                if (s!=null) total += s.price * e.getValue();
            }
            return total;
        }
    }

    // ---- Market ----
    static class Market {
        Map<String, Stock> stocks = new LinkedHashMap<>();
        Random rnd = new Random();

        Market() {
            // seed some example stocks
            addStock(new Stock("INFY", "Infosys Ltd", 1500.0));
            addStock(new Stock("TCS",  "Tata Consultancy", 3300.0));
            addStock(new Stock("RELI", "Reliance Ind.", 2400.0));
            addStock(new Stock("HDFC", "HDFC Bank", 1600.0));
            addStock(new Stock("ICIC", "ICICI Bank", 950.0));
        }

        void addStock(Stock s) { stocks.put(s.symbol, s); }

        void displayMarket() {
            System.out.println(String.format("%-6s %-20s %8s","SYM","NAME","PRICE"));
            System.out.println("----------------------------------------");
            for (Stock s : stocks.values()) System.out.println(s);
        }

        Stock get(String symbol) { return stocks.get(symbol); }

        // simulate small random price changes
        void updatePrices() {
            for (Stock s : stocks.values()) {
                double changePct = (rnd.nextDouble() - 0.5) * 0.04; // -2%..+2%
                s.price = Math.max(1.0, s.price * (1 + changePct));
            }
        }
    }

    // ---- Application ----
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Market market = new Market();
        Portfolio portfolio = new Portfolio(100000.0); // starting cash
        List<Transaction> history = new ArrayList<>();

        System.out.println("=== Simple Stock Trading Platform ===");
        boolean running = true;

        while (running) {
            System.out.println("\nMenu: 1) Show Market  2) Buy  3) Sell  4) Portfolio  5) History  6) Simulate Market  0) Exit");
            System.out.print("Choose: ");
            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1":
                    market.displayMarket();
                    break;

                case "2": { // Buy
                    System.out.print("Enter symbol to BUY: ");
                    String sym = sc.nextLine().trim().toUpperCase();
                    Stock s = market.get(sym);
                    if (s == null) { System.out.println("Symbol not found."); break; }
                    System.out.print("Quantity: ");
                    int q = Integer.parseInt(sc.nextLine().trim());
                    double cost = q * s.price;
                    if (q <= 0) { System.out.println("Enter positive quantity."); break; }
                    if (portfolio.cash >= cost) {
                        portfolio.cash -= cost;
                        portfolio.add(sym, q);
                        history.add(new Transaction(Transaction.Type.BUY, sym, q, s.price));
                        System.out.printf("Bought %d of %s for %.2f (remaining cash: %.2f)%n", q, sym, cost, portfolio.cash);
                    } else {
                        System.out.println("Insufficient cash.");
                    }
                    break;
                }

                case "3": { // Sell
                    System.out.print("Enter symbol to SELL: ");
                    String sym = sc.nextLine().trim().toUpperCase();
                    Stock s = market.get(sym);
                    if (s == null) { System.out.println("Symbol not found."); break; }
                    System.out.print("Quantity: ");
                    int q = Integer.parseInt(sc.nextLine().trim());
                    int have = portfolio.holdings.getOrDefault(sym,0);
                    if (q <= 0) { System.out.println("Enter positive quantity."); break; }
                    if (have >= q) {
                        double proceeds = q * s.price;
                        boolean ok = portfolio.remove(sym, q);
                        if (!ok) { System.out.println("Sell failed."); break; }
                        portfolio.cash += proceeds;
                        history.add(new Transaction(Transaction.Type.SELL, sym, q, s.price));
                        System.out.printf("Sold %d of %s for %.2f (cash: %.2f)%n", q, sym, proceeds, portfolio.cash);
                    } else {
                        System.out.printf("Not enough holdings. You have %d.%n", have);
                    }
                    break;
                }

                case "4": { // Portfolio summary
                    System.out.println("=== Portfolio ===");
                    System.out.printf("Cash: %.2f%n", portfolio.cash);
                    System.out.println("Holdings:");
                    System.out.println(String.format("%-6s %-10s %-10s","SYM","QTY","VALUE"));
                    for (Map.Entry<String,Integer> e : portfolio.holdings.entrySet()) {
                        Stock s = market.get(e.getKey());
                        if (s != null) {
                            System.out.printf("%-6s %-10d %-10.2f%n", e.getKey(), e.getValue(), e.getValue()*s.price);
                        } else {
                            System.out.printf("%-6s %-10d %-10s%n", e.getKey(), e.getValue(), "N/A");
                        }
                    }
                    System.out.printf("Total Market Value: %.2f%n", portfolio.portfolioValue(market.stocks));
                    break;
                }

                case "5": // Transaction history
                    System.out.println("=== Transaction History ===");
                    if (history.isEmpty()) System.out.println("No transactions yet.");
                    else history.forEach(t -> System.out.println(t));
                    break;

                case "6": // simulate market move
                    market.updatePrices();
                    System.out.println("Market prices updated (simulation).");
                    break;

                case "0":
                    running = false;
                    break;

                default:
                    System.out.println("Invalid option.");
            }
        }

        System.out.println("Goodbye!");
        sc.close();
    }
}
