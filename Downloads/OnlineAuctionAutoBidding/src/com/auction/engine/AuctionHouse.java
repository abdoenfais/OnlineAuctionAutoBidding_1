package com.auction.engine;

import com.auction.exception.AuctionEndedException;
import com.auction.exception.BidTooLowException;
import com.auction.exception.InsufficientDepositException;
import com.auction.exception.InvalidBidException;
import com.auction.model.AuctionItem;
import com.auction.model.AuctionSettlement;
import com.auction.model.Bid;
import com.auction.model.BidMode;
import com.auction.model.BidOutcome;
import com.auction.model.Bidder;
import com.auction.model.Money;
import com.auction.model.Wallet;
import com.auction.model.WalletSnapshot;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Generic auction engine: bidding rules, proxy bidding, deposits and settlement.
 * All public methods are synchronized, so concurrent callers see consistent state.
 *
 * <p>Invariant for every open auction: only the current leader holds a deposit. It covers the
 * proxy ceiling (if the leader bids automatically) or the current price (manual bid).</p>
 *
 * <p>Proxy rules: the higher ceiling wins; on a tie the earlier commitment wins. The winning proxy
 * pays one increment above the losing amount, capped at its own ceiling. Each request is resolved
 * in constant time, without bidding loops.</p>
 */
public final class AuctionHouse<T extends AuctionItem> {
    private final Repository<T> auctions = new Repository<>("المزاد");
    private final Repository<Bidder> bidders = new Repository<>("المزايد");
    private final Map<String, Wallet> wallets = new LinkedHashMap<>();
    /** auctionId to ceiling; present only while the current leader is bidding automatically. */
    private final Map<String, BigDecimal> leaderCeilings = new LinkedHashMap<>();
    private final Map<String, AuctionSettlement> settlements = new LinkedHashMap<>();
    private final BidHistory<T> bidHistory = new BidHistory<>();
    private final Clock clock;
    private Consumer<Bid> bidNotifier = bid -> { };

    public AuctionHouse() {
        this(Clock.systemDefaultZone());
    }

