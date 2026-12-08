package me.lotusfx.hyperfactions.api.model;

/**
 * Kind of ledger account. Player accounts may be backed by Vault on Bukkit;
 * faction and server accounts are always internal.
 */
public enum AccountType {
    PLAYER,
    FACTION,
    SERVER
}
