package com.auction.io;

import com.auction.engine.AuctionHouse;
import com.auction.exception.DataFileException;
import com.auction.exception.DataFormatException;
import com.auction.model.AntiqueItem;
import com.auction.model.AuctionItem;
import com.auction.model.Bid;
import com.auction.model.BidMode;
import com.auction.model.ElectronicsItem;
import com.auction.model.ItemFactory;
import com.auction.model.Money;
import com.auction.model.RealEstateItem;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** CSV input, fault-tolerant parsing, error logging and report export. */
public final class AuctionFileService {
    /** To add a category: create the subclass and add one entry here. */
    private static final Map<String, ItemFactory> ITEM_FACTORIES = Map.of(
            "REAL_ESTATE", RealEstateItem::new,
            "ANTIQUE", AntiqueItem::new,
            "ELECTRONICS", ElectronicsItem::new);

    private final Path inputFile;
    private final Path historyFile;
    private final Path errorLog;
    private final Path reportFile;
    private final Clock clock;

    public AuctionFileService(Path projectRoot) {
        this(projectRoot, Clock.systemDefaultZone());
    }

    public AuctionFileService(Path projectRoot, Clock clock) {
        Path data = projectRoot.toAbsolutePath().normalize().resolve("data");
        this.inputFile = data.resolve("input.csv");
        this.historyFile = data.resolve("bid_history.csv");
        this.errorLog = data.resolve("error_log.txt");
        this.reportFile = data.resolve("output.txt");
        this.clock = clock;
    }

    /** A meaningful (non-blank, non-comment, non-header) line with its number in the file. */
    private static final class DataLine {
        private final int number;
        private final String text;

        private DataLine(int number, String text) {
            this.number = number;
            this.text = text;
        }
    }

    /** Starts a fresh error log, then loads every valid auction; bad rows are logged and skipped. */
    public List<AuctionItem> loadAuctions() throws DataFileException {
        startErrorLog();
        if (!Files.isRegularFile(inputFile) || !Files.isReadable(inputFile)) {
            throw fail("ملف البيانات غير موجود أو غير قابل للقراءة: " + inputFile
                    + " — شغّل المشروع من مجلده الرئيسي.", null);
        }
        List<AuctionItem> items = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (DataLine line : readDataLines(inputFile, "id,")) {
            try {
                AuctionItem item = parseItem(line.text);
                if (!seenIds.add(item.getId().toUpperCase(Locale.ROOT))) {
                    throw new DataFormatException("معرّف المزاد مكرر: " + item.getId());
                }
                items.add(item);
            } catch (DataFormatException rejected) {
                logError("input.csv — السطر " + line.number, rejected);
            }
        }
        if (items.isEmpty()) {
            throw fail("لم يتم تحميل أي مزاد صالح من data/input.csv. راجع data/error_log.txt.", null);
        }
        return items;
    }

    /** Loads saved manual bids, oldest first. The file is optional. */
    public List<Bid> loadBidHistory() throws DataFileException {
        List<Bid> bids = new ArrayList<>();
        if (!Files.exists(historyFile)) {
            return bids;
        }
        for (DataLine line : readDataLines(historyFile, "auctionid,")) {
            try {
                bids.add(parseBid(line.text));
            } catch (DataFormatException rejected) {
                logError("bid_history.csv — السطر " + line.number, rejected);
            }
        }
        bids.sort(Comparator.comparing(Bid::getCreatedAt));
        return bids;
    }

    /** Appends one entry to the error log. Never throws: logging must not stop the program. */
    public void logError(String source, Exception error) {
        StringBuilder entry = new StringBuilder()
                .append(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS))
                .append(" | ").append(source)
                .append(" | ").append(error.getClass().getSimpleName())
                .append(": ").append(error.getMessage());
        if (error.getCause() != null) {
            entry.append(" | السبب: ").append(error.getCause().getClass().getSimpleName())
                    .append(": ").append(error.getCause().getMessage());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(errorLog, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(entry.toString());
            writer.newLine();
        } catch (IOException unwritable) {
            System.err.println("تعذرت الكتابة في سجل الأخطاء: " + unwritable.getMessage());
        }
    }

