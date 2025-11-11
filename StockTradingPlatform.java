import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Simple Stock Trading Platform - Beginner friendly
 *
 * Features:
 * - Market with a set of Stocks (simulated prices which can be updated)
 * - User account with cash balance, Portfolio, and Transaction history
 * - Buy / Sell operations with checks
 * - Portfolio valuation and unrealized P/L calculation
 * - Save / Load user data (serialization)
 *
 * To run:
 * javac StockTradingPlatform.java
 * java StockTradingPlatform
 */
public class StockTradingPlatform {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Market market = Market.createSampleMarket(); // initial market
        User user = null;

        System.out.println("=== Welcome to CodeAlpha - Simple Stock Trading Simulator ===");
        System.out.print("Enter your username (will be used to save/load data): ");
        String username = sc.nextLine().trim();
        // Try load first
        user = Storage.loadUser(username);
        if (user != null) {
            System.out.println("Loaded user: " + user.getName() + " | Cash balance: ₹" + Format.money(user.getCash()));
        } else {
            System.out.print("No saved data found. Enter initial deposit (cash) to create new account (e.g., 10000): ");
            double cash = safeReadDouble(sc);
            user = new User(username, cash);
            System.out.println("Account created for " + username + " with ₹" + Format.money(cash));
        }

        boolean running = true;

        while (running) {
            System.out.println("\n----- MAIN MENU -----");
            System.out.println("1. Show Market Data");
            System.out.println("2. Update Market Prices (simulate)");
            System.out.println("3. View Portfolio");
            System.out.println("4. Buy Stock");
            System.out.println("5. Sell Stock");
            System.out.println("6. View Transaction History");
            System.out.println("7. Save Account");
            System.out.println("8. Load Account");
            System.out.println("9. Exit");
            System.out.print("Choose an option (1-9): ");

            int choice = safeReadInt(sc);
            switch (choice) {
                case 1:
                    market.displayMarket();
                    break;
                case 2:
                    System.out.print("How many steps of simulation? (e.g., 1): ");
                    int steps = safeReadInt(sc);
                    market.simulatePriceChanges(steps);
                    System.out.println("Market updated.");
                    break;
                case 3:
                    user.getPortfolio().printPortfolio(market);
                    break;
                case 4:
                    market.displayMarket();
                    System.out.print("Enter stock symbol to BUY: ");
                    String buySymbol = sc.nextLine().trim().toUpperCase();
                    Stock buyStock = market.getStock(buySymbol);
                    if (buyStock == null) {
                        System.out.println("Stock symbol not found.");
                        break;
                    }
                    System.out.print("Enter quantity to buy (integer): ");
                    int buyQty = safeReadInt(sc);
                    user.buy(buyStock, buyQty);
                    break;
                case 5:
                    user.getPortfolio().printHoldings();
                    System.out.print("Enter stock symbol to SELL: ");
                    String sellSymbol = sc.nextLine().trim().toUpperCase();
                    Stock sellStock = market.getStock(sellSymbol);
                    if (sellStock == null) {
                        System.out.println("Stock symbol not found.");
                        break;
                    }
                    System.out.print("Enter quantity to sell (integer): ");
                    int sellQty = safeReadInt(sc);
                    user.sell(sellStock, sellQty);
                    break;
                case 6:
                    user.printTransactions();
                    break;
                case 7:
                    Storage.saveUser(user);
                    break;
                case 8:
                    System.out.print("Enter username to load: ");
                    String loadName = sc.nextLine().trim();
                    User loaded = Storage.loadUser(loadName);
                    if (loaded != null) {
                        user = loaded;
                        System.out.println("Loaded user: " + user.getName() + " | Cash: ₹" + Format.money(user.getCash()));
                    } else {
                        System.out.println("No saved data found for " + loadName);
                    }
                    break;
                case 9:
                    System.out.println("Saving before exit...");
                    Storage.saveUser(user);
                    System.out.println("Goodbye!");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }

        sc.close();
    }

