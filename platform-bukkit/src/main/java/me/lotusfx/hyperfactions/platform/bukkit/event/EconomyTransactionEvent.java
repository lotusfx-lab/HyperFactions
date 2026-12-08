package me.lotusfx.hyperfactions.platform.bukkit.event;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Money;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Bukkit custom event fired after an economy mutation commits.
 * Wraps {@link me.lotusfx.hyperfactions.api.event.EconomyTransactionEvent}.
 */
public class EconomyTransactionEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final me.lotusfx.hyperfactions.api.event.EconomyTransactionEvent sourceEvent;
    private final UUID transactionId;
    private final AccountType accountType;
    private final String ownerId;
    private final Money amount;
    private final UUID actorId;

    public EconomyTransactionEvent(me.lotusfx.hyperfactions.api.event.EconomyTransactionEvent sourceEvent) {
        this.sourceEvent = sourceEvent;
        if (sourceEvent != null) {
            this.transactionId = sourceEvent.getTransactionId();
            this.accountType = sourceEvent.getAccountType();
            this.ownerId = sourceEvent.getOwnerId();
            this.amount = sourceEvent.getAmount();
            this.actorId = sourceEvent.getActorId();
        } else {
            this.transactionId = null;
            this.accountType = null;
            this.ownerId = "";
            this.amount = null;
            this.actorId = null;
        }
    }

    public EconomyTransactionEvent(UUID transactionId, AccountType accountType, String ownerId,
                                   Money amount, UUID actorId) {
        this.sourceEvent = null;
        this.transactionId = transactionId;
        this.accountType = accountType;
        this.ownerId = ownerId == null ? "" : ownerId;
        this.amount = amount;
        this.actorId = actorId;
    }

    public UUID getTransactionId() { return transactionId; }
    public AccountType getAccountType() { return accountType; }
    public String getOwnerId() { return ownerId; }
    public Money getAmount() { return amount; }
    public UUID getActorId() { return actorId; }
    public me.lotusfx.hyperfactions.api.event.EconomyTransactionEvent getSourceEvent() { return sourceEvent; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