    /** Writes to a temporary file first, so a failure never leaves a half-written report. */
    public void writeReport(AuctionHouse<? extends AuctionItem> house) throws DataFileException {
        Path temporary = null;
        try {
            Files.createDirectories(reportFile.getParent());
            temporary = Files.createTempFile(reportFile.getParent(), "report", ".tmp");
            try (PrintWriter out = new PrintWriter(
                    Files.newBufferedWriter(temporary, StandardCharsets.UTF_8))) {
                ReportWriter.write(out, house);
                if (out.checkError()) {
                    throw new IOException("فشلت الكتابة أثناء إنشاء التقرير.");
                }
            }
            try {
                Files.move(temporary, reportFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, reportFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new DataFileException("تعذرت كتابة data/output.txt.", exception);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    System.err.println("تعذر حذف الملف المؤقت: " + temporary);
                }
            }
        }
    }

    private void startErrorLog() throws DataFileException {
        try {
            Files.createDirectories(errorLog.getParent());
            Files.writeString(errorLog, "سجل أخطاء القراءة والتشغيل" + System.lineSeparator()
                    + "===========================" + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataFileException("تعذرت كتابة data/error_log.txt.", exception);
        }
    }

    private DataFileException fail(String message, Throwable cause) {
        DataFileException failure = new DataFileException(message, cause);
        logError("تحميل البيانات", failure);
        return failure;
    }

    /** Invalid UTF-8 bytes are replaced, so only the damaged line is rejected, not the whole file. */
    private List<DataLine> readDataLines(Path file, String headerPrefix) throws DataFileException {
        List<DataLine> lines = new ArrayList<>();
        var decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(Files.newInputStream(file), decoder))) {
            String text;
            int number = 0;
            boolean headerAllowed = true;
            while ((text = reader.readLine()) != null) {
                number++;
                if (number == 1 && text.startsWith("\uFEFF")) text = text.substring(1);
                String trimmed = text.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                boolean header = headerAllowed
                        && trimmed.toLowerCase(Locale.ROOT).startsWith(headerPrefix);
                headerAllowed = false;
                if (!header) lines.add(new DataLine(number, trimmed));
            }
        } catch (IOException exception) {
            throw fail("تعذرت قراءة الملف: " + file.getFileName(), exception);
        }
        return lines;
    }

    private static List<String> columns(String line, int expected) throws DataFormatException {
        if (line.indexOf('\uFFFD') >= 0) {
            throw new DataFormatException("السطر يحتوي رموزاً تالفة (الترميز ليس UTF-8).");
        }
        List<String> columns = CsvParser.split(line);
        if (columns.size() != expected) {
            throw new DataFormatException("عدد الحقول غير صحيح؛ المتوقع " + expected + " حقول.");
        }
        return columns;
    }

    private AuctionItem parseItem(String line) throws DataFormatException {
        List<String> columns = columns(line, 6);
        String type = columns.get(1).toUpperCase(Locale.ROOT);
        ItemFactory factory = ITEM_FACTORIES.get(type);
        if (factory == null) {
            throw new DataFormatException("نوع السلعة غير معروف: " + type);
        }
        try {
            BigDecimal openingPrice = Money.parse(columns.get(4));
            int minutes = Integer.parseInt(columns.get(5));
            if (minutes <= 0) {
                throw new DataFormatException("مدة المزاد يجب أن تكون أكبر من صفر.");
            }
            return factory.create(columns.get(0), columns.get(2), columns.get(3), openingPrice,
                    LocalDateTime.now(clock).plusMinutes(minutes));
        } catch (NumberFormatException exception) {
            throw new DataFormatException("قيمة رقمية غير صالحة.", exception);
        } catch (IllegalArgumentException exception) {
            throw new DataFormatException("بيانات السلعة غير صالحة: " + exception.getMessage(),
                    exception);
        }
    }

    private static Bid parseBid(String line) throws DataFormatException {
        List<String> columns = columns(line, 5);
        try {
            String auctionId = columns.get(0);
            String bidderId = columns.get(1);
            BigDecimal amount = Money.requirePositive(Money.parse(columns.get(2)), "المبلغ");
            BidMode mode = BidMode.valueOf(columns.get(3).toUpperCase(Locale.ROOT));
            LocalDateTime createdAt = LocalDateTime.parse(columns.get(4));
            if (auctionId.isEmpty() || bidderId.isEmpty()) {
                throw new DataFormatException("معرّف المزاد والمزايد مطلوبان.");
            }
            if (mode != BidMode.MANUAL) {
                throw new DataFormatException("ملف الاستعادة يدعم سجلات MANUAL فقط.");
            }
            return new Bid(auctionId, bidderId, bidderId, amount, mode, createdAt);
        } catch (IllegalArgumentException | DateTimeParseException exception) {
            throw new DataFormatException("سجل مزايدة غير صالح.", exception);
        }
    }
}
