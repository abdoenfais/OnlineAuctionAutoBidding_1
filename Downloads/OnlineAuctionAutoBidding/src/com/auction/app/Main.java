package com.auction.app;
//abdo3168080
import com.auction.engine.AuctionHouse;
import com.auction.exception.AuctionEndedException;
import com.auction.exception.DataFileException;
import com.auction.exception.InsufficientDepositException;
import com.auction.exception.InvalidBidException;
import com.auction.io.AuctionFileService;
import com.auction.model.AuctionItem;
import com.auction.model.Bid;
import com.auction.model.Bidder;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;

public final class Main {
    private Main() { }

    /** Optional argument: the project folder that contains data/ (default: current folder). */
    public static void main(String[] args) {
        useUtf8Console();
        Path projectRoot = Path.of(args.length > 0 ? args[0] : System.getProperty("user.dir"));
        AuctionFileService fileService = new AuctionFileService(projectRoot);
        AuctionHouse<AuctionItem> auctionHouse = new AuctionHouse<>();

        try {
            fileService.loadAuctions().forEach(auctionHouse::registerAuction);
            seedDemoBidders(auctionHouse);
            restoreHistory(auctionHouse, fileService);
            auctionHouse.setBidNotifier(bid -> System.out.println("[إشعار] مزايدة "
                    + bid.getMode().getArabicLabel() + ": " + bid.getBidderName()
                    + " بمبلغ " + bid.getAmount().toPlainString()));
            System.out.println("تم تحميل " + auctionHouse.getAuctions().size()
                    + " مزادات صالحة من ملف الإدخال.");
            new ConsoleUI(new Scanner(System.in, StandardCharsets.UTF_8), auctionHouse, fileService).run();
        } catch (DataFileException exception) {
            System.err.println("تعذر بدء النظام: " + exception.getMessage());
            if (exception.getCause() != null) {
                System.err.println("السبب: " + exception.getCause().getMessage());
            }
        } catch (RuntimeException exception) {
            fileService.logError("خطأ غير متوقع", exception);
            System.err.println("حدث خطأ غير متوقع: " + exception.getMessage());
            exception.printStackTrace(System.err);
        }
    }

    private static void restoreHistory(AuctionHouse<AuctionItem> house, AuctionFileService fileService)
            throws DataFileException {
        for (Bid storedBid : fileService.loadBidHistory()) {
            try {
                house.restoreHistoricalBid(storedBid);
            } catch (InvalidBidException | InsufficientDepositException
                     | AuctionEndedException | IllegalArgumentException exception) {
                fileService.logError("استعادة " + storedBid.getAuctionId() + "/"
                        + storedBid.getBidderId(), exception);
                System.out.println("تم تجاوز سجل مزايدة محفوظ: " + exception.getMessage());
            }
        }
    }

    private static void seedDemoBidders(AuctionHouse<AuctionItem> house) {
        house.registerBidder(new Bidder("B001", "أحمد", new BigDecimal("50000.00")));
        house.registerBidder(new Bidder("B002", "سارة", new BigDecimal("40000.00")));
        house.registerBidder(new Bidder("B003", "عمر", new BigDecimal("65000.00")));
        house.registerBidder(new Bidder("B004", "ليلى", new BigDecimal("30000.00")));
    }

    /** Java 18+ takes console encoding from the OS locale, which an IDE launch may not set. */
    private static void useUtf8Console() {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true,
                StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true,
                StandardCharsets.UTF_8));
    }
}
