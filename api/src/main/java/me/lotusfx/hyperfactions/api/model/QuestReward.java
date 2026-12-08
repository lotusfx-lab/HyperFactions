package me.lotusfx.hyperfactions.api.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * One reward in a quest definition.
 */
public final class QuestReward {
    private final RewardType type;
    private final BigDecimal money;
    private final String value;
    private final long amount;

    public QuestReward(final RewardType type, final BigDecimal money, final String value,
                       final long amount) {
        this.type = Objects.requireNonNull(type, "type");
        this.money = money == null ? BigDecimal.ZERO : money;
        this.value = value == null ? "" : value;
        this.amount = amount;
    }

    public static QuestReward money(final BigDecimal amount) {
        return new QuestReward(RewardType.MONEY, amount, "", 0);
    }

    public static QuestReward xp(final long amount) {
        return new QuestReward(RewardType.XP, BigDecimal.ZERO, "", amount);
    }

    public static QuestReward power(final long amount) {
        return new QuestReward(RewardType.FACTION_POWER, BigDecimal.ZERO, "", amount);
    }

    public static QuestReward questPoints(final long amount) {
        return new QuestReward(RewardType.QUEST_POINTS, BigDecimal.ZERO, "", amount);
    }

    public static QuestReward command(final String command) {
        return new QuestReward(RewardType.COMMAND, BigDecimal.ZERO, command, 0);
    }

    public RewardType getType() {
        return type;
    }

    public BigDecimal getMoney() {
        return money;
    }

    public String getValue() {
        return value;
    }

    public long getAmount() {
        return amount;
    }
}
