package com.auction.model;

import com.auction.exception.InsufficientDepositException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/** Simulated wallet with at most one reservation per auction. */
public final class Wallet {
    private BigDecimal balance;
    private final Map<String, BigDecimal> reservations = new LinkedHashMap<>();

    public Wallet(BigDecimal openingBalance) {
        balance = Money.requireNonNegative(openingBalance, "رصيد المحفظة");
    }

    /** Checks that a reservation would succeed, without changing anything. */
    public synchronized void requireCanReserve(String reference, BigDecimal amount)
            throws InsufficientDepositException {
        if (reference == null || reference.trim().isEmpty() || amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("بيانات حجز الضمان غير صحيحة.");
        }
        BigDecimal usable = getAvailableBalance()
                .add(reservations.getOrDefault(reference, BigDecimal.ZERO));
        if (usable.compareTo(amount) < 0) {
            throw new InsufficientDepositException("الرصيد المتاح غير كافٍ لحجز "
                    + amount.setScale(2, RoundingMode.HALF_UP).toPlainString()
                    + ". المتاح: " + usable.toPlainString());
        }
    }

    /** Creates or replaces the reservation for one auction. */
    public synchronized void reserve(String reference, BigDecimal amount)
            throws InsufficientDepositException {
        requireCanReserve(reference, amount);
        reservations.put(reference, amount.setScale(2, RoundingMode.HALF_UP));
    }

    public synchronized void release(String reference) {
        reservations.remove(reference);
    }

    /** Charges the final payment once and releases the rest of that reservation. */
    public synchronized void capture(String reference, BigDecimal amount) {
        BigDecimal held = reservations.get(reference);
        if (held == null || amount == null || amount.signum() < 0
                || held.compareTo(amount) < 0 || balance.compareTo(amount) < 0) {
            throw new IllegalStateException("تعذر تسوية الحجز المالي؛ راجع قيمة الضمان.");
        }
        reservations.remove(reference);
        balance = balance.subtract(amount).setScale(2, RoundingMode.HALF_UP);
    }

    public synchronized BigDecimal getBalance() { return balance; }

    public synchronized BigDecimal getReservedBalance() {
        return reservations.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public synchronized BigDecimal getAvailableBalance() {
        return balance.subtract(getReservedBalance()).setScale(2, RoundingMode.HALF_UP);
    }

    public synchronized WalletSnapshot snapshot() {
        return new WalletSnapshot(getBalance(), getReservedBalance(), getAvailableBalance());
    }
}
