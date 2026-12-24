package com.auction.io;

import com.auction.engine.AuctionHouse;
import com.auction.model.AuctionItem;
import com.auction.model.AuctionSettlement;
import com.auction.model.Bid;
import com.auction.model.Bidder;
import com.auction.model.WalletSnapshot;
import java.io.PrintWriter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Function;

/** Formats the final report: auctions and bid log, settlements, wallets. */
final class ReportWriter {
    private static final Function<AuctionItem, String> AUCTION_LINE = item ->
            item.getId() + " | " + item.getTitle() + " | " + item.getCategoryLabel()
            + " | الحالة: " + item.getStatus()
            + " | السعر الحالي: " + item.getCurrentPrice().toPlainString()
            + (item.isOpen() ? " | المتصدر: " : " | الفائز: ")
            + (item.getHighestBidderId() == null ? "لا يوجد" : item.getHighestBidderId());

    private ReportWriter() { }

    static void write(PrintWriter out, AuctionHouse<? extends AuctionItem> house) {
        out.println("تقرير نظام إدارة المزادات الإلكترونية والمزايدة التلقائية");
        out.println("تاريخ إنشاء التقرير: " + house.now().truncatedTo(ChronoUnit.SECONDS));
        out.println("========================================================");
        out.println();
        out.println("أولاً: قائمة المزادات وسجل المزايدات");
        for (AuctionItem item : house.getAuctions()) {
            out.println(AUCTION_LINE.apply(item));
            out.println("  " + item.insuranceTerms());
            List<Bid> history = house.getBidHistory(item.getId());
            history.forEach(bid -> out.println("  مزايدة: " + bid));
        }
        out.println();
        out.println("ثانياً: عقود البيع والتسوية");
        out.println("---------------------------");
        if (house.getSettlements().isEmpty()) {
            out.println("لم تتم تسوية أي مزاد حتى الآن.");
        }
        for (AuctionSettlement settlement : house.getSettlements()) {
            writeSettlement(out, settlement);
        }
        out.println();
        out.println("ثالثاً: المحافظ (الرصيد | المحجوز | المتاح)");
        for (Bidder bidder : house.getBidders()) {
            WalletSnapshot wallet = house.walletOf(bidder.getId());
            out.println(bidder.getId() + " " + bidder.getDisplayName() + " : "
                    + wallet.balance().toPlainString() + " | " + wallet.reserved().toPlainString()
                    + " | " + wallet.available().toPlainString());
        }
    }

    private static void writeSettlement(PrintWriter out, AuctionSettlement settlement) {
        out.println("المزاد: " + settlement.getAuctionId() + " | " + settlement.getItemTitle());
        if (!settlement.hasWinner()) {
            out.println("النتيجة: أغلق المزاد دون مزايدات.");
        } else {
            out.println("الفائز: " + settlement.getWinnerName() + " (" + settlement.getWinnerId() + ")");
            out.println("سعر البيع: " + settlement.getFinalPrice().toPlainString());
            out.println("عمولة المنصة: " + settlement.getCommission().toPlainString());
            out.println("رسوم التأمين: " + settlement.getInsurance().toPlainString());
            out.println("إجمالي ما دفعه المشتري: " + settlement.getBuyerTotal().toPlainString());
            out.println("صافي البائع بعد العمولة: " + settlement.getSellerNet().toPlainString());
        }
        out.println("................................................");
    }
}
