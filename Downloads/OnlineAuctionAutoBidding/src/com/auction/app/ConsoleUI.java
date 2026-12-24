package com.auction.app;

import com.auction.engine.AuctionFilters;
import com.auction.engine.AuctionHouse;
import com.auction.exception.AuctionEndedException;
import com.auction.exception.DataFileException;
import com.auction.exception.InsufficientDepositException;
import com.auction.exception.InvalidBidException;
import com.auction.io.AuctionFileService;
import com.auction.model.AuctionItem;
import com.auction.model.AuctionSettlement;
import com.auction.model.Bid;
import com.auction.model.BidOutcome;
import com.auction.model.Bidder;
import com.auction.model.Money;
import com.auction.model.WalletSnapshot;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.function.Predicate;

public final class ConsoleUI {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner scanner;
    private final AuctionHouse<AuctionItem> auctionHouse;
    private final AuctionFileService fileService;

    public ConsoleUI(Scanner scanner, AuctionHouse<AuctionItem> auctionHouse,
                     AuctionFileService fileService) {
        this.scanner = scanner;
        this.auctionHouse = auctionHouse;
        this.fileService = fileService;
    }

    /** Signals that standard input was closed (Ctrl+D or a finished script). */
    private static final class InputClosedException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    public void run() {
        System.out.println();
        System.out.println("مرحباً بك في نظام إدارة المزادات الإلكترونية والمزايدة التلقائية");
        System.out.println("هذه نسخة تعليمية محلية؛ لا تتم معالجة مدفوعات أو اتصالات إنترنت حقيقية.");
        boolean running = true;
        while (running) {
            try {
                settleExpiredAuctions();
                printMenu();
                int choice = readInt("اختر العملية: ");
                settleExpiredAuctions();
                switch (choice) {
                    case 1:
                        auctionHouse.getAuctions().forEach(this::printAuction);
                        break;
                    case 2:
                        placeManualBid();
                        break;
                    case 3:
                        enableAutoBidding();
                        break;
                    case 4:
                        showBidHistory();
                        break;
                    case 5:
                        filterAuctions();
                        break;
                    case 6:
                        showWallets();
                        break;
                    case 7:
                        closeAuction();
                        break;
                    case 8:
                        registerBidder();
                        break;
                    case 9:
                        saveReport();
                        break;
                    case 0:
                        running = false;
                        finish();
                        break;
                    default:
                        System.out.println("اختيار غير صحيح؛ حاول مرة أخرى.");
                }
            } catch (InputClosedException closed) {
                System.out.println();
                System.out.println("انتهى الإدخال.");
                running = false;
                finish();
            } catch (InvalidBidException | InsufficientDepositException exception) {
                report("لم تُقبل العملية", exception);
            } catch (AuctionEndedException exception) {
                report("المزاد غير متاح", exception);
            } catch (DataFileException exception) {
                report("خطأ في الملفات", exception);
            } catch (RuntimeException exception) {
                report("تعذر تنفيذ العملية", exception);
            }
            System.out.println();
        }
    }

    private void report(String prefix, Exception exception) {
        System.out.println(prefix + ": " + exception.getMessage());
        fileService.logError("التشغيل", exception);
    }

    private void finish() {
        try {
            saveReport();
            System.out.println("تم إنهاء البرنامج.");
        } catch (DataFileException exception) {
            report("تعذر حفظ التقرير عند الخروج", exception);
        }
    }

    private void printMenu() {
        System.out.println("-----------------------------------------------");
        System.out.println("1) عرض المزادات");
        System.out.println("2) تسجيل مزايدة يدوية");
        System.out.println("3) تفعيل / تحديث المزايدة التلقائية (Proxy Bidding)");
        System.out.println("4) عرض سجل مزايدات سلعة");
        System.out.println("5) تصفية المزادات وترتيبها");
        System.out.println("6) المحافظ والأرصدة المحجوزة");
        System.out.println("7) إغلاق مزاد وتسوية البيع (لأغراض المحاكاة)");
        System.out.println("8) تسجيل مزايد جديد");
        System.out.println("9) حفظ التقرير الآن");
        System.out.println("0) حفظ التقرير والخروج");
    }