    // safe read helpers to avoid exceptions due to bad input
    private static double safeReadDouble(Scanner sc) {
        while (true) {
            String line = sc.nextLine().trim();
            try {
                return Double.parseDouble(line);
            } catch (NumberFormatException e) {
                System.out.print("Invalid number. Please enter again: ");
            }
        }
    }

    private static int safeReadInt(Scanner sc) {
        while (true) {
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.print("Invalid integer. Please enter again: ");
            }
        }
    }
}

/* =========================
   Domain classes start here
   ========================= */

/** Simple utility for pretty formatting */
class Format {
    public static String money(double d) {
        return String.format("%.2f", d);
    }
}

/** Stock represents a tradable equity with a symbol and current price */
class Stock implements Serializable {
    private static final long serialVersionUID = 1L;
    private String symbol;
    private String name;
    private double price; // current price

    public Stock(String symbol, String name, double price) {
        this.symbol = symbol.toUpperCase();
        this.name = name;
        this.price = price;
    }

    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public void setPrice(double newPrice) { this.price = newPrice; }

    @Override
    public String toString() {
        return symbol + " (" + name + ") - ₹" + Format.money(price);
    }
}

/** Market holds available stocks and can simulate price changes */
class Market {
    private HashMap<String, Stock> stocks;
    private Random rnd = new Random();

    public Market() {
        stocks = new HashMap<>();
    }

    public void addStock(Stock s) {
        stocks.put(s.getSymbol(), s);
    }

    public Stock getStock(String symbol) {
        if (symbol == null) return null;
        return stocks.get(symbol.toUpperCase());
    }

    public void displayMarket() {
        System.out.println("\n--- Market Data ---");
        System.out.printf("%-8s %-25s %10s\n", "Symbol", "Name", "Price (₹)");
        System.out.println("---------------------------------------------------");
        for (Stock s : stocks.values()) {
            System.out.printf("%-8s %-25s %10s\n", s.getSymbol(), s.getName(), Format.money(s.getPrice()));
        }
    }

    /** Simulate small random price changes for each stock for 'steps' iterations */
    public void simulatePriceChanges(int steps) {
        for (int step = 0; step < steps; step++) {
            for (Stock s : stocks.values()) {
                double changePercent = (rnd.nextDouble() * 2 - 1) * 0.05; // -5% to +5%
                double newPrice = s.getPrice() * (1 + changePercent);
                if (newPrice < 1) newPrice = 1; // minimum floor
                s.setPrice(roundTwoDecimal(newPrice));
            }
        }
    }

    private double roundTwoDecimal(double d) {
        return Math.round(d * 100.0) / 100.0;
    }

    /** Create sample market with a few stocks */
    public static Market createSampleMarket() {
        Market m = new Market();
        m.addStock(new Stock("INFY", "Infosys Ltd", 1800.00));
        m.addStock(new Stock("TCS", "Tata Consultancy", 3400.00));
        m.addStock(new Stock("RELI", "Reliance Ind.", 2600.00));
        m.addStock(new Stock("HDFCBANK", "HDFC Bank", 1600.00));
        m.addStock(new Stock("ICICI", "ICICI Bank", 940.50));
        m.addStock(new Stock("TATAMOTORS", "Tata Motors", 480.25));
        m.addStock(new Stock("HINDUNILVR", "Hindustan Unilever", 2150.75));
        return m;
    }
}

/** A single holding inside portfolio for bookkeeping */
class Holding implements Serializable {
    private static final long serialVersionUID = 1L;
    int quantity;
    double totalCost; // sum of (qty * price) for purchases minus cost removed on sells

    public Holding(int quantity, double totalCost) {
        this.quantity = quantity;
        this.totalCost = totalCost;
    }

    public double averageCost() {
        if (quantity == 0) return 0.0;
        return totalCost / quantity;
    }

    @Override
    public String toString() {
        return "Qty: " + quantity + ", AvgCost: ₹" + Format.money(averageCost()) + ", Invested: ₹" + Format.money(totalCost);
    }
}

