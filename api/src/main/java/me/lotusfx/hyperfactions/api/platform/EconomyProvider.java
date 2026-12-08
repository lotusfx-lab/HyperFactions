package me.lotusfx.hyperfactions.api.platform;

import java.util.Optional;
import java.util.UUID;

/**
 * Optional bridge to a server economy such as Vault. Player balances may be external;
 * faction and server balances always live in the internal ledger.
 */
public interface EconomyProvider {
    double getBalance(UUID playerId);

    boolean deposit(UUID playerId, double amount);

    boolean withdraw(UUID playerId, double amount);

    String format(double amount);
}
