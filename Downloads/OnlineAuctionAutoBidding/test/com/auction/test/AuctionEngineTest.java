package com.auction.test;

import com.auction.engine.AuctionFilters;
import com.auction.engine.AuctionHouse;
import com.auction.exception.AuctionEndedException;
import com.auction.exception.BidTooLowException;
import com.auction.exception.DataFileException;
import com.auction.exception.InsufficientDepositException;
import com.auction.exception.InvalidBidException;
import com.auction.io.AuctionFileService;
import com.auction.model.AntiqueItem;
import com.auction.model.AuctionItem;
import com.auction.model.AuctionSettlement;
import com.auction.model.Bid;
import com.auction.model.BidMode;
import com.auction.model.BidOutcome;
import com.auction.model.Bidder;
import com.auction.model.ElectronicsItem;
import com.auction.model.Money;
import com.auction.model.RealEstateItem;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Dependency-free tests. Run: ant test (NetBeans: Test Project) or bash scripts/run-tests.sh */
public final class AuctionEngineTest {
    private static int checks;
    private static int failures;

    @FunctionalInterface
    private interface Scenario {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        run("category rules", AuctionEngineTest::categoryRules);
        run("manual bid validation", AuctionEngineTest::manualValidation);
        run("outbid releases deposit", AuctionEngineTest::outbidReleasesDeposit);
        run("proxy answers a manual bid", AuctionEngineTest::proxyAnswersManual);
        run("higher ceiling always wins", AuctionEngineTest::higherCeilingWins);
        run("ties go to the earlier commitment", AuctionEngineTest::ties);
        run("proxy uses its full ceiling", AuctionEngineTest::lastPartialIncrement);
        run("huge ceilings resolve at once", AuctionEngineTest::hugeCeilings);
        run("insufficient funds change nothing", AuctionEngineTest::insufficientFunds);
        run("leader updates ceiling", AuctionEngineTest::leaderUpdatesCeiling);
        run("wallet shared across auctions", AuctionEngineTest::sharedWallet);
        run("settlement happens once", AuctionEngineTest::settlement);
        run("expiry", AuctionEngineTest::expiry);
        run("random operations keep invariants", AuctionEngineTest::randomInvariants);
        run("concurrent bidding", AuctionEngineTest::concurrency);
        run("fault-tolerant CSV", AuctionEngineTest::faultTolerantCsv);
        run("missing or unusable input", AuctionEngineTest::unusableInput);
        run("bid history restore", AuctionEngineTest::historyRestore);
        run("report export", AuctionEngineTest::report);
        run("ids, filters, notifier, money", AuctionEngineTest::miscellaneous);
        System.out.println();
        System.out.println("النتيجة: " + (checks - failures) + "/" + checks + " فحصاً ناجحاً، "
                + failures + " فاشلاً.");
        if (failures > 0) System.exit(1);
    }

    // ------------------------------------------------------------------ bidding

    private static void categoryRules() {
        AuctionItem electronics = electronics("E", "1000");
        AuctionItem antique = new AntiqueItem("A", "a", "", money("1000"), later());
        AuctionItem land = new RealEstateItem("R", "r", "", money("100000"), later());
        rules(electronics, "1000", "20.00", "30.00", "10.00");
        rules(antique, "1000", "50.00", "50.00", "25.00");
        rules(land, "100000", "1000.00", "2000.00", "1500.00");
        same("electronics floor", "5.00", electronics.minimumIncrement(money("100")));
        same("antique floor", "10.00", antique.minimumIncrement(money("100")));
        same("real estate floor", "100.00", land.minimumIncrement(money("5000")));
    }

    private static void rules(AuctionItem item, String price, String step, String commission,
                              String insurance) {
        same(item.getCategoryLabel() + " increment", step, item.minimumIncrement(money(price)));
        same(item.getCategoryLabel() + " commission", commission, item.calculateCommission(money(price)));
        same(item.getCategoryLabel() + " insurance", insurance, item.calculateInsurance(money(price)));
    }