/** Portfolio keeps holdings and provides valuation methods */
class Portfolio implements Serializable {
    private static final long serialVersionUID = 1L;
    private HashMap<String, Holding> holdings; // symbol -> holding

    public Portfolio() {
        holdings = new HashMap<>();
    }

    public void buy(String symbol, int qty, double price) {
        Holding h = holdings.get(symbol);
        double cost = qty * price;
        if (h == null) {
            holdings.put(symbol, new Holding(qty, cost));
        } else {
            h.totalCost += cost;
            h.quantity += qty;
        }
    }

    /** Sell returns true if sell successful and updates holdings */
    public boolean sell(String symbol, int qty, double price) {
        Holding h = holdings.get(symbol);
        if (h == null || h.quantity < qty) return false;
        double costReduction = h.averageCost() * qty; // reduce invested cost by average cost of sold shares
        h.quantity -= qty;
        h.totalCost -= costReduction;
        if (h.quantity == 0) {
            holdings.remove(symbol);
        }
        return true;
    }

    public int getQuantity(String symbol) {
        Holding h = holdings.get(symbol);
        return (h == null) ? 0 : h.quantity;
    }

    public double getTotalInvested(String symbol) {
        Holding h = holdings.get(symbol);
        return (h == null) ? 0.0 : h.totalCost;
    }

    public Map<String, Holding> getHoldingsMap() {
        return Collections.unmodifiableMap(holdings);
    }

    /** Calculate portfolio market value using current Market prices */
    public double marketValue(Market market) {
        double total = 0.0;
        for (Map.Entry<String, Holding> e : holdings.entrySet()) {
            Stock s = market.getStock(e.getKey());
            if (s != null) total += e.getValue().quantity * s.getPrice();
        }
        return total;
    }

    public void printHoldings() {
        System.out.println("\n--- Holdings ---");
        if (holdings.isEmpty()) {
            System.out.println("No holdings.");
            return;
        }
        System.out.printf("%-10s %-12s %-15s\n", "Symbol", "Quantity", "Avg Cost / Invested");
        System.out.println("------------------------------------------------");
        for (Map.Entry<String, Holding> e : holdings.entrySet()) {
            System.out.printf("%-10s %-12d %-15s\n", e.getKey(), e.getValue().quantity, e.getValue().toString());
        }
    }

    public void printPortfolio(Market market) {
        System.out.println("\n--- Portfolio Summary ---");
        if (holdings.isEmpty()) {
            System.out.println("You have no stocks in your portfolio.");
            return;
        }
        System.out.printf("%-10s %-8s %-12s %-12s %-12s\n", "Symbol", "Qty", "AvgCost", "MktPrice", "Unrealized P/L");
        System.out.println("---------------------------------------------------------------------");
        double totalMarket = 0.0;
        double totalInvested = 0.0;
        for (Map.Entry<String, Holding> e : holdings.entrySet()) {
            String sym = e.getKey();
            Holding h = e.getValue();
            Stock s = market.getStock(sym);
            double mkt = (s == null) ? 0.0 : s.getPrice();
            double invested = h.totalCost;
            double mvalue = h.quantity * mkt;
            double upl = mvalue - invested;
            totalMarket += mvalue;
            totalInvested += invested;
            System.out.printf("%-10s %-8d %-12s %-12s %-12s\n",
                    sym,
                    h.quantity,
                    "₹" + Format.money(h.averageCost()),
                    "₹" + Format.money(mkt),
                    "₹" + Format.money(upl));
        }
        System.out.println("---------------------------------------------------------------------");
        System.out.println("Total Invested: ₹" + Format.money(totalInvested));
        System.out.println("Total Market Value: ₹" + Format.money(totalMarket));
        System.out.println("Total Unrealized P/L: ₹" + Format.money(totalMarket - totalInvested));
    }
}

