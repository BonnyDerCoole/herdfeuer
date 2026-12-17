package de.ron.herdfeuer.client;

import de.ron.herdfeuer.logic.BurnTimer;
import de.ron.herdfeuer.networking.HerdfeuerNetworking;
import de.ron.herdfeuer.networking.HerdfeuerNetworking.FireView;
import de.ron.herdfeuer.networking.HerdfeuerNetworking.NetworkSnapshot;
import de.ron.herdfeuer.networking.HerdfeuerNetworking.WaystoneView;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Shared network panel. Opened by the server via payload after right-clicking a lit Herdfeuer, a
 * Wegstein or using the Glutamulett. All data comes from the server snapshot; teleports are requests
 * that the server validates.
 */
public final class HerdfeuerPanelScreen extends Screen {
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 252;
    private static final int PAGE_SIZE = 5;
    private static final int ROW_HEIGHT = 28;
    private static final int ROWS_OFFSET = 58;
    private static final int FOOTER_OFFSET = 222;

    private NetworkSnapshot snapshot;
    private int page;
    private int panelLeft;
    private int panelTop;
    private boolean requestPending;

    public HerdfeuerPanelScreen(NetworkSnapshot snapshot) {
        super(Text.translatable("gui.herdfeuer.title"));
        this.snapshot = snapshot;
    }

