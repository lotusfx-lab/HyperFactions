package me.lotusfx.hyperfactions.platform.bukkit.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Bukkit custom event fired on quest progress.
 * Wraps {@link me.lotusfx.hyperfactions.api.event.QuestProgressEvent}.
 */
public class QuestProgressEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final me.lotusfx.hyperfactions.api.event.QuestProgressEvent sourceEvent;
    private final UUID ownerId;
    private final String questId;
    private final int objectiveIndex;
    private final long progress;
    private final long required;

    public QuestProgressEvent(me.lotusfx.hyperfactions.api.event.QuestProgressEvent sourceEvent) {
        this.sourceEvent = sourceEvent;
        if (sourceEvent != null) {
            this.ownerId = sourceEvent.getOwnerId();
            this.questId = sourceEvent.getQuestId();
            this.objectiveIndex = sourceEvent.getObjectiveIndex();
            this.progress = sourceEvent.getProgress();
            this.required = sourceEvent.getRequired();
        } else {
            this.ownerId = null;
            this.questId = "";
            this.objectiveIndex = 0;
            this.progress = 0;
            this.required = 0;
        }
    }

    public QuestProgressEvent(UUID ownerId, String questId, int objectiveIndex, long progress, long required) {
        this.sourceEvent = null;
        this.ownerId = ownerId;
        this.questId = questId == null ? "" : questId;
        this.objectiveIndex = objectiveIndex;
        this.progress = progress;
        this.required = required;
    }

    public UUID getOwnerId() { return ownerId; }
    public String getQuestId() { return questId; }
    public int getObjectiveIndex() { return objectiveIndex; }
    public long getProgress() { return progress; }
    public long getRequired() { return required; }
    public me.lotusfx.hyperfactions.api.event.QuestProgressEvent getSourceEvent() { return sourceEvent; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