    private static void manualValidation() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        fails("below minimum", BidTooLowException.class,
                () -> house.placeManualBid("X", "A", money("1019.99")));
        for (String bad : new String[]{"0", "-5", "1100.001", "1E+50"}) {
            fails("amount " + bad, InvalidBidException.class,
                    () -> house.placeManualBid("X", "A", money(bad)));
        }
        fails("null amount", InvalidBidException.class, () -> house.placeManualBid("X", "A", null));
        same("price untouched", "1000.00", price(house));
        same("nothing reserved", "0.00", reserved(house, "A"));
        check("exact minimum accepted", house.placeManualBid("X", "A", money("1020")).leading());
        fails("bidding against yourself", InvalidBidException.class,
                () -> house.placeManualBid("X", "A", money("1100")));
        fails("unknown auction", IllegalArgumentException.class,
                () -> house.placeManualBid("NOPE", "A", money("1100")));
        fails("unknown bidder", IllegalArgumentException.class,
                () -> house.placeManualBid("X", "NOPE", money("1100")));
    }

    private static void outbidReleasesDeposit() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.placeManualBid("X", "A", money("1100"));
        house.placeManualBid("X", "B", money("1200"));
        same("old leader released", "0.00", reserved(house, "A"));
        same("new leader holds price plus insurance", "1212.00", reserved(house, "B"));
    }

    private static void proxyAnswersManual() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.enableAutoBidding("X", "A", money("1500"));
        same("first proxy bid is the minimum", "1020.00", price(house));
        BidOutcome outcome = house.placeManualBid("X", "B", money("1100"));
        check("challenger told it is outbid", !outcome.leading());
        same("one increment above challenger", "1122.00", price(house));
        check("history: auto, manual, auto", house.getBidHistory("X").size() == 3);
        same("challenger holds nothing", "0.00", reserved(house, "B"));
        same("proxy holds its ceiling", "1515.00", reserved(house, "A"));
        check("exceeding the ceiling wins", house.placeManualBid("X", "B", money("1600")).leading());
        same("beaten proxy released", "0.00", reserved(house, "A"));
    }

    private static void higherCeilingWins() throws Exception {
        int wrong = 0;
        int cases = 0;
        for (int first = 1100; first <= 1900; first += 10) {
            for (int second = 1100; second <= 1900; second += 10) {
                AuctionHouse<AuctionItem> house = house("1000");
                house.enableAutoBidding("X", "A", money("" + first));
                house.enableAutoBidding("X", "B", money("" + second));
                AuctionItem item = house.findAuction("X").orElseThrow();
                String winner = second > first ? "B" : "A";
                BigDecimal top = money("" + Math.max(first, second));
                BigDecimal low = money("" + Math.min(first, second));
                BigDecimal expected = top.min(low.add(item.minimumIncrement(low)));
                String loser = winner.equals("A") ? "B" : "A";
                cases++;
                if (!winner.equals(item.getHighestBidderId())
                        || item.getCurrentPrice().compareTo(expected) != 0
                        || reserved(house, loser).signum() != 0) wrong++;
            }
        }
        check(cases + " ceiling pairs: correct winner, price and deposits", wrong == 0);
    }

    private static void ties() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.enableAutoBidding("X", "A", money("1500"));
        check("equal ceiling does not take the lead",
                !house.enableAutoBidding("X", "B", money("1500")).leading());
        same("price rises to the shared ceiling", "1500.00", price(house));
        same("later bidder holds nothing", "0.00", reserved(house, "B"));
        AuctionHouse<AuctionItem> other = house("1000");
        other.enableAutoBidding("X", "A", money("1500"));
        check("manual equal to ceiling loses to the earlier proxy",
                !other.placeManualBid("X", "B", money("1500")).leading());
        same("price equals the ceiling", "1500.00", price(other));
    }

    private static void lastPartialIncrement() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.enableAutoBidding("X", "A", money("1600"));
        check("1590 cannot beat a 1600 ceiling",
                !house.placeManualBid("X", "B", money("1590")).leading());
        same("proxy stops exactly at its ceiling", "1600.00", price(house));
    }

    private static void hugeCeilings() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.registerBidder(bidder("P", "999999999"));
        house.registerBidder(bidder("Q", "999999999"));
        house.enableAutoBidding("X", "P", money("900000000"));
        house.enableAutoBidding("X", "Q", money("800000000"));
        check("three history entries, no bidding loop", house.getBidHistory("X").size() == 3);
        same("second price plus increment", "816000000.00", price(house));
    }

    private static void insufficientFunds() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.enableAutoBidding("X", "A", money("2000"));
        house.registerBidder(bidder("P", "1200"));
        fails("manual without funds", InsufficientDepositException.class,
                () -> house.placeManualBid("X", "P", money("1500")));
        fails("losing ceiling without funds cannot inflate the price",
                InsufficientDepositException.class,
                () -> house.enableAutoBidding("X", "P", money("1500")));
        same("price unchanged", "1020.00", price(house));
        check("history unchanged", house.getBidHistory("X").size() == 1);
    }

    private static void leaderUpdatesCeiling() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.enableAutoBidding("X", "A", money("1500"));
        house.enableAutoBidding("X", "A", money("1020"));
        same("lowering to current price frees funds", "1030.20", reserved(house, "A"));
        house.enableAutoBidding("X", "A", money("2000"));
        same("raising reserves more", "2020.00", reserved(house, "A"));
        same("price does not move", "1020.00", price(house));
        fails("below current price", BidTooLowException.class,
                () -> house.enableAutoBidding("X", "A", money("1000")));
        fails("beyond balance", InsufficientDepositException.class,
                () -> house.enableAutoBidding("X", "A", money("500000")));
        house.placeManualBid("X", "B", money("1900"));
        same("old ceiling still active", "1938.00", price(house));
    }

    private static void sharedWallet() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.registerAuction(electronics("Y", "1000"));
        house.registerBidder(bidder("P", "2000"));
        house.enableAutoBidding("X", "P", money("1500"));
        fails("deposit on X limits Y", InsufficientDepositException.class,
                () -> house.placeManualBid("Y", "P", money("1020")));
    }

    // ------------------------------------------------------------------ closing

    private static void settlement() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        house.placeManualBid("X", "A", money("1100"));
        AuctionSettlement result = house.closeAuction("X");
        same("commission", "33.00", result.getCommission());
        same("insurance", "11.00", result.getInsurance());
        same("buyer total", "1111.00", result.getBuyerTotal());
        same("seller net", "1067.00", result.getSellerNet());
        same("buyer charged", "98889.00", house.walletOf("A").balance());
        same("nothing left reserved", "0.00", reserved(house, "A"));
        fails("second close", AuctionEndedException.class, () -> house.closeAuction("X"));
        fails("bid after close", AuctionEndedException.class,
                () -> house.placeManualBid("X", "B", money("1500")));
        same("no double charge", "98889.00", house.walletOf("A").balance());
        AuctionHouse<AuctionItem> unsold = house("1000");
        check("no bids, no winner", !unsold.closeAuction("X").hasWinner());
    }

    private static void expiry() throws Exception {
        TestClock clock = new TestClock();
        AuctionHouse<AuctionItem> house = new AuctionHouse<>(clock);
        house.registerAuction(new ElectronicsItem("X", "x", "", money("1000"),
                LocalDateTime.now(clock).plusMinutes(10)));
        house.registerBidder(bidder("A", "100000"));
        house.registerBidder(bidder("B", "100000"));
        house.placeManualBid("X", "A", money("1100"));
        check("nothing to settle yet", house.closeExpiredAuctions().isEmpty());
        clock.advance(Duration.ofMinutes(10));
        fails("bid at end time", AuctionEndedException.class,
                () -> house.placeManualBid("X", "B", money("1500")));
        fails("proxy at end time", AuctionEndedException.class,
                () -> house.enableAutoBidding("X", "B", money("1500")));
        check("expired auction settled", house.closeExpiredAuctions().size() == 1);
        check("settled only once", house.closeExpiredAuctions().isEmpty());
        same("winner charged", "98889.00", house.walletOf("A").balance());
    }

    /** 20000 random requests checked against an independent record of who committed what. */
    private static void randomInvariants() throws Exception {
        Random random = new Random(2026);
        int violations = 0;
        int leads = 0;
        int outbids = 0;
        for (int round = 0; round < 200; round++) {
            AuctionHouse<AuctionItem> house = new AuctionHouse<>();
            house.registerAuction(electronics("E", "1000"));
            house.registerAuction(new AntiqueItem("A", "a", "", money("850"), later()));
            house.registerAuction(new RealEstateItem("R", "r", "", money("5000"), later()));
            for (int i = 1; i <= 4; i++) house.registerBidder(bidder("B" + i, "30000"));
            Map<String, BigDecimal> ceilings = new HashMap<>();
            for (int step = 0; step < 100; step++) {
                AuctionItem item = house.getAuctions().get(random.nextInt(3));
                String who = "B" + (1 + random.nextInt(4));
                BigDecimal before = item.getCurrentPrice();
                String leader = item.getHighestBidderId();
                BigDecimal rival = ceilings.get(item.getId());
                BigDecimal amount = item.minimumNextBid()
                        .add(money("" + (random.nextInt(2000) - 100)));
                boolean auto = random.nextBoolean();
                int logged = house.getBidHistory(item.getId()).size();
                try {
                    BidOutcome outcome = auto ? house.enableAutoBidding(item.getId(), who, amount)
                            : house.placeManualBid(item.getId(), who, amount);
                    if (outcome.leading()) leads++;
                    else outbids++;
                    if (outcome.leading()) {
                        if (rival != null && !who.equals(leader) && amount.compareTo(rival) <= 0) violations++;
                        if (auto) ceilings.put(item.getId(), amount);
                        else ceilings.remove(item.getId());
                    } else if (rival == null || amount.compareTo(rival) > 0) {
                        violations++;
                    }
                } catch (InvalidBidException | InsufficientDepositException rejected) {
                    if (house.getBidHistory(item.getId()).size() != logged
                            || item.getCurrentPrice().compareTo(before) != 0) violations++;
                }
                if (item.getCurrentPrice().compareTo(before) < 0) violations++;
                BigDecimal cap = ceilings.get(item.getId());
                if (cap != null && item.getCurrentPrice().compareTo(cap) > 0) violations++;
                violations += depositMismatches(house, ceilings);
            }
            BigDecimal paid = BigDecimal.ZERO;
            for (AuctionItem item : house.getAuctions()) {
                paid = paid.add(house.closeAuction(item.getId()).getBuyerTotal());
            }
            BigDecimal balances = BigDecimal.ZERO;
            for (Bidder bidder : house.getBidders()) {
                balances = balances.add(house.walletOf(bidder.getId()).balance());
                if (reserved(house, bidder.getId()).signum() != 0) violations++;
            }
            if (balances.add(paid).compareTo(money("120000")) != 0) violations++;
        }
        System.out.println("   accepted: " + leads + " leading, " + outbids + " outbid");
        check("random run is meaningful", leads > 1000 && outbids > 200);
        check("no invariant violations (found " + violations + ")", violations == 0);
    }

    private static int depositMismatches(AuctionHouse<AuctionItem> house,
                                         Map<String, BigDecimal> ceilings) {
        int mismatches = 0;
        for (Bidder bidder : house.getBidders()) {
            BigDecimal expected = house.getAuctions().stream()
                    .filter(item -> bidder.getId().equals(item.getHighestBidderId()))
                    .map(item -> item.buyerTotal(
                            ceilings.getOrDefault(item.getId(), item.getCurrentPrice())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (reserved(house, bidder.getId()).compareTo(expected) != 0
                    || house.walletOf(bidder.getId()).available().signum() < 0) mismatches++;
        }
        return mismatches;
    }

    private static void concurrency() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        for (int i = 0; i < 8; i++) house.registerBidder(bidder("T" + i, "999999999"));
        List<Thread> threads = new ArrayList<>();
        List<Throwable> unexpected = java.util.Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < 8; i++) {
            String who = "T" + i;
            boolean auto = i % 2 == 0;
            threads.add(new Thread(() -> {
                for (int step = 0; step < 60; step++) {
                    try {
                        BigDecimal next = house.findAuction("X").orElseThrow().minimumNextBid();
                        if (auto) house.enableAutoBidding("X", who, next.add(money("50")));
                        else house.placeManualBid("X", who, next);
                    } catch (InvalidBidException | InsufficientDepositException expected) {
                        // losing a race is normal
                    } catch (Throwable failure) {
                        unexpected.add(failure);
                    }
                }
            }));
        }
        threads.forEach(Thread::start);
        for (Thread thread : threads) thread.join();
        check("no unexpected errors " + unexpected, unexpected.isEmpty());
        List<Bid> history = house.getBidHistory("X");
        boolean ordered = true;
        for (int i = 1; i < history.size(); i++) {
            ordered &= history.get(i).getAmount().compareTo(history.get(i - 1).getAmount()) >= 0;
        }
        check("history never goes down", ordered);
        AuctionItem item = house.findAuction("X").orElseThrow();
        Bid last = history.get(history.size() - 1);
        check("last entry matches leader and price", last.getBidderId().equals(item.getHighestBidderId())
                && last.getAmount().compareTo(item.getCurrentPrice()) == 0);
        check("only the leader holds a deposit", house.getBidders().stream()
                .filter(bidder -> reserved(house, bidder.getId()).signum() > 0)
                .map(Bidder::getId).collect(Collectors.toList()).equals(List.of(item.getHighestBidderId())));
    }

    // ------------------------------------------------------------------ files

    private static final String HEADER = "id,type,title,description,openingPrice,durationMinutes\n";

    private static void faultTolerantCsv() throws Exception {
        Path root = project("\uFEFF" + HEADER                                      // line 1
                + "# comment\n"                                                     // 2
                + "G1,ELECTRONICS,\"a, b\",\"say \"\"hi\"\"\",100,60\n"             // 3
                + "G2,antique,t,d,100.50,60\n"                                      // 4
                + "B1,ELECTRONICS,\"open,d,100,60\n"                                // 5
                + "B2,ELECTRONICS,ti\"tle,d,100,60\n"                               // 6
                + "B3,ELECTRONICS,t,d,100\n"                                        // 7
                + "B4,CAR,t,d,100,60\n"                                             // 8
                + "B5,ELECTRONICS,t,d,-1,60\n"                                      // 9
                + "B6,ELECTRONICS,t,d,abc,60\n"                                     // 10
                + "B7,ELECTRONICS,t,d,100.999,60\n"                                 // 11
                + "B8,ELECTRONICS,t,d,1e999999999,60\n"                             // 12
                + "B9,ELECTRONICS,t,d,100,0\n"                                      // 13
                + "B10,ELECTRONICS,t,d,100,1.5\n"                                   // 14
                + "g1,ELECTRONICS,t,d,100,60\n"                                     // 15
                + ",ELECTRONICS,t,d,100,60\n");                                     // 16
        Files.write(root.resolve("data/input.csv"), new byte[]{'Z', ',', (byte) 0xC7, '\n'},
                java.nio.file.StandardOpenOption.APPEND);                           // 17
        Files.writeString(root.resolve("data/input.csv"), "G3,REAL_ESTATE,t,d,5000,60\n",
                java.nio.file.StandardOpenOption.APPEND);
        List<AuctionItem> items = new AuctionFileService(root).loadAuctions();
        check("3 valid rows survive, got " + items.size(), items.size() == 3);
        check("quoted comma and quotes", items.get(0).getTitle().equals("a, b")
                && items.get(0).getDescription().equals("say \"hi\""));
        String log = read(root, "error_log.txt");
        for (int line = 5; line <= 17; line++) {
            check("line " + line + " logged", log.contains("السطر " + line + " |"));
        }
        check("exception cause is preserved in the log", log.contains("NumberFormatException"));
    }

    private static void unusableInput() throws Exception {
        Path empty = Files.createTempDirectory("auction");
        fails("missing input", DataFileException.class,
                () -> new AuctionFileService(empty).loadAuctions());
        check("missing file is logged", read(empty, "error_log.txt").contains("DataFileException"));
        Path folder = Files.createTempDirectory("auction");
        Files.createDirectories(folder.resolve("data/input.csv"));
        fails("input is a folder", DataFileException.class,
                () -> new AuctionFileService(folder).loadAuctions());
        Path allBad = project(HEADER + "bad\n");
        fails("no valid rows", DataFileException.class,
                () -> new AuctionFileService(allBad).loadAuctions());
    }

    private static void historyRestore() throws Exception {
        Path root = project(HEADER + "X,ELECTRONICS,t,d,100,60\n");
        AuctionFileService files = new AuctionFileService(root);
        check("history file is optional", files.loadBidHistory().isEmpty());
        String past = LocalDateTime.now().minusDays(1).withNano(0).toString();
        Files.writeString(root.resolve("data/bid_history.csv"),
                "auctionId,bidderId,amount,mode,createdAt\n"
                + "X,B,130,MANUAL," + LocalDateTime.now().minusHours(1) + "\n"
                + "X,A,110,MANUAL," + past + "\n"
                + "X,A,200,AUTO," + past + "\n"
                + "X,A,oops,MANUAL," + past + "\n"
                + "X,A,200,MANUAL,yesterday\n");
        AuctionHouse<AuctionItem> house = new AuctionHouse<>();
        files.loadAuctions().forEach(house::registerAuction);
        house.registerBidder(bidder("A", "1000"));
        house.registerBidder(bidder("B", "1000"));
        List<Bid> bids = files.loadBidHistory();
        check("two valid rows, oldest first", bids.size() == 2 && bids.get(0).getBidderId().equals("A"));
        for (Bid bid : bids) house.restoreHistoricalBid(bid);
        check("leader restored", "B".equals(house.findAuction("X").orElseThrow().getHighestBidderId()));
        same("deposit restored", "131.30", reserved(house, "B"));
        fails("restoring the same row twice", InvalidBidException.class,
                () -> house.restoreHistoricalBid(bids.get(1)));
        fails("future timestamp", InvalidBidException.class, () -> house.restoreHistoricalBid(
                new Bid("X", "A", "A", money("500"), BidMode.MANUAL, LocalDateTime.now().plusDays(1))));
        check("bad history rows logged", read(root, "error_log.txt").contains("bid_history.csv"));
    }

    private static void report() throws Exception {
        Path root = project(HEADER + "X,ELECTRONICS,t,d,1000,60\n");
        AuctionFileService files = new AuctionFileService(root);
        AuctionHouse<AuctionItem> house = house("1000");
        house.placeManualBid("X", "A", money("1100"));
        house.closeAuction("X");
        files.writeReport(house);
        String text = read(root, "output.txt");
        check("report has price, total and net", text.contains("سعر البيع: 1100.00")
                && text.contains("1111.00") && text.contains("1067.00"));
        check("report has wallets", text.contains("98889.00"));
        try (Stream<Path> paths = Files.list(root.resolve("data"))) {
            check("no temporary files left", paths.noneMatch(p -> p.toString().endsWith(".tmp")));
        }
        Files.delete(root.resolve("data/output.txt"));
        Files.createDirectories(root.resolve("data/output.txt/blocker"));
        fails("unwritable report", DataFileException.class, () -> files.writeReport(house));
    }

    private static void miscellaneous() throws Exception {
        AuctionHouse<AuctionItem> house = house("1000");
        fails("duplicate auction", IllegalArgumentException.class,
                () -> house.registerAuction(electronics("x", "5")));
        fails("duplicate bidder", IllegalArgumentException.class,
                () -> house.registerBidder(bidder("a", "5")));
        check("lookup ignores case", house.findAuction(" x ").isPresent());
        house.registerBidder(bidder("B004", "5"));
        check("generated id skips used ones",
                !house.registerNewBidder("n", money("5")).getId().equals("B004"));
        Locale previous = Locale.getDefault();
        Locale.setDefault(new Locale("ar", "SA"));
        try {
            check("generated ids use ASCII digits under an Arabic locale",
                    house.registerNewBidder("n", money("5")).getId().matches("B[0-9]{3}"));
        } finally {
            Locale.setDefault(previous);
        }
        house.setBidNotifier(bid -> { throw new IllegalStateException("listener failure (expected)"); });
        check("listener failure keeps the bid", house.placeManualBid("x", "a", money("1100")).leading());
        check("has-bids filter", house.filterAuctions(AuctionFilters.hasBids()).size() == 1);
        check("price filter", house.filterAuctions(AuctionFilters.priceAtMost(money("1099"))).isEmpty());
        check("ending-soon filter", house.filterAuctions(
                AuctionFilters.endingWithin(Duration.ofHours(1), LocalDateTime.now())).isEmpty());
        same("Arabic-Indic digits still accepted", "1500", Money.parse("١٥٠٠"));
        fails("scientific notation", NumberFormatException.class, () -> Money.parse("1e9"));
    }

    // ------------------------------------------------------------------ helpers

    private static AuctionHouse<AuctionItem> house(String opening) {
        AuctionHouse<AuctionItem> house = new AuctionHouse<>();
        house.registerAuction(electronics("X", opening));
        house.registerBidder(bidder("A", "100000"));
        house.registerBidder(bidder("B", "100000"));
        return house;
    }

    private static ElectronicsItem electronics(String id, String opening) {
        return new ElectronicsItem(id, "item", "test", money(opening), later());
    }

    private static Bidder bidder(String id, String balance) {
        return new Bidder(id, id, money(balance));
    }

    private static LocalDateTime later() { return LocalDateTime.now().plusDays(1); }

    private static BigDecimal money(String value) { return new BigDecimal(value); }

    private static BigDecimal price(AuctionHouse<AuctionItem> house) {
        return house.findAuction("X").orElseThrow().getCurrentPrice();
    }

    private static BigDecimal reserved(AuctionHouse<AuctionItem> house, String bidderId) {
        return house.walletOf(bidderId).reserved();
    }

    private static Path project(String input) throws IOException {
        Path root = Files.createTempDirectory("auction");
        Files.createDirectories(root.resolve("data"));
        Files.writeString(root.resolve("data/input.csv"), input);
        return root;
    }

    private static String read(Path root, String file) throws IOException {
        return Files.readString(root.resolve("data").resolve(file), StandardCharsets.UTF_8);
    }

    private static void run(String name, Scenario scenario) {
        System.out.println("== " + name);
        try {
            scenario.run();
        } catch (Throwable failure) {
            checks++;
            failures++;
            System.out.println("   FAIL (exception): " + failure);
        }
    }

    private static void check(String description, boolean condition) {
        checks++;
        if (!condition) {
            failures++;
            System.out.println("   FAIL: " + description);
        }
    }

    private static void same(String description, String expected, BigDecimal actual) {
        check(description + " expected " + expected + " got " + actual,
                new BigDecimal(expected).compareTo(actual) == 0);
    }

    private static void fails(String description, Class<? extends Exception> type, Scenario action) {
        try {
            action.run();
            check(description + " should fail", false);
        } catch (Exception failure) {
            check(description + " threw " + failure.getClass().getSimpleName(), type.isInstance(failure));
        }
    }

    /** A clock the test moves by hand, so expiry needs no sleeping. */
    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T12:00:00Z");
        void advance(Duration step) { now = now.plus(step); }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
