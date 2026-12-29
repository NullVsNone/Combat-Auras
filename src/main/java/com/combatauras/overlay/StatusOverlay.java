package com.combatauras.overlay;

import com.combatauras.config.CombatAurasConfig;
import com.combatauras.message.CustomMessages;
import com.combatauras.message.MessageTrigger;
import com.combatauras.model.CombatSpell;
import com.combatauras.model.PotionEffect;
import com.combatauras.model.ReminderFamily;
import com.combatauras.model.StatusEffect;
import com.combatauras.render.ProceduralRenderer;
import com.combatauras.render.ScreenEffects;
import com.combatauras.settings.Settings;
import com.combatauras.settings.SettingsSnapshot;
import com.combatauras.tracker.ChatTriggers;
import com.combatauras.tracker.CombatSpellTracker;
import com.combatauras.tracker.CombatStateTracker;
import com.combatauras.tracker.HeartCooldownTracker;
import com.combatauras.tracker.IdleTracker;
import com.combatauras.tracker.ImpactTrackers;
import com.combatauras.tracker.ReminderPipeline;
import com.combatauras.tracker.ReminderPolicy;
import com.combatauras.tracker.UnpottedTracker;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.Arrays;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Full-screen procedural warnings, spell reminders and item reminders.
 * <p>
 * Client state is sampled on the client thread at game tick ({@link #updateClientState()}); {@link #render} only
 * turns those values and the time-based trackers into {@link ScreenEffects} (no per-frame allocation), which fade in
 * and out on their own, and hands them to the {@link ProceduralRenderer}. Every warning is handled by the same indexed loop over the
 * settings snapshot, so a new warning needs no code here beyond its live severity source.
 */
@Singleton
public class StatusOverlay extends Overlay
{
    private static final StatusEffect[] STATUSES = StatusEffect.values();
    private static final CombatSpell[] SPELLS = CombatSpell.values();
    /** Glow strength of a ready spell or item reminder. */
    private static final float REMINDER_STRENGTH = 0.65f;
    private static final int KIND_STATUS = 1;
    private static final int KIND_SPELL = 2;
    private static final int KIND_ITEM = 3;
    private static final int KIND_MESSAGE = 4;
    private static final int KIND_STYLE_PREVIEW = 5;
    private static final int STYLE_PREVIEW_COLOR = 0xC8FF981F;
    private static final long STYLE_PREVIEW_NANOS = 5_000_000_000L;

    private final Client client;
    private final CombatAurasConfig config;
    private final Settings settings;
    private final SpriteManager spriteManager;
    private final ItemManager itemManager;
    private final ProceduralRenderer renderer;
    private final CombatStateTracker combatState;
    private final CombatSpellTracker spellTracker;
    private final ImpactTrackers impacts;
    private final IdleTracker idleTracker;
    private final UnpottedTracker unpottedTracker;
    private final ChatTriggers chatTriggers;
    private final CustomMessages messages;
    private final ReminderPipeline reminders;

    // Client-thread-sampled live severities (index: StatusEffect ordinal; only tick-sampled ones are written)
    private final float[] liveSeverity = new float[STATUSES.length];
    private volatile int cachedSpellbook = 0;
    private long prayerLowSince;
    private int previewStyleId;
    private long previewStyleUntil;

    // Render-thread reusable primitive buffers (zero per-frame heap allocations)
    private final float[] rawStatusSeverities = new float[STATUSES.length];
    private final long[] statusActiveSince = new long[STATUSES.length];
    private final int[] readySpellOrdinals = new int[SPELLS.length];
    private final int[] readySpellColors = new int[SPELLS.length];
    /** What is on screen, including what is still fading away. */
    private final ScreenEffects effects = new ScreenEffects();

    @Inject
    public StatusOverlay(
        Client client,
        CombatAurasConfig config,
        Settings settings,
        SpriteManager spriteManager,
        ItemManager itemManager,
        ProceduralRenderer renderer,
        CombatStateTracker combatState,
        CombatSpellTracker spellTracker,
        ImpactTrackers impacts,
        IdleTracker idleTracker,
        UnpottedTracker unpottedTracker,
        ChatTriggers chatTriggers,
        CustomMessages messages,
        ReminderPipeline reminders
    )
    {
        this.client = client;
        this.config = config;
        this.settings = settings;
        this.spriteManager = spriteManager;
        this.itemManager = itemManager;
        this.renderer = renderer;
        this.combatState = combatState;
        this.spellTracker = spellTracker;
        this.impacts = impacts;
        this.idleTracker = idleTracker;
        this.unpottedTracker = unpottedTracker;
        this.chatTriggers = chatTriggers;
        this.messages = messages;
        this.reminders = reminders;

        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.UNDER_WIDGETS);
        setPriority(PRIORITY_LOW);
    }

    /** Client thread: forget everything sampled or timed, so no warning carries over a logout, hop or account switch. */
    public void resetState()
    {
        Arrays.fill(liveSeverity, 0f);
        Arrays.fill(statusActiveSince, 0L);
        effects.clear();
        prayerLowSince = 0L;
        previewStyleId = 0;
    }

    /**
     * Client thread (game tick): samples skills, varps and varbits for the threshold warnings.
     */
    public void updateClientState()
    {
        if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
        {
            return;
        }
        SettingsSnapshot s = settings.get();
        cachedSpellbook = client.getVarbitValue(VarbitID.SPELLBOOK);

        liveSeverity[StatusEffect.LOW_HEALTH.ordinal()] = enabled(s, StatusEffect.LOW_HEALTH)
            ? thresholdSeverity(client.getBoostedSkillLevel(Skill.HITPOINTS), client.getRealSkillLevel(Skill.HITPOINTS),
                config.lowHealthThreshold(), config.lowHealthEscalation(), true)
            : 0f;

        boolean prayerGate = !config.prayerActiveOnly() || client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE) != 0;
        liveSeverity[StatusEffect.LOW_PRAYER.ordinal()] = enabled(s, StatusEffect.LOW_PRAYER) && prayerGate
            ? thresholdSeverity(client.getBoostedSkillLevel(Skill.PRAYER), client.getRealSkillLevel(Skill.PRAYER),
                config.lowPrayerThreshold(), config.lowPrayerEscalation(), false)
            : 0f;

        int poisonVar = client.getVarpValue(VarPlayerID.POISON);
        // Poisoned / envenomed, or the matching immunity just ran out (shown with this section's look and duration)
        long now = System.nanoTime();
        boolean venomOn = poisonVar >= 1_000_000 || reminders.immunityEnded(PotionEffect.ANTIVENOM, s,
            s.statusDurationSeconds(StatusEffect.VENOM.ordinal()), now);
        boolean poisonOn = (poisonVar > 0 && poisonVar < 1_000_000) || reminders.immunityEnded(PotionEffect.ANTIPOISON, s,
            s.statusDurationSeconds(StatusEffect.POISON.ordinal()), now);
        liveSeverity[StatusEffect.VENOM.ordinal()] = venomOn && enabled(s, StatusEffect.VENOM) ? 0.75f : 0f;
        liveSeverity[StatusEffect.POISON.ordinal()] = poisonOn && enabled(s, StatusEffect.POISON) ? 0.65f : 0f;
        liveSeverity[StatusEffect.DISEASE.ordinal()] = enabled(s, StatusEffect.DISEASE) && client.getVarpValue(VarPlayerID.DISEASE) > 0 ? 0.65f : 0f;

        boolean specGate = enabled(s, StatusEffect.SPEC_READY) && ReminderPolicy.combatGate(config.specOnlyInCombat(), combatState);
        liveSeverity[StatusEffect.SPEC_READY.ordinal()] = specGate
            && client.getVarpValue(VarPlayerID.SA_ENERGY) / 10 >= config.specThresholdPercent() ? 0.65f : 0f;

        float run = 0f;
        if (enabled(s, StatusEffect.LOW_RUN_ENERGY) && ReminderPolicy.combatGate(config.lowRunOnlyInCombat(), combatState))
        {
            int runPct = client.getEnergy() / 100;
            int thresh = config.lowRunThreshold();
            if (runPct <= thresh)
            {
                run = Math.min(1f, 0.30f + (thresh - runPct) / (float) Math.max(1, thresh) * 0.70f);
            }
        }
        liveSeverity[StatusEffect.LOW_RUN_ENERGY.ordinal()] = run;
    }

    private static boolean enabled(SettingsSnapshot s, StatusEffect effect)
    {
        return s.statusEnabled(effect.ordinal());
    }

    /**
     * Severity of a "below threshold %" warning, escalating with depth below it.
     */
    static float thresholdSeverity(int current, int max, int thresholdPercent, int escalation, boolean requireAlive)
    {
        float pct = current * 100f / Math.max(1, max);
        if (pct > thresholdPercent || (requireAlive && current <= 0))
        {
            return 0f;
        }
        float raw = (thresholdPercent - pct) / Math.max(1f, thresholdPercent);
        return Math.min(1f, 0.25f + raw * (0.75f + 0.35f * (escalation / 100f)));
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
        {
            return null;
        }
        SettingsSnapshot s = settings.get();
        long nowNanos = System.nanoTime();

        if (!isPrayerLow())
        {
            prayerLowSince = 0L;
        }
        else if (prayerLowSince == 0L)
        {
            prayerLowSince = nowNanos;
        }
        effects.begin(nowNanos);
        showStatuses(s, nowNanos);
        int rawSpellCount = s.anyDebugPreview
            ? collectDebugSpells(s)
            : spellTracker.collectReadySpells(combatState, s, cachedSpellbook, true, readySpellOrdinals, readySpellColors);
        int readySpellCount = filterSpellsByDuration(s, rawSpellCount, nowNanos);
        showSpells(s, readySpellCount);
        showItems(s);
        showMessages(s, nowNanos);
        showStylePreview(s, nowNanos);
        effects.end();

        renderer.render(graphics, client.getCanvasWidth(), client.getCanvasHeight(), nowNanos, s,
            client, spriteManager, itemManager, effects);
        return null;
    }

    private void showStatuses(SettingsSnapshot s, long nowNanos)
    {
        Arrays.fill(rawStatusSeverities, 0f);

        if (s.anyDebugPreview)
        {
            for (StatusEffect e : STATUSES)
            {
                if (s.statusDebug(e.ordinal()))
                {
                    rawStatusSeverities[e.ordinal()] = s.previewIntensity;
                }
                applyDuration(e.ordinal(), 0, nowNanos);
            }
        }
        else
        {
            for (StatusEffect e : STATUSES)
            {
                int i = e.ordinal();
                rawStatusSeverities[i] = s.statusEnabled(i) ? liveSeverity(e, nowNanos) : 0f;
                applyDuration(i, s.statusDurationSeconds(i), nowNanos);
            }
        }

        for (StatusEffect e : STATUSES)
        {
            int i = e.ordinal();
            boolean shower = s.statusShower(i) && (e.getShowerSpriteId() > 0 || e.getShowerItemId() > 0);
            if (rawStatusSeverities[i] <= 0.005f || (!s.statusGlow(i) && !shower))
            {
                continue;
            }
            ScreenEffects.Effect effect = effects.show(key(KIND_STATUS, 0, i), s.statusColor(i), s.statusStyle(i))
                .glow(s.statusGlow(i), rawStatusSeverities[i], s.statusPulse(i), false);
            if (shower)
            {
                effect.icon(e.getShowerSpriteId(), e.getShowerItemId());
            }
            if (isImpact(e))
            {
                effect.instant(); // hit flashes (damage, poison / venom ticks) never ease in
            }
        }
    }

    /** Current severity of one warning: tick-sampled ones from {@link #updateClientState}, the rest from their trackers. */
    private float liveSeverity(StatusEffect effect, long nowNanos)
    {
        switch (effect)
        {
            case DAMAGE:
            {
                SettingsSnapshot s = settings.get();
                return impacts.damage.getSeverity(nowNanos, s.damageFlashNanos) * s.damageFlashScale;
            }
            case POISON_TICK:
                return impacts.poisonTick.getSeverity(nowNanos, 500_000_000L);
            case VENOM_TICK:
                return impacts.venomTick.getSeverity(nowNanos, 500_000_000L);
            case IDLE:
                return idleTracker.getSeverity(config, nowNanos);
            case UNPOTTED:
                return unpottedTracker.getSeverity(config, nowNanos);
            default:
                return liveSeverity[effect.ordinal()];
        }
    }

    /**
     * Shows a continuous warning for at most {@code seconds} after it starts (0 = while active); it re-arms once the
     * condition clears and comes back.
     */
    private void applyDuration(int i, int seconds, long nowNanos)
    {
        if (rawStatusSeverities[i] <= 0.01f)
        {
            rawStatusSeverities[i] = 0f;
            statusActiveSince[i] = 0L;
            return;
        }
        if (statusActiveSince[i] == 0L)
        {
            statusActiveSince[i] = nowNanos;
        }
        if (seconds > 0 && nowNanos - statusActiveSince[i] > seconds * 1_000_000_000L)
        {
            rawStatusSeverities[i] = 0f;
        }
    }

    private int collectDebugSpells(SettingsSnapshot s)
    {
        int count = 0;
        for (int i = 0; i < SPELLS.length; i++)
        {
            if (s.spellDebug(i))
            {
                readySpellOrdinals[count] = i;
                readySpellColors[count] = s.spellColor(i);
                count++;
            }
        }
        return count;
    }

    private int filterSpellsByDuration(SettingsSnapshot s, int rawCount, long nowNanos)
    {
        int session = combatState.getCombatSessionId();
        int kept = 0;
        for (int i = 0; i < rawCount; i++)
        {
            CombatSpell spell = SPELLS[readySpellOrdinals[i]];
            if (s.spellDebug(spell.ordinal()) || spellTracker.isWithinShowerDuration(spell, session, s, nowNanos))
            {
                readySpellOrdinals[kept] = readySpellOrdinals[i];
                readySpellColors[kept] = readySpellColors[i];
                kept++;
            }
        }
        return kept;
    }

    /** Item reminders; while previewing, a sample item for each previewed family instead. */
    private void showItems(SettingsSnapshot s)
    {
        if (s.anyDebugPreview)
        {
            int heart = ReminderFamily.HEART.ordinal();
            int potion = ReminderFamily.POTION.ordinal();
            if (s.familyDebug(heart))
            {
                showItem(s, HeartCooldownTracker.SATURATED_HEART_ID, s.familyColor(heart), heart);
            }
            if (s.familyDebug(potion))
            {
                showItem(s, ItemID._4DOSEDIVINECOMBAT, s.familyColor(potion), potion);
            }
            return;
        }
        for (int i = 0; i < reminders.itemCount(); i++)
        {
            showItem(s, reminders.itemId(i), reminders.itemColor(i), reminders.itemFamily(i));
        }
    }

    private void showItem(SettingsSnapshot s, int itemId, int argb, int family)
    {
        if (s.familyGlow(family) || s.familyShower(family))
        {
            effects.show(key(KIND_ITEM, family, itemId), argb, s.familyStyle(family))
                .glow(s.familyGlow(family), REMINDER_STRENGTH, s.familyPulse(family), true)
                .icon(0, s.familyShower(family) ? itemId : 0);
        }
    }

    private void showSpells(SettingsSnapshot s, int count)
    {
        for (int i = 0; i < count; i++)
        {
            int ord = readySpellOrdinals[i];
            boolean shower = s.allowIconShowers && s.spellShower(ord);
            if (s.spellGlow(ord) || shower)
            {
                effects.show(key(KIND_SPELL, 0, ord), readySpellColors[i], s.spellStyle(ord))
                    .glow(s.spellGlow(ord), REMINDER_STRENGTH, s.spellPulse(ord), true)
                    .icon(shower ? spellTracker.getResolvedSpriteId(SPELLS[ord]) : 0, 0);
            }
        }
    }

    private void showMessages(SettingsSnapshot s, long nowNanos)
    {
        List<MessageTrigger> triggers = messages.triggers();
        for (int i = 0; i < triggers.size(); i++)
        {
            MessageTrigger t = triggers.get(i);
            if (!chatTriggers.isShowing(t, nowNanos) || (s.anyDebugPreview && !chatTriggers.isPreviewing(t)))
            {
                continue;
            }
            boolean glow = s.allowScreenGlows && t.glow;
            boolean shower = s.allowIconShowers && (t.spriteId > 0 || t.itemId > 0);
            if (glow || shower)
            {
                effects.show(key(KIND_MESSAGE, 0, t.slot), t.color, s.styleIndex(t.styleId))
                    .glow(glow, 1f, t.pulse, false)
                    .icon(shower ? t.spriteId : 0, shower ? t.itemId : 0);
            }
        }
    }

    /** The side panel's Preview button: shows what a visual style looks like for a few seconds. Client thread. */
    public void previewStyle(int styleId, long nowNanos)
    {
        previewStyleId = styleId;
        previewStyleUntil = nowNanos + STYLE_PREVIEW_NANOS;
    }

    private void showStylePreview(SettingsSnapshot s, long nowNanos)
    {
        if (previewStyleId == 0)
        {
            return;
        }
        if (nowNanos - previewStyleUntil >= 0)
        {
            previewStyleId = 0;
            return;
        }
        effects.show(key(KIND_STYLE_PREVIEW, 0, previewStyleId), STYLE_PREVIEW_COLOR, s.styleIndex(previewStyleId))
            .glow(s.allowScreenGlows, 1f, 0f, true)
            .icon(s.allowIconShowers ? StatusEffect.LOW_HEALTH.getShowerSpriteId() : 0, 0);
    }

    private static long key(int kind, int group, int id)
    {
        return (long) kind << 56 | (long) group << 32 | id;
    }

    private static boolean isImpact(StatusEffect e)
    {
        return e == StatusEffect.DAMAGE || e == StatusEffect.POISON_TICK || e == StatusEffect.VENOM_TICK;
    }

    /** Whether a tick-sampled warning is live (for notifications). */
    public boolean isLive(StatusEffect effect)
    {
        return liveSeverity[effect.ordinal()] > 0.01f;
    }

    public boolean isPrayerLow()
    {
        return settings.get().statusDebug(StatusEffect.LOW_PRAYER.ordinal()) || isLive(StatusEffect.LOW_PRAYER);
    }

    /**
     * When prayer went low (System.nanoTime), for the restore glow's fade-in; 0 when not low. Updated every frame
     * by the screen overlay, so it stays current even while no restore potion is in the inventory.
     */
    public long prayerLowSinceNanos()
    {
        return prayerLowSince;
    }
}