    private void printAuction(AuctionItem item) {
        System.out.println("-----------------------------------------------");
        System.out.println("المعرّف: " + item.getId() + " | " + item.getTitle());
        System.out.println("الفئة: " + item.getCategoryLabel() + " | الحالة: " + item.getStatus());
        System.out.println("السعر الافتتاحي: " + item.getOpeningPrice().toPlainString()
                + " | السعر الحالي: " + item.getCurrentPrice().toPlainString());
        if (item.isOpen()) {
            Duration left = Duration.between(auctionHouse.now(), item.getEndAt());
            System.out.println("أقل مزايدة تالية: " + item.minimumNextBid().toPlainString());
            System.out.println("الانتهاء: " + item.getEndAt().format(TIME_FORMAT) + " | المتبقي: "
                    + left.toDays() + " يوم " + left.toHoursPart() + " ساعة "
                    + left.toMinutesPart() + " دقيقة");
        }
        System.out.println("شروط التأمين: " + item.insuranceTerms());
        System.out.println("الوصف: " + item.getDescription());
        System.out.println("أعلى مزايد: " + leaderName(item.getHighestBidderId()));
    }

    private String leaderName(String bidderId) {
        return auctionHouse.findBidder(bidderId)
                .map(bidder -> bidder.getDisplayName() + " (" + bidder.getId() + ")")
                .orElse("لا يوجد");
    }

    private void placeManualBid() throws InvalidBidException, InsufficientDepositException {
        String auctionId = readText("أدخل معرّف المزاد: ");
        String bidderId = readText("أدخل معرّف المزايد: ");
        BigDecimal amount = readMoney("قيمة المزايدة: ");
        BidOutcome outcome = auctionHouse.placeManualBid(auctionId, bidderId, amount);
        if (outcome.leading()) {
            System.out.println("تم تسجيل مزايدتك وأنت المتصدر بسعر "
                    + outcome.currentPrice().toPlainString());
        } else {
            System.out.println("سُجلت مزايدتك لكن مزايداً آلياً سبقك؛ المتصدر "
                    + leaderName(outcome.leaderId()) + " بسعر "
                    + outcome.currentPrice().toPlainString() + ". لم يُحجز من رصيدك شيء.");
        }
    }

    private void enableAutoBidding() throws InvalidBidException, InsufficientDepositException {
        String auctionId = readText("أدخل معرّف المزاد: ");
        String bidderId = readText("أدخل معرّف المزايد: ");
        BigDecimal maximum = readMoney("أقصى مبلغ تسمح به للمزايد الآلي: ");
        BidOutcome outcome = auctionHouse.enableAutoBidding(auctionId, bidderId, maximum);
        if (outcome.leading()) {
            System.out.println("المزايدة الآلية مفعلة وأنت المتصدر بسعر "
                    + outcome.currentPrice().toPlainString() + "، ولن يتجاوز السعر سقفك.");
        } else {
            System.out.println("سقفك لا يتجاوز سقف المتصدر؛ السعر الآن "
                    + outcome.currentPrice().toPlainString() + ". لم يُحجز من رصيدك شيء.");
        }
    }

    private void showBidHistory() {
        String auctionId = readText("أدخل معرّف المزاد: ");
        if (auctionHouse.findAuction(auctionId).isEmpty()) {
            System.out.println("لا يوجد مزاد بهذا المعرّف.");
            return;
        }
        List<Bid> history = auctionHouse.getBidHistory(auctionId);
        if (history.isEmpty()) {
            System.out.println("لا يوجد سجل مزايدات لهذا المزاد.");
            return;
        }
        System.out.println("التاريخ | المزايد | المبلغ | النوع");
        history.forEach(System.out::println);
    }

