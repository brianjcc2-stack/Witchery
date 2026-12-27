package com.brianchirinos.witcheryexpansion.client;

import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.codex.CodexEntry;
import com.brianchirinos.witcheryexpansion.codex.CodexRegistry;
import com.brianchirinos.witcheryexpansion.codex.WitcheryGuideData;
import com.brianchirinos.witcheryexpansion.coven.CovenTask;
import com.brianchirinos.witcheryexpansion.coven.CovenTaskManager;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.coven.WeeklyQuestEngine;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.network.BabaYagaAskPacket;
import com.brianchirinos.witcheryexpansion.network.CovenActionPacket;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.network.PathActionPacket;
import com.brianchirinos.witcheryexpansion.network.UnlockSkillPacket;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.progression.SkillNode;
import com.brianchirinos.witcheryexpansion.progression.SkillRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Simplified 4-tab Coven Grimoire UI:
 * 1. Historia  — Calm overview framed as Baba Yaga's Chronicle (current chapter + next step + key stats)
 * 2. Magia     — Sub-toggle between Vocaciones (branches & skills) and Sendas (major paths)
 * 3. Grimorio  — Sub-toggle between Simbología (81 spells) and Códice (lore & unlocks), 6 roomy rows/page
 * 4. Aquelarre — Clean contract, weekly decree, coven count, and actions
 */
public class GrimoireScreen extends Screen {
    private enum Tab {
        STORY,
        MAGIC,
        BOOK,
        COVEN
    }

    private enum BookSubtab {
        SYMBOLOGY,
        CODEX,
        GUIDE
    }

    private Tab activeTab = Tab.STORY;
    private boolean showPathsSubtab = false;   // Inside MAGIC tab
    private BookSubtab bookSubtab = BookSubtab.SYMBOLOGY; // Inside BOOK tab

    private MagicBranch selectedBranch = MagicBranch.ALCHEMY;
    private SymbologySpell.School selectedSchool = SymbologySpell.School.CHARMS;
    private CodexEntry.Category selectedCategory = CodexEntry.Category.RITUAL;

    private MajorPath inspectedPath = null;
    private boolean pathInitializedFromPlayer = false;
    private int pathLevelPage = 0;

    private int symbologyPage = 0;
    private int codexPage = 0;
    private int guidePage = 0;

    private EditBox babaInput;
    private static String lastBabaReply = "";