    public static void openOrUpdate(NetworkSnapshot snapshot) {
        // Use the local receipt time as countdown base. This avoids wrong countdowns when the server
        // and client clocks differ; the server already computed the remaining values at send time.
        NetworkSnapshot received = new NetworkSnapshot(System.currentTimeMillis(), snapshot.cooldownSeconds(),
                snapshot.teleportProximity(), snapshot.canTeleportNow(), snapshot.holdingAmulet(),
                snapshot.cooldownRemainingSeconds(), snapshot.burningFires(), snapshot.fires(), snapshot.waystones());
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof HerdfeuerPanelScreen screen) {
            screen.update(received);
        } else {
            client.setScreen(new HerdfeuerPanelScreen(received));
        }
    }

    public void update(NetworkSnapshot newSnapshot) {
        this.snapshot = newSnapshot;
        this.requestPending = false;
        this.page = Math.min(this.page, maxPage());
        clearAndInit();
    }

    private int maxPage() {
        return Math.max(0, (snapshot.fires().size() - 1) / PAGE_SIZE);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        this.panelLeft = Math.max(8, (this.width - PANEL_WIDTH) / 2);
        this.panelTop = Math.max(8, (this.height - PANEL_HEIGHT) / 2);
        this.page = Math.min(this.page, maxPage());

        int footerY = panelTop + FOOTER_OFFSET;
        ButtonWidget prev = ButtonWidget.builder(Text.translatable("gui.herdfeuer.prev"), button -> {
            if (page > 0) {
                page--;
                clearAndInit();
            }
        }).dimensions(panelLeft + 12, footerY, 46, 20).build();
        prev.active = page > 0;
        addDrawableChild(prev);

        ButtonWidget next = ButtonWidget.builder(Text.translatable("gui.herdfeuer.next"), button -> {
            if (page < maxPage()) {
                page++;
                clearAndInit();
            }
        }).dimensions(panelLeft + 62, footerY, 46, 20).build();
        next.active = page < maxPage();
        addDrawableChild(next);

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.herdfeuer.refresh"), button -> {
            ClientPlayNetworking.send(new HerdfeuerNetworking.RequestSnapshotC2SPayload());
        }).dimensions(panelLeft + PANEL_WIDTH - 168, footerY, 76, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.herdfeuer.close"), button -> close())
                .dimensions(panelLeft + PANEL_WIDTH - 84, footerY, 72, 20).build());

        List<FireView> fires = snapshot.fires();
        int start = page * PAGE_SIZE;
        for (int row = 0; row < PAGE_SIZE && start + row < fires.size(); row++) {
            FireView fire = fires.get(start + row);
            int rowY = panelTop + ROWS_OFFSET + row * ROW_HEIGHT;
            ButtonWidget teleport = ButtonWidget.builder(Text.translatable("gui.herdfeuer.teleport"), button -> {
                if (requestPending) {
                    return;
                }
                requestPending = true;
                ClientPlayNetworking.send(new HerdfeuerNetworking.TeleportRequestC2SPayload(fire.id()));
            }).dimensions(panelLeft + PANEL_WIDTH - 78, rowY + 4, 66, 18).build();
            teleport.active = !requestPending && isFireBurningNow(fire) && snapshot.canTeleportNow() && cooldownSecondsLeft() <= 0;
            addDrawableChild(teleport);
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);
        context.fill(panelLeft, panelTop, panelLeft + PANEL_WIDTH, panelTop + PANEL_HEIGHT, 0xE01A1512);
        context.drawBorder(panelLeft, panelTop, PANEL_WIDTH, PANEL_HEIGHT, 0xFFB86B2A);
        context.drawBorder(panelLeft + 2, panelTop + 2, PANEL_WIDTH - 4, PANEL_HEIGHT - 4, 0x55FFC070);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int centerX = panelLeft + PANEL_WIDTH / 2;

        context.drawCenteredTextWithShadow(textRenderer, title, centerX, panelTop + 10, 0xFFFFD27A);

        String statusLine = Text.translatable("gui.herdfeuer.statusline", snapshot.burningFires(), snapshot.fires().size(),
                cooldownSecondsLeft()).getString();
        context.drawCenteredTextWithShadow(textRenderer, statusLine, centerX, panelTop + 26, 0xFFE8D9C4);

        Text access = accessText();
        context.drawCenteredTextWithShadow(textRenderer, access, centerX, panelTop + 39, 0xFFD8C8B4);
        context.fill(panelLeft + 10, panelTop + 53, panelLeft + PANEL_WIDTH - 10, panelTop + 54, 0x55FFFFFF);

        List<FireView> fires = snapshot.fires();
        int start = page * PAGE_SIZE;
        if (fires.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.herdfeuer.empty"),
                    centerX, panelTop + ROWS_OFFSET + 30, 0xFF9A938C);
        }
        int textWidth = PANEL_WIDTH - 96;
        for (int row = 0; row < PAGE_SIZE && start + row < fires.size(); row++) {
            FireView fire = fires.get(start + row);
            int rowY = panelTop + ROWS_OFFSET + row * ROW_HEIGHT;
            boolean burning = isFireBurningNow(fire);
            long remaining = remainingTicksNow(fire);
            String dimension = dimensionName(fire.dimensionId());
            String coords = fire.x() + ", " + fire.y() + ", " + fire.z();

            String line1;
            String line2;
            int color1;
            if (burning) {
                String network = fire.networkFireCount() > 1
                        ? Text.translatable("gui.herdfeuer.network.connected", fire.networkFireCount(), fire.networkWaystoneCount()).getString()
                        : Text.translatable("gui.herdfeuer.network.single").getString();
                line1 = Text.translatable("gui.herdfeuer.entry.burning", start + row + 1, fire.ownerName(), network).getString();
                long burningFor = fire.burningForTicks() + Math.max(0L, elapsedMillis() / 50L);
                line2 = Text.translatable("gui.herdfeuer.entry.burning.details", dimension, coords,
                        BurnTimer.formatTicks(burningFor), BurnTimer.formatTicks(remaining), fire.integrityPercent()).getString();
                color1 = 0xFFFFE2B8;
            } else {
                line1 = Text.translatable("gui.herdfeuer.entry.out", start + row + 1, fire.ownerName()).getString();
                line2 = Text.translatable("gui.herdfeuer.entry.out.details", dimension, coords).getString();
                color1 = 0xFF9A938C;
            }
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(line1, textWidth), panelLeft + 12, rowY + 2, color1);
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(line2, textWidth), panelLeft + 12, rowY + 14, 0xFFB7AA9A);
            if (row < PAGE_SIZE - 1) {
                context.fill(panelLeft + 10, rowY + ROW_HEIGHT - 2, panelLeft + PANEL_WIDTH - 10, rowY + ROW_HEIGHT - 1, 0x22FFFFFF);
            }
        }

        String waystoneLine = waystoneSummary();
        context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(waystoneLine, PANEL_WIDTH - 24),
                panelLeft + 12, panelTop + 200, 0xFFA9C7D8);
        String pageLabel = Text.translatable("gui.herdfeuer.page", page + 1, maxPage() + 1).getString();
        context.drawCenteredTextWithShadow(textRenderer, pageLabel, panelLeft + 132, panelTop + FOOTER_OFFSET + 6, 0xFFD8C8B4);

        if (!snapshot.canTeleportNow()) {
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(
                            Text.translatable("gui.herdfeuer.hint.access").getString(), PANEL_WIDTH - 24),
                    panelLeft + 12, panelTop + 212, 0xFFFF9A7A);
        } else if (cooldownSecondsLeft() > 0) {
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(
                            Text.translatable("gui.herdfeuer.hint.cooldown", cooldownSecondsLeft()).getString(), PANEL_WIDTH - 24),
                    panelLeft + 12, panelTop + 212, 0xFFFFC27A);
        }
    }

    private Text accessText() {
        if (snapshot.canTeleportNow()) {
            if (snapshot.holdingAmulet()) {
                return Text.translatable("gui.herdfeuer.access.amulet").formatted(Formatting.GREEN);
            }
            return Text.translatable("gui.herdfeuer.access.near").formatted(Formatting.GREEN);
        }
        return Text.translatable("gui.herdfeuer.access.none", snapshot.teleportProximity()).formatted(Formatting.RED);
    }

    private String waystoneSummary() {
        List<WaystoneView> waystones = snapshot.waystones();
        if (waystones.isEmpty()) {
            return Text.translatable("gui.herdfeuer.waystones.none").getString();
        }
        StringBuilder builder = new StringBuilder();
        int shown = Math.min(3, waystones.size());
        for (int i = 0; i < shown; i++) {
            WaystoneView stone = waystones.get(i);
            if (i > 0) {
                builder.append(" · ");
            }
            builder.append(dimensionName(stone.dimensionId())).append(' ')
                    .append(stone.x()).append(", ").append(stone.y()).append(", ").append(stone.z());
        }
        if (waystones.size() > shown) {
            builder.append(" …");
        }
        return Text.translatable("gui.herdfeuer.waystones.summary", waystones.size(), builder.toString()).getString();
    }

    private static String dimensionName(String dimensionId) {
        return Text.translatableWithFallback("dimension." + dimensionId.replace(':', '.'), dimensionId).getString();
    }

    private long elapsedMillis() {
        return Math.max(0L, System.currentTimeMillis() - snapshot.sentAtMillis());
    }

    private long remainingTicksNow(FireView fire) {
        long elapsedTicks = elapsedMillis() / 50L;
        return Math.max(0L, fire.remainingTicks() - elapsedTicks);
    }

    private boolean isFireBurningNow(FireView fire) {
        return fire.burning() && remainingTicksNow(fire) > 0L;
    }

    private int cooldownSecondsLeft() {
        long elapsedSeconds = elapsedMillis() / 1000L;
        return (int) Math.max(0L, snapshot.cooldownRemainingSeconds() - elapsedSeconds);
    }
}