    private Predicate<AuctionItem> readFilter() {
        System.out.println("1) تنتهي خلال ساعة  2) عليها مزايدات  3) سعرها لا يتجاوز حداً  4) المفتوحة");
        switch (readInt("اختر الفلتر: ")) {
            case 1:
                return AuctionFilters.endingWithin(Duration.ofHours(1), auctionHouse.now());
            case 2:
                return AuctionFilters.hasBids();
            case 3:
                return AuctionFilters.priceAtMost(readMoney("الحد الأعلى للسعر: "));
            case 4:
                return AuctionFilters.open();
            default:
                throw new IllegalArgumentException("فلتر غير معروف.");
        }
    }

    private void filterAuctions() {
        Predicate<AuctionItem> rule = readFilter();
        Comparator<AuctionItem> order = Comparator.comparing(AuctionItem::getEndAt)
                .thenComparing(AuctionItem::getCurrentPrice);
        List<AuctionItem> matching = auctionHouse.filterAuctions(rule, order);
        if (matching.isEmpty()) {
            System.out.println("لا توجد مزادات مطابقة.");
        } else {
            matching.forEach(this::printAuction);
        }
    }

    private void showWallets() {
        System.out.println("المزايد | الرصيد الكلي | المحجوز | المتاح");
        for (Bidder bidder : auctionHouse.getBidders()) {
            WalletSnapshot wallet = auctionHouse.walletOf(bidder.getId());
            System.out.println(bidder.getDisplayName() + " (" + bidder.getId() + ") | "
                    + wallet.balance().toPlainString() + " | "
                    + wallet.reserved().toPlainString() + " | "
                    + wallet.available().toPlainString());
        }
    }

    private void closeAuction() {
        printSettlement(auctionHouse.closeAuction(readText("أدخل معرّف المزاد المراد إغلاقه: ")));
    }

    private void settleExpiredAuctions() {
        for (AuctionSettlement settlement : auctionHouse.closeExpiredAuctions()) {
            System.out.println("[انتهى الوقت] " + settlement.getAuctionId() + " | "
                    + settlement.getItemTitle());
            printSettlement(settlement);
        }
    }

    private void printSettlement(AuctionSettlement settlement) {
        if (!settlement.hasWinner()) {
            System.out.println("أُغلق المزاد دون وجود مزايدات.");
            return;
        }
        System.out.println("تمت التسوية بنجاح.");
        System.out.println("الفائز: " + settlement.getWinnerName());
        System.out.println("سعر البيع: " + settlement.getFinalPrice().toPlainString());
        System.out.println("عمولة المنصة: " + settlement.getCommission().toPlainString());
        System.out.println("التأمين: " + settlement.getInsurance().toPlainString());
        System.out.println("إجمالي المشتري: " + settlement.getBuyerTotal().toPlainString());
        System.out.println("صافي البائع: " + settlement.getSellerNet().toPlainString());
    }

    private void registerBidder() {
        String name = readText("اسم المزايد: ");
        BigDecimal balance = readMoney("الرصيد الافتتاحي التجريبي: ");
        Bidder bidder = auctionHouse.registerNewBidder(name, balance);
        System.out.println("تم إنشاء الحساب. معرّف المزايد الخاص بك: " + bidder.getId());
    }

    private void saveReport() throws DataFileException {
        fileService.writeReport(auctionHouse);
        System.out.println("تم حفظ التقرير في data/output.txt");
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new InputClosedException();
        return scanner.nextLine().trim();
    }

    private int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readLine(prompt));
            } catch (NumberFormatException exception) {
                System.out.println("أدخل رقماً صحيحاً.");
            }
        }
    }

    private BigDecimal readMoney(String prompt) {
        while (true) {
            try {
                return Money.requirePositive(Money.parse(readLine(prompt)), "المبلغ");
            } catch (IllegalArgumentException exception) {
                System.out.println("أدخل مبلغاً صحيحاً أكبر من صفر بمنزلتين عشريتين على الأكثر، مثال: 1250.00");
            }
        }
    }

    private String readText(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) return value;
            System.out.println("هذا الحقل مطلوب.");
        }
    }
}