    public static void setBabaYagaReply(String reply) {
        lastBabaReply = reply == null ? "" : reply;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof GrimoireScreen gs && gs.activeTab == Tab.STORY) {
            gs.rebuildWidgets();
        }
    }

    private int left;
    private int top;
    private static final int PANEL_W = 408;
    private static final int PANEL_H = 236;
    private static final int ROWS_PER_PAGE = 6;
    private static final int GUIDE_PER_PAGE = 2;

    public GrimoireScreen() {
        super(Component.translatable("screen.witchery_expansion.grimoire"));
    }

    @Override
    protected void init() {
        this.left = (this.width - PANEL_W) / 2;
        this.top = Math.max(26, (this.height - PANEL_H) / 2);

        if (!pathInitializedFromPlayer) {
            IPlayerMagicData d = getClientData();
            if (d != null) {
                this.inspectedPath = d.getMajorPath() != MajorPath.NONE ? d.getMajorPath() : MajorPath.ANIMAGUS;
                if (d.getPrimarySpecialty() != null) {
                    this.selectedBranch = d.getPrimarySpecialty();
                }
                pathInitializedFromPlayer = true;
            }
        }
        rebuildWidgets();
    }

    private void switchTab(Tab tab) {
        this.activeTab = tab;
        this.rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();

        int tabW = 99;
        int tabGap = 4;
        int tabY = top - 22;
        addTabBtn(0, tabW, tabGap, tabY, Component.literal("Historia"), Tab.STORY);
        addTabBtn(1, tabW, tabGap, tabY, Component.literal("Magia"), Tab.MAGIC);
        addTabBtn(2, tabW, tabGap, tabY, Component.literal("Grimorio"), Tab.BOOK);
        addTabBtn(3, tabW, tabGap, tabY, Component.literal("Aquelarre"), Tab.COVEN);

        IPlayerMagicData data = getClientData();
        if (data == null) return;

        switch (activeTab) {
            case STORY -> {
                int inputW = PANEL_W - 118;
                int inputY = top + PANEL_H - 42;
                this.babaInput = new EditBox(this.font, left + 18, inputY, inputW, 18,
                        Component.literal("Pregunta a Baba Yaga"));
                this.babaInput.setMaxLength(160);
                this.babaInput.setHint(Component.literal("Pregunta: varita, altar, horno, vampiro..."));
                this.addRenderableWidget(this.babaInput);

                this.addRenderableWidget(Button.builder(Component.literal("Consultar"), b -> submitBabaQuestion())
                        .bounds(left + 18 + inputW + 6, inputY, 76, 18).build());

                if (!lastBabaReply.isEmpty()) {
                    this.addRenderableWidget(Button.builder(Component.literal("✕"), b -> {
                        lastBabaReply = "";
                        this.rebuildWidgets();
                    }).bounds(left + PANEL_W - 32, top + 49, 14, 13).build());
                }
            }
            case MAGIC -> {
                Button vBtn = Button.builder(Component.literal("Vocaciones"), b -> {
                    this.showPathsSubtab = false;
                    this.rebuildWidgets();
                }).bounds(left + 10, top + 8, 92, 17).build();
                vBtn.active = showPathsSubtab;
                addRenderableWidget(vBtn);

                Button pBtn = Button.builder(Component.literal("Sendas del Alma"), b -> {
                    this.showPathsSubtab = true;
                    this.rebuildWidgets();
                }).bounds(left + 106, top + 8, 100, 17).build();
                pBtn.active = !showPathsSubtab;
                addRenderableWidget(pBtn);

                if (showPathsSubtab) {
                    initPathsWidgets(data);
                } else {
                    initBranchesWidgets(data);
                }
            }
            case BOOK -> {
                Button sBtn = Button.builder(Component.literal("Simbología"), b -> {
                    this.bookSubtab = BookSubtab.SYMBOLOGY;
                    this.rebuildWidgets();
                }).bounds(left + 10, top + 8, 82, 17).build();
                sBtn.active = (bookSubtab != BookSubtab.SYMBOLOGY);
                addRenderableWidget(sBtn);

                Button cBtn = Button.builder(Component.literal("Códice"), b -> {
                    this.bookSubtab = BookSubtab.CODEX;
                    this.rebuildWidgets();
                }).bounds(left + 96, top + 8, 66, 17).build();
                cBtn.active = (bookSubtab != BookSubtab.CODEX);
                addRenderableWidget(cBtn);

                Button gBtn = Button.builder(Component.literal("Guía Base"), b -> {
                    this.bookSubtab = BookSubtab.GUIDE;
                    this.rebuildWidgets();
                }).bounds(left + 166, top + 8, 78, 17).build();
                gBtn.active = (bookSubtab != BookSubtab.GUIDE);
                addRenderableWidget(gBtn);

                switch (bookSubtab) {
                    case SYMBOLOGY -> initSymbologyWidgets();
                    case CODEX -> initCodexWidgets();
                    case GUIDE -> initGuideWidgets();
                }
            }
            case COVEN -> initCovenWidgets(data);
        }
    }

    private void submitBabaQuestion() {
        String q = babaInput != null ? babaInput.getValue().trim() : "";
        ModNetwork.CHANNEL.sendToServer(new BabaYagaAskPacket(q));
        if (babaInput != null) {
            babaInput.setValue("");
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (activeTab == Tab.STORY && babaInput != null && babaInput.isFocused() && (keyCode == 257 || keyCode == 335)) {
            submitBabaQuestion();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void addTabBtn(int idx, int tabW, int tabGap, int tabY, Component label, Tab target) {
        Button b = Button.builder(label, btn -> switchTab(target))
                .bounds(left + idx * (tabW + tabGap), tabY, tabW, 20).build();
        b.active = (activeTab != target);
        addRenderableWidget(b);
    }

    private void initBranchesWidgets(IPlayerMagicData data) {
        int bx = left + 10;
        int by = top + 34;
        for (MagicBranch branch : MagicBranch.values()) {
            MagicBranch current = branch;
            String prefix = branch == data.getPrimarySpecialty() ? "★ "
                    : (branch == data.getSecondarySpecialty() ? "✦ " : "");
            Component label = Component.literal(prefix).append(Component.translatable(branch.getTranslationKey()));
            Button btn = Button.builder(label, b -> {
                this.selectedBranch = current;
                this.rebuildWidgets();
            }).bounds(bx, by, 108, 18).build();
            btn.active = (branch != selectedBranch);
            addRenderableWidget(btn);
            by += 21;
        }

        Button primBtn = Button.builder(Component.literal("★ Principal"), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(
                        PathActionPacket.ACTION_SET_PRIMARY_SPECIALTY, selectedBranch.ordinal())))
                .bounds(left + PANEL_W - 146, top + 8, 72, 17).build();
        primBtn.active = data.getPrimarySpecialty() != selectedBranch;
        addRenderableWidget(primBtn);

        Button secBtn = Button.builder(Component.literal("✦ Secund."), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(
                        PathActionPacket.ACTION_SET_SECONDARY_SPECIALTY, selectedBranch.ordinal())))
                .bounds(left + PANEL_W - 70, top + 8, 60, 17).build();
        secBtn.active = data.getSecondarySpecialty() != selectedBranch && data.getPrimarySpecialty() != selectedBranch;
        addRenderableWidget(secBtn);

        List<SkillNode> nodes = SkillRegistry.byBranch(selectedBranch);
        int nx = left + 128;
        int ny = top + 84;
        for (SkillNode node : nodes) {
            boolean unlocked = data.hasSkill(node.id());
            boolean canUnlock = data.canUnlockSkill(node.id());
            String icon = unlocked ? "✔ " : (canUnlock ? "+ " : "🔒 ");
            Component btnText = Component.literal(icon + "[T" + node.tier() + "] ")
                    .append(Component.translatable(node.getTranslationKey()))
                    .append(Component.literal(" (" + node.cost() + "p)"));
            Button nodeBtn = Button.builder(btnText, b ->
                    ModNetwork.CHANNEL.sendToServer(new UnlockSkillPacket(node.id())))
                    .bounds(nx, ny, 270, 18).build();
            nodeBtn.active = canUnlock;
            addRenderableWidget(nodeBtn);
            ny += 36;
        }
    }

    private void initSymbologyWidgets() {
        int x = left + 10;
        int y = top + 32;
        int btnW = 84;
        for (SymbologySpell.School school : SymbologySpell.School.values()) {
            SymbologySpell.School cur = school;
            Button btn = Button.builder(Component.literal(school.label), b -> {
                this.selectedSchool = cur;
                this.symbologyPage = 0;
                this.rebuildWidgets();
            }).bounds(x, y, btnW, 17).build();
            btn.active = (school != selectedSchool);
            addRenderableWidget(btn);
            x += btnW + 3;
        }

        List<SymbologySpell> spells = SymbologyRegistry.all().stream()
                .filter(s -> s.school() == selectedSchool).toList();
        int maxPage = Math.max(0, (spells.size() - 1) / ROWS_PER_PAGE);
        addPagerButtons(y, maxPage, symbologyPage, () -> {
            if (symbologyPage > 0) symbologyPage--;
        }, () -> {
            if (symbologyPage < maxPage) symbologyPage++;
        });
    }

    private void initCodexWidgets() {
        int x = left + 10;
        int y = top + 32;
        int btnW = 55;
        for (CodexEntry.Category cat : CodexEntry.Category.values()) {
            CodexEntry.Category current = cat;
            Component label = Component.translatable("codex_cat.witchery_expansion." + cat.name().toLowerCase());
            Button btn = Button.builder(label, b -> {
                this.selectedCategory = current;
                this.codexPage = 0;
                this.rebuildWidgets();
            }).bounds(x, y, btnW, 17).build();
            btn.active = (cat != selectedCategory);
            addRenderableWidget(btn);
            x += btnW + 2;
        }

        List<CodexEntry> list = CodexRegistry.all().stream()
                .filter(e -> e.category() == selectedCategory).toList();
        int maxPage = Math.max(0, (list.size() - 1) / ROWS_PER_PAGE);
        addPagerButtons(y, maxPage, codexPage, () -> {
            if (codexPage > 0) codexPage--;
        }, () -> {
            if (codexPage < maxPage) codexPage++;
        });
    }

    private void initGuideWidgets() {
        List<WitcheryGuideData.GuidePage> pages = WitcheryGuideData.all();
        int maxPage = Math.max(0, (pages.size() - 1) / GUIDE_PER_PAGE);
        addPagerButtons(top + 32, maxPage, guidePage, () -> {
            if (guidePage > 0) guidePage--;
        }, () -> {
            if (guidePage < maxPage) guidePage++;
        });
    }

    private void addPagerButtons(int y, int maxPage, int currentPage, Runnable onPrev, Runnable onNext) {
        Button prev = Button.builder(Component.literal("◀"), b -> {
            onPrev.run();
            rebuildWidgets();
        }).bounds(left + PANEL_W - 52, y, 20, 17).build();
        prev.active = currentPage > 0;
        addRenderableWidget(prev);

        Button next = Button.builder(Component.literal("▶"), b -> {
            onNext.run();
            rebuildWidgets();
        }).bounds(left + PANEL_W - 29, y, 20, 17).build();
        next.active = currentPage < maxPage;
        addRenderableWidget(next);
    }

    private void initPathsWidgets(IPlayerMagicData data) {
        int sx = left + 10;
        int sy = top + 31;
        int sw = 62;
        for (MajorPath mp : MajorPath.selectablePaths()) {
            MajorPath cur = mp;
            String mark = data.getMajorPath() == mp ? "● " : "";
            Component lbl = Component.literal(mark).append(Component.translatable("path.witchery_expansion.short." + mp.getId()));
            Button b = Button.builder(lbl, btn -> {
                this.inspectedPath = cur;
                this.rebuildWidgets();
            }).bounds(sx, sy, sw, 17).build();
            b.active = (this.inspectedPath != cur);
            addRenderableWidget(b);
            sx += sw + 3;
        }

        if (inspectedPath != null) {
            Button p1 = Button.builder(Component.literal("Nvl 1-5"), b -> {
                this.pathLevelPage = 0;
                this.rebuildWidgets();
            }).bounds(left + PANEL_W - 110, top + 96, 48, 15).build();
            p1.active = (pathLevelPage != 0);
            addRenderableWidget(p1);

            Button p2 = Button.builder(Component.literal("Nvl 6-10"), b -> {
                this.pathLevelPage = 1;
                this.rebuildWidgets();
            }).bounds(left + PANEL_W - 58, top + 96, 48, 15).build();
            p2.active = (pathLevelPage != 1);
            addRenderableWidget(p2);
        }

        int btnY = top + PANEL_H - 27;
        addRenderableWidget(Button.builder(Component.literal("Metamorf."), b -> {
            ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_TOGGLE_MORPH));
            this.onClose();
        }).bounds(left + 10, btnY, 76, 18).build());

        Button actBtn = Button.builder(Component.literal("Habilidad"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_PATH_ACTIVE_ABILITY));
            this.onClose();
        }).bounds(left + 90, btnY, 74, 18).build();
        actBtn.active = data.getMajorPath() != MajorPath.NONE;
        addRenderableWidget(actBtn);

        Button packBtn = Button.builder(Component.literal("Aliados"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_PATH_SUMMON_ALLIES));
            this.onClose();
        }).bounds(left + 168, btnY, 68, 18).build();
        packBtn.active = data.getMajorPath() != MajorPath.NONE;
        addRenderableWidget(packBtn);

        Button vaultBtn = Button.builder(Component.literal("Bóveda"), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_OPEN_VOID_VAULT)))
                .bounds(left + 240, btnY, 72, 18).build();
        vaultBtn.active = data.getEffectiveSpiritLevel() >= 8
                || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative());
        addRenderableWidget(vaultBtn);

        Button petBtn = Button.builder(Component.literal("Familiar"), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_TOGGLE_FAMILIAR_POCKET)))
                .bounds(left + 316, btnY, 82, 18).build();
        petBtn.active = !data.getFamiliarType().isEmpty();
        addRenderableWidget(petBtn);
    }

    private void initCovenWidgets(IPlayerMagicData data) {
        int btnY = top + PANEL_H - 27;
        addRenderableWidget(Button.builder(Component.literal("Pedir Tarea"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_REQUEST_TASK)))
                .bounds(left + 10, btnY, 78, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Entregar"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_DELIVER_TASK)))
                .bounds(left + 92, btnY, 72, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Semanal"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_SHOW_WEEKLY)))
                .bounds(left + 168, btnY, 68, 18).build());

        addRenderableWidget(Button.builder(Component.literal("Consejero"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_ADVISOR)))
                .bounds(left + 240, btnY, 76, 18).build());

        Button auraBtn = Button.builder(Component.literal("Aura: " + (data.isAuraEnabled() ? "SÍ" : "NO")), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_TOGGLE_AURA)))
                .bounds(left + 320, btnY, 78, 18).build();
        auraBtn.active = data.isGrandMasterSpecialist()
                || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative());
        addRenderableWidget(auraBtn);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEE16121C);
        graphics.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF7B5EA7);

        IPlayerMagicData data = getClientData();
        if (data != null) {
            switch (activeTab) {
                case STORY -> renderStory(graphics, data);
                case MAGIC -> {
                    if (showPathsSubtab) {
                        renderPaths(graphics, data);
                    } else {
                        renderBranches(graphics, data);
                    }
                }
                case BOOK -> {
                    switch (bookSubtab) {
                        case SYMBOLOGY -> renderSymbology(graphics, data);
                        case CODEX -> renderCodex(graphics, data);
                        case GUIDE -> renderGuide(graphics);
                    }
                }
                case COVEN -> renderCoven(graphics, data);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderStory(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 18;
        int y = top + 12;
        int cardW = PANEL_W - 36;

        // Clean Header
        g.drawString(font, "Grimorio de la Bruja", x, y, 0xE8D5FF);
        g.drawString(font, "Nivel " + data.getMagicLevel() + "  ·  Puntos: " + data.getSkillPoints(),
                left + PANEL_W - 140, y, 0xFFD166);
        y += 13;

        // XP bar
        float xpRatio = data.getXpForNextLevel() > 0 ? Math.min(1f, data.getXp() / data.getXpForNextLevel()) : 0f;
        g.fill(x, y, x + cardW, y + 5, 0xFF2D2638);
        g.fill(x, y, x + Math.round(cardW * xpRatio), y + 5, 0xFFC77DFF);
        y += 9;
        g.drawString(font, String.format("XP: %.0f / %.0f   |   Infusión: %s (%.0f/%.0f)",
                data.getXp(), data.getXpForNextLevel(),
                localizeInfusion(data.getInfusionType()),
                data.getInfusionEnergy(), data.getMaxInfusionEnergy()), x, y, 0xC8B8E0);
        y += 14;

        // Story Chapter Card — Crónicas de Baba Yaga (roomy 100px box with scissor clipping!)
        String[] chapter = computeStoryChapter(data);
        int cardTop = y - 1;
        int cardH = 100;
        g.fill(x - 4, cardTop, x + cardW + 4, cardTop + cardH, 0x88241A32);
        g.renderOutline(x - 4, cardTop, cardW + 8, cardH, 0xFF6B4C93);
        g.drawString(font, "✦ " + (lastBabaReply.isEmpty() ? chapter[0] : "Respuesta de Baba Yaga"), x + 4, cardTop + 4, 0xFFD166);
        String body = lastBabaReply.isEmpty() ? chapter[1] : lastBabaReply;
        g.enableScissor(x, cardTop + 16, x + cardW, cardTop + cardH - (lastBabaReply.isEmpty() ? 18 : 4));
        g.drawWordWrap(font, Component.literal(body), x + 4, cardTop + 17, cardW - 8, 0xEFE6FA);
        g.disableScissor();
        if (lastBabaReply.isEmpty()) {
            g.drawString(font, "Siguiente: " + chapter[2], x + 4, cardTop + cardH - 14, 0x80ED99);
        }
        y = cardTop + cardH + 9;

        // Clean 3-row Identity Summary
        String prim = data.getPrimarySpecialty() != null
                ? Component.translatable(data.getPrimarySpecialty().getTranslationKey()).getString()
                + " (R" + data.getBranchRank(data.getPrimarySpecialty()) + ")"
                : "Sin elegir (pestaña Magia)";
        String pathTxt = Component.translatable(data.getMajorPath().getTranslationKey()).getString()
                + (data.getMajorPath() != MajorPath.NONE ? " Nvl " + data.getMajorPathLevel() + "/10" : "");
        String famTxt = data.getFamiliarType().isEmpty()
                ? "Sin vincular"
                : localizeFamiliar(data.getFamiliarType()) + " Nvl " + data.getFamiliarLevel() + "/10";

        g.drawString(font, "Especialidad:  " + prim + "   ·   Senda: " + pathTxt, x, y, 0xFFEA00);
        y += 14;
        g.drawString(font, "Familiar:      " + famTxt + "   ·   Horrocrux: " + (data.hasHorrocrux() ? "Activo" : "No"), x, y, 0x95D5B2);

        // Minimal Footer
        int footY = top + PANEL_H - 17;
        String status = "Integrado con Witchery";
        g.drawString(font, status + "  ·  También puedes usar /baba <pregunta> en chat", x, footY, 0x8F85A3);
    }

    private static String[] computeStoryChapter(IPlayerMagicData data) {
        if ("none".equalsIgnoreCase(data.getInfusionType())) {
            return new String[]{
                    "Capítulo I — Tu Primera Infusión del Alma",
                    "En Witchery todo inicia sintonizando una Infusión (Luz, Alma del Mundo, Otro Lado o Infernal).",
                    "Usa la Mano de Bruja + Shift+Clic der. en una Vela Ritual encendida."
            };
        }
        if (data.getMagicLevel() < 3 && data.getPrimarySpecialty() == null) {
            return new String[]{
                    "Capítulo II — El Despertar del Caldero",
                    "Ya canalizas una Infusión. Ahora elige tu Especialidad para potenciar tu magia.",
                    "Abre 'Magia' y elige tu Especialidad principal."
            };
        }
        if (data.getMajorPath() == MajorPath.NONE) {
            return new String[]{
                    "Capítulo III — La Encrucijada del Alma",
                    "Cuando domines tu base, puedes jurar una Senda Mayor mediante un ritual.",
                    "Explora las 6 opciones en 'Sendas' (Auror, Tenebroso, Vampiro, Licántropo, Animago, Espiritual)."
            };
        }
        if (data.getRecruitedCovenCount() < 2) {
            return new String[]{
                    "Capítulo IV — El Llamado del Aquelarre",
                    "Ninguna bruja sobrevive sola a la Inquisición. Reúne hermanas bajo tu círculo.",
                    "Usa el Faro del Sabbat o pide una tarea en 'Aquelarre'."
            };
        }
        return new String[]{
                "Capítulo V — Leyenda del Bosque Viejo",
                "Tu nombre resuena en el velo entre mundos. Baba Yaga te reconoce como igual.",
                "Domina tus hechizos de Simbología y lidera tu Aquelarre."
        };
    }

    private void renderBranches(GuiGraphics g, IPlayerMagicData data) {
        int rx = left + 128;
        int ry = top + 34;

        int rank = data.getBranchRank(selectedBranch);
        int bxp = data.getBranchXp(selectedBranch);
        int nextXp = data.getBranchXpForNextRank(selectedBranch);

        g.drawString(font, Component.translatable(selectedBranch.getTranslationKey()).getString()
                + "  —  Rango " + rank + "/10", rx, ry, selectedBranch.getColor());
        ry += 13;

        float ratio = nextXp > 0 ? Math.min(1f, (float) bxp / nextXp) : 1f;
        g.fill(rx, ry, rx + 266, ry + 5, 0xFF2D2638);
        g.fill(rx, ry, rx + Math.round(266 * ratio), ry + 5, selectedBranch.getColor());
        ry += 10;
        g.drawString(font, Component.translatable(selectedBranch.getDescriptionKey()), rx, ry, 0xD8CCF0);

        List<SkillNode> nodes = SkillRegistry.byBranch(selectedBranch);
        int ny = top + 104;
        for (SkillNode node : nodes) {
            g.drawString(font, Component.translatable(node.getDescriptionKey()), rx + 4, ny, 0xB8A9CE);
            ny += 36;
        }
    }

    private void renderPaths(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 12;
        int y = top + 54;
        MajorPath p = inspectedPath != null ? inspectedPath : MajorPath.ANIMAGUS;
        boolean isActive = data.getMajorPath() == p;

        g.fill(x - 2, y - 2, left + PANEL_W - 10, y + 36, 0x88221A2E);
        String badge = isActive ? " [ACTIVA Nvl " + data.getMajorPathLevel() + "/10]" : "";
        g.drawString(font, Component.translatable(p.getTranslationKey()).getString() + badge,
                x + 4, y + 3, p.getColor());
        g.drawString(font, Component.translatable(p.getSummaryKey()), x + 4, y + 17, 0xEFE6FA);

        y += 44;
        g.drawString(font, "Progresión (" + (pathLevelPage == 0 ? "Niveles 1–5" : "Niveles 6–10") + "):",
                x + 2, y, 0xFFD166);
        y += 15;

        int startLvl = pathLevelPage == 0 ? 1 : 6;
        for (int lvl = startLvl; lvl < startLvl + 5; lvl++) {
            boolean unlocked = isActive && data.getMajorPathLevel() >= lvl;
            int col = unlocked ? 0x6BFF8E : 0xC8C0D8;
            g.drawWordWrap(font, Component.literal((unlocked ? "✔ " : "○ ") + "Nvl " + lvl + ": ")
                            .append(Component.translatable(p.getLevelFeatureKey(lvl))),
                    x + 4, y, PANEL_W - 28, col);
            y += 18;
        }
    }

    private void renderSymbology(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 14;
        int y = top + 58;
        List<SymbologySpell> spells = SymbologyRegistry.all().stream()
                .filter(s -> s.school() == selectedSchool).toList();
        int maxPage = Math.max(0, (spells.size() - 1) / ROWS_PER_PAGE);
        drawPageLabel(g, symbologyPage + 1, maxPage + 1, top + 13);
        int start = symbologyPage * ROWS_PER_PAGE;
        int end = Math.min(spells.size(), start + ROWS_PER_PAGE);

        for (int i = start; i < end; i++) {
            SymbologySpell sp = spells.get(i);
            boolean locked = !sp.requiredSkillId().isEmpty() && !data.hasSkill(sp.requiredSkillId());
            int color = locked ? 0x8F859E : sp.school().rgb;
            int grade = data.getSpellMasteryGrade(sp.id());
            g.drawString(font, (locked ? "🔒 " : "✦ ") + sp.displayName()
                    + "  [" + sp.prettyStrokes() + "]  ·  " + SymbologyRegistry.toRoman(grade),
                    x, y, color);
            g.drawString(font, sp.summary(), x + 12, y + 10, 0xB8B8C8);
            y += 28;
        }
    }

    private void renderCodex(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 14;
        int y = top + 58;
        int maxW = PANEL_W - 28;
        List<CodexEntry> list = CodexRegistry.all().stream()
                .filter(e -> e.category() == selectedCategory).toList();
        int maxPage = Math.max(0, (list.size() - 1) / ROWS_PER_PAGE);
        drawPageLabel(g, codexPage + 1, maxPage + 1, top + 13);
        int start = codexPage * ROWS_PER_PAGE;
        int end = Math.min(list.size(), start + ROWS_PER_PAGE);

        for (int i = start; i < end; i++) {
            CodexEntry entry = list.get(i);
            boolean unlocked = data.hasCodexEntry(entry.id());
            String title = (unlocked ? "✔ " : "🔒 ") + Component.translatable(entry.getNameKey()).getString();
            g.drawString(font, title, x, y, unlocked ? 0x6BFF8E : 0x8F859E);

            String origin = entry.loreOrigin();
            if (origin != null && !origin.isBlank()) {
                int avail = maxW - font.width(title) - 10;
                if (avail > 35) {
                    String clipped = font.plainSubstrByWidth(origin, avail);
                    g.drawString(font, clipped, left + PANEL_W - 14 - font.width(clipped), y, 0xFFD166);
                }
            }
            g.drawString(font, font.plainSubstrByWidth(Component.translatable(entry.getDescriptionKey()).getString(), maxW - 12),
                    x + 12, y + 10, 0xB8B8C8);
            y += 28;
        }
    }

    private void renderGuide(GuiGraphics g) {
        List<WitcheryGuideData.GuidePage> pages = WitcheryGuideData.all();
        int maxPage = Math.max(0, (pages.size() - 1) / GUIDE_PER_PAGE);
        g.drawString(font, "Referencia Rápida: Witchery Base + Expansion", left + 12, top + 36, 0xE8D5FF);
        drawPageLabel(g, guidePage + 1, maxPage + 1, top + 13);

        int x = left + 12;
        int y = top + 51;
        int cardW = PANEL_W - 24;
        int cardH = 79;
        int start = guidePage * GUIDE_PER_PAGE;
        int end = Math.min(pages.size(), start + GUIDE_PER_PAGE);
        for (int i = start; i < end; i++) {
            WitcheryGuideData.GuidePage page = pages.get(i);
            g.fill(x, y, x + cardW, y + cardH, 0x88241A32);
            g.renderOutline(x, y, cardW, cardH, 0xFF6B4C93);
            g.drawString(font, "✦ " + Component.translatable(page.titleKey()).getString(), x + 6, y + 5, 0xFFD166);
            g.enableScissor(x + 4, y + 17, x + cardW - 4, y + cardH - 3);
            g.drawWordWrap(font, Component.translatable(page.bodyKey()), x + 6, y + 18, cardW - 12, 0xEFE6FA);
            g.disableScissor();
            y += cardH + 5;
        }

        g.drawString(font, "Recetas clásicas de Witchery base; confirma ajustes del fork 1.20.1 en JEI.",
                left + 12, top + PANEL_H - 14, 0x8F85A3);
    }

    private void drawPageLabel(GuiGraphics g, int current, int total, int y) {
        String txt = "Pág. " + current + "/" + total;
        g.drawString(font, txt, left + PANEL_W - 12 - font.width(txt), y, 0xC8B8E0);
    }

    private void renderCoven(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 16;
        int y = top + 16;
        Minecraft mc = Minecraft.getInstance();
        int score = mc.player != null ? SupremeWitchSavedData.calculateMasteryScore(mc.player) : 0;

        g.drawString(font, "Círculo del Aquelarre", x, y, 0xFFD166);
        y += 16;
        g.drawString(font, "Hermanas: " + data.getRecruitedCovenCount() + "/6   ·   Contratos: "
                + data.getCovenTasksCompleted() + "   ·   Maestría: " + score, x, y, 0x80ED99);
        y += 24;

        g.fill(x - 4, y - 4, left + PANEL_W - 14, y + 58, 0x88241C30);
        CovenTask task = CovenTaskManager.get(data.getActiveCovenTaskId());
        if (task == null) {
            g.drawString(font, "Sin contrato activo", x + 4, y + 4, 0xCFCFCF);
            g.drawString(font, "Pulsa 'Pedir Tarea' para recibir un encargo del Aquelarre.",
                    x + 4, y + 20, 0xA094B8);
        } else {
            g.drawString(font, "Contrato: " + task.getTitle(), x + 4, y + 4, 0x80ED99);
            g.drawWordWrap(font, Component.literal(task.getDescription()), x + 4, y + 19, PANEL_W - 44, 0xEFE6FA);
        }
        y += 72;

        WeeklyQuestEngine.WeeklyDecree d = WeeklyQuestEngine.getWeeklyDecree();
        boolean claimed = data.getLastWeeklyClaimedWeek() == d.weekNumber();
        g.drawString(font, "Decreto Semanal: " + d.title() + (claimed ? " [HECHO]" : ""),
                x, y, claimed ? 0x6BFF8E : 0xFFB703);
        g.drawWordWrap(font, Component.literal(d.objective()), x, y + 14, PANEL_W - 32, 0xD8CCF0);
    }

    private static String localizeInfusion(String raw) {
        if (raw == null || raw.isBlank()) return "Ninguna";
        return switch (raw.toLowerCase(java.util.Locale.ROOT)) {
            case "none" -> "Ninguna";
            case "light" -> "Luz";
            case "overworld" -> "Mundo";
            case "otherwhere" -> "Otro Lado";
            case "infernal" -> "Infernal";
            default -> raw;
        };
    }

    private static String localizeFamiliar(String raw) {
        if (raw == null || raw.isBlank()) return "Ninguno";
        return switch (raw.toLowerCase(java.util.Locale.ROOT)) {
            case "cat" -> "Gato";
            case "toad", "frog" -> "Sapo";
            case "owl" -> "Búho";
            case "raven", "parrot" -> "Cuervo";
            case "goat", "black_goat" -> "Cabra Negra";
            case "wolf" -> "Lobo";
            case "allay" -> "Allay";
            default -> raw;
        };
    }

    private static IPlayerMagicData getClientData() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        return MagicDataProvider.get(mc.player).resolve().orElse(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