/** Transaction record */
class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;
    enum Type { BUY, SELL }
    private Type type;
    private String symbol;
    private int quantity;
    private double price; // trade price per share
    private LocalDateTime timestamp;

    public Transaction(Type type, String symbol, int quantity, double price) {
        this.type = type;
        this.symbol = symbol.toUpperCase();
        this.quantity = quantity;
        this.price = price;
        this.timestamp = LocalDateTime.now();
    }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return "[" + timestamp.format(fmt) + "] " + type + " " + quantity + " x " + symbol + " @ ₹" + Format.money(price);
    }
}

/** User holds cash, portfolio and transaction history */
class User implements Serializable {
    private static final long serialVersionUID = 1L;
    private String name;
    private double cash;
    private Portfolio portfolio;
    private ArrayList<Transaction> transactions;

    public User(String name, double initialCash) {
        this.name = name;
        this.cash = initialCash;
        this.portfolio = new Portfolio();
        this.transactions = new ArrayList<>();
    }

    public String getName() { return name; }
    public double getCash() { return cash; }
    public Portfolio getPortfolio() { return portfolio; }

    public void buy(Stock stock, int qty) {
        if (qty <= 0) {
            System.out.println("Quantity should be positive.");
            return;
        }
        double cost = qty * stock.getPrice();
        if (cost > cash) {
            System.out.println("Insufficient funds. Cost: ₹" + Format.money(cost) + " | Cash: ₹" + Format.money(cash));
            return;
        }
        cash -= cost;
        portfolio.buy(stock.getSymbol(), qty, stock.getPrice());
        Transaction t = new Transaction(Transaction.Type.BUY, stock.getSymbol(), qty, stock.getPrice());
        transactions.add(t);
        System.out.println("Bought " + qty + " of " + stock.getSymbol() + " at ₹" + Format.money(stock.getPrice()) + ". Remaining cash: ₹" + Format.money(cash));
    }

    public void sell(Stock stock, int qty) {
        if (qty <= 0) {
            System.out.println("Quantity should be positive.");
            return;
        }
        int held = portfolio.getQuantity(stock.getSymbol());
        if (held < qty) {
            System.out.println("You do not have enough shares to sell. Held: " + held);
            return;
        }
        double proceeds = qty * stock.getPrice();
        boolean success = portfolio.sell(stock.getSymbol(), qty, stock.getPrice());
        if (!success) {
            System.out.println("Sell failed (internal error).");
            return;
        }
        cash += proceeds;
        Transaction t = new Transaction(Transaction.Type.SELL, stock.getSymbol(), qty, stock.getPrice());
        transactions.add(t);
        System.out.println("Sold " + qty + " of " + stock.getSymbol() + " at ₹" + Format.money(stock.getPrice()) + ". New cash: ₹" + Format.money(cash));
    }

    public void printTransactions() {
        System.out.println("\n--- Transaction History ---");
        if (transactions.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        for (Transaction t : transactions) {
            System.out.println(t);
        }
    }
}

/** Storage - simple serialization to save/load User */
class Storage {
    private static final String DATA_FOLDER = "trading_data";

    static {
        File dir = new File(DATA_FOLDER);
        if (!dir.exists()) dir.mkdir();
    }

    public static void saveUser(User user) {
        String filename = DATA_FOLDER + File.separator + "user_" + user.getName() + ".ser";
        try (FileOutputStream fos = new FileOutputStream(filename);
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(user);
            System.out.println("Saved user to: " + filename);
        } catch (IOException e) {
            System.out.println("Error saving user: " + e.getMessage());
        }
    }

    public static User loadUser(String username) {
        String filename = DATA_FOLDER + File.separator + "user_" + username + ".ser";
        File f = new File(filename);
        if (!f.exists()) return null;
        try (FileInputStream fis = new FileInputStream(filename);
             ObjectInputStream ois = new ObjectInputStream(fis)) {
            return (User) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Error loading user: " + e.getMessage());
            return null;
        }
    }
}