    public AuctionHouse(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    public synchronized void setBidNotifier(Consumer<Bid> notifier) {
        bidNotifier = notifier == null ? bid -> { } : notifier;
    }

    public LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    // ---------------------------------------------------------------- registration

    public synchronized void registerAuction(T item) {
        auctions.add(item);
    }

    public synchronized void registerBidder(Bidder bidder) {
        bidders.add(bidder);
        wallets.put(bidder.getId(), new Wallet(bidder.getOpeningBalance()));
    }

    /** Registers a bidder under the next free id (B001, B002, ...). */
    public synchronized Bidder registerNewBidder(String name, BigDecimal openingBalance) {
        int number = bidders.size() + 1;
        while (bidders.find(String.format(Locale.ROOT, "B%03d", number)).isPresent()) number++;
        Bidder bidder = new Bidder(String.format(Locale.ROOT, "B%03d", number), name, openingBalance);
        registerBidder(bidder);
        return bidder;
    }

    // ---------------------------------------------------------------- bidding

    public synchronized BidOutcome placeManualBid(String auctionId, String bidderId, BigDecimal amount)
            throws InvalidBidException, InsufficientDepositException {
        T item = requireOpenAuction(auctionId);
        Bidder bidder = bidders.require(bidderId);
        return applyManualBid(item, bidder, requireAmount(amount), now());
    }

    /** Sets or updates the caller's proxy ceiling. */
    public synchronized BidOutcome enableAutoBidding(String auctionId, String bidderId,
                                                     BigDecimal maximumAmount)
            throws InvalidBidException, InsufficientDepositException {
        T item = requireOpenAuction(auctionId);
        Bidder bidder = bidders.require(bidderId);
        BigDecimal maximum = requireAmount(maximumAmount);
        boolean leading = bidder.getId().equals(item.getHighestBidderId());
        BigDecimal floor = leading ? item.getCurrentPrice() : item.minimumNextBid();
        if (maximum.compareTo(floor) < 0) {
            throw new BidTooLowException("سقف المزايدة الآلية يجب ألا يقل عن " + floor.toPlainString());
        }
        Wallet wallet = wallets.get(bidder.getId());
        BigDecimal deposit = item.buyerTotal(maximum);
        if (leading) {
            wallet.reserve(item.getId(), deposit);
            leaderCeilings.put(item.getId(), maximum);
            return new BidOutcome(true, bidder.getId(), item.getCurrentPrice());
        }
        // Even a ceiling that will lose must be funded, otherwise anyone could inflate the price.
        wallet.requireCanReserve(item.getId(), deposit);
        LocalDateTime time = now();
        BigDecimal rival = leaderCeilings.get(item.getId());
        if (rival != null && maximum.compareTo(rival) <= 0) {
            return leaderDefends(item, bid(item, bidder, maximum, BidMode.AUTO, time), rival);
        }

        List<Bid> events = new ArrayList<>(2);
        BigDecimal price = item.minimumNextBid();
        if (rival != null) {
            if (rival.compareTo(item.getCurrentPrice()) > 0) {
                events.add(bid(item, leaderOf(item), rival, BidMode.AUTO, time));
            }
            price = maximum.min(rival.add(item.minimumIncrement(rival)));
        }
        wallet.reserve(item.getId(), deposit);
        releaseLeader(item);
        leaderCeilings.put(item.getId(), maximum);
        item.recordLeadingBid(price, bidder.getId());
        events.add(bid(item, bidder, price, BidMode.AUTO, time));
        publish(item, events);
        return new BidOutcome(true, bidder.getId(), item.getCurrentPrice());
    }

    /** Restores one persisted manual bid (oldest first) during application startup. */
    public synchronized void restoreHistoricalBid(Bid storedBid)
            throws InvalidBidException, InsufficientDepositException {
        Objects.requireNonNull(storedBid, "سجل المزايدة مطلوب");
        T item = requireOpenAuction(storedBid.getAuctionId());
        Bidder bidder = bidders.require(storedBid.getBidderId());
        if (storedBid.getMode() != BidMode.MANUAL) {
            throw new InvalidBidException("يُستعاد من ملف التاريخ سجل المزايدات اليدوية فقط.");
        }
        if (storedBid.getCreatedAt().isAfter(now())) {
            throw new InvalidBidException("تاريخ المزايدة المحفوظة يقع في المستقبل.");
        }
        applyManualBid(item, bidder, requireAmount(storedBid.getAmount()), storedBid.getCreatedAt());
    }

    private BidOutcome applyManualBid(T item, Bidder bidder, BigDecimal amount, LocalDateTime time)
            throws InvalidBidException, InsufficientDepositException {
        if (bidder.getId().equals(item.getHighestBidderId())) {
            throw new InvalidBidException("أنت صاحب أعلى مزايدة حالياً؛ لا يمكنك المزايدة ضد نفسك.");
        }
        BigDecimal minimum = item.minimumNextBid();
        if (amount.compareTo(minimum) < 0) {
            throw new BidTooLowException("أقل مزايدة مقبولة هي " + minimum.toPlainString());
        }
        Wallet wallet = wallets.get(bidder.getId());
        BigDecimal deposit = item.buyerTotal(amount);
        wallet.requireCanReserve(item.getId(), deposit);
        Bid submitted = bid(item, bidder, amount, BidMode.MANUAL, time);
        BigDecimal rival = leaderCeilings.get(item.getId());
        if (rival != null && amount.compareTo(rival) <= 0) {
            return leaderDefends(item, submitted, rival);
        }
        wallet.reserve(item.getId(), deposit);
        releaseLeader(item);
        item.recordLeadingBid(amount, bidder.getId());
        publish(item, List.of(submitted));
        return new BidOutcome(true, bidder.getId(), item.getCurrentPrice());
    }

    /** The leader's proxy answers a challenge that does not exceed its ceiling. */
    private BidOutcome leaderDefends(T item, Bid challenge, BigDecimal ceiling) {
        Bidder leader = leaderOf(item);
        BigDecimal price = ceiling.min(
                challenge.getAmount().add(item.minimumIncrement(challenge.getAmount())));
        item.recordLeadingBid(price, leader.getId());
        publish(item, List.of(challenge,
                bid(item, leader, price, BidMode.AUTO, challenge.getCreatedAt())));
        return new BidOutcome(false, leader.getId(), item.getCurrentPrice());
    }

    private Bidder leaderOf(T item) {
        return bidders.require(item.getHighestBidderId());
    }

    private void releaseLeader(T item) {
        leaderCeilings.remove(item.getId());
        if (item.getHighestBidderId() != null) {
            wallets.get(item.getHighestBidderId()).release(item.getId());
        }
    }

    private Bid bid(T item, Bidder bidder, BigDecimal amount, BidMode mode, LocalDateTime time) {
        return new Bid(item.getId(), bidder.getId(), bidder.getDisplayName(),
                Money.requirePositive(amount, "قيمة المزايدة"), mode, time);
    }

    /** Records all events first, then notifies, so listeners only see a consistent state. */
    private void publish(T item, List<Bid> events) {
        events.forEach(event -> bidHistory.add(item, event));
        for (Bid event : events) {
            try {
                bidNotifier.accept(event);
            } catch (RuntimeException notificationFailure) {
                // A failed notification must not undo a valid bid.
                System.err.println("تعذر إرسال إشعار المزايدة: " + notificationFailure.getMessage());
            }
        }
    }

    // ---------------------------------------------------------------- closing

    public synchronized AuctionSettlement closeAuction(String auctionId) {
        T item = auctions.require(auctionId);
        if (!item.isOpen()) {
            throw new AuctionEndedException("المزاد " + item.getId() + " مغلق بالفعل.");
        }
        AuctionSettlement settlement;
        if (item.getHighestBidderId() == null) {
            settlement = AuctionSettlement.unsold(item.getId(), item.getTitle());
        } else {
            Bidder winner = leaderOf(item);
            BigDecimal finalPrice = item.getCurrentPrice();
            BigDecimal insurance = item.calculateInsurance(finalPrice);
            BigDecimal buyerTotal = item.buyerTotal(finalPrice);
            BigDecimal commission = item.calculateCommission(finalPrice);
            wallets.get(winner.getId()).capture(item.getId(), buyerTotal);
            settlement = new AuctionSettlement(item.getId(), item.getTitle(), winner.getId(),
                    winner.getDisplayName(), finalPrice, commission, insurance, buyerTotal,
                    finalPrice.subtract(commission));
        }
        item.close();
        leaderCeilings.remove(item.getId());
        settlements.put(item.getId(), settlement);
        return settlement;
    }

    /** Settles every open auction whose end time has passed. Safe to call repeatedly. */
    public synchronized List<AuctionSettlement> closeExpiredAuctions() {
        LocalDateTime now = now();
        return auctions.findAll(item -> item.isOpen() && !item.getEndAt().isAfter(now)).stream()
                .map(item -> closeAuction(item.getId()))
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------------------- queries

    public synchronized List<T> getAuctions() {
        return auctions.findAll();
    }

    public synchronized Optional<T> findAuction(String auctionId) {
        return auctions.find(auctionId);
    }

    public synchronized List<T> filterAuctions(Predicate<? super T> condition) {
        return auctions.findAll(Objects.requireNonNull(condition));
    }

    public synchronized List<T> filterAuctions(Predicate<? super T> condition,
                                               Comparator<? super T> order) {
        List<T> result = filterAuctions(condition);
        result.sort(order);
        return result;
    }

    public synchronized List<Bidder> getBidders() {
        return bidders.findAll();
    }

    public synchronized Optional<Bidder> findBidder(String bidderId) {
        return bidders.find(bidderId);
    }

    public synchronized WalletSnapshot walletOf(String bidderId) {
        return wallets.get(bidders.require(bidderId).getId()).snapshot();
    }

    public synchronized List<Bid> getBidHistory(String auctionId) {
        return bidHistory.getHistory(auctions.find(auctionId).map(AuctionItem::getId).orElse(null));
    }

    public synchronized List<AuctionSettlement> getSettlements() {
        return List.copyOf(settlements.values());
    }

    public synchronized Optional<AuctionSettlement> findSettlement(String auctionId) {
        return auctions.find(auctionId).map(item -> settlements.get(item.getId()));
    }

    // ---------------------------------------------------------------- validation

    private T requireOpenAuction(String auctionId) {
        T item = auctions.require(auctionId);
        if (!item.isOpen() || !item.getEndAt().isAfter(now())) {
            throw new AuctionEndedException("انتهى المزاد أو تم إغلاقه؛ لا يمكن استقبال مزايدات جديدة.");
        }
        return item;
    }

    private static BigDecimal requireAmount(BigDecimal amount) throws InvalidBidException {
        try {
            return Money.requirePositive(amount, "قيمة المزايدة");
        } catch (IllegalArgumentException invalid) {
            throw new InvalidBidException(invalid.getMessage());
        }
    }
}
