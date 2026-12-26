package com.brianchirinos.witcheryexpansion.client;

import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.codex.CodexEntry;
import com.brianchirinos.witcheryexpansion.codex.CodexRegistry;
import com.brianchirinos.witcheryexpansion.coven.CovenTask;
import com.brianchirinos.witcheryexpansion.coven.CovenTaskManager;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.coven.WeeklyQuestEngine;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.network.CovenActionPacket;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.network.PathActionPacket;
import com.brianchirinos.witcheryexpansion.network.UnlockSkillPacket;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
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
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Master Coven Grimoire UI with 7 complete interactive tabs and descriptors for EVERY system:
 * 1. Resumen (Magic Level XP, Specialties, Active Path XP, Infusion, Familiar XP, Bonuses, 6 Affinities)
 * 2. Vocaciones (All 8 Witchcraft Vocations, Rank 1-10 XP bars, Specialist selection, Vocation descriptors & 32 nodes)
 * 3. Simbología (All 69 Mystic Branch spells across 4 schools with pagination & Mastery Grades I-V)
 * 4. Sendas (Full Explorer for all 6 Major Paths in 3 Axes + Levels 1-10 descriptors + Familiar/Soul sub-view)
 * 5. Códice (Paginated knowledge catalog with cultural/folklore tags)
 * 6. Aquelarre (Specialist Mastery Score, 7 Arcane Milestones, Coven Sisters 0/6, Tasks, Weekly Decree & Personal Aura)
 * 7. Wiki (Complete 7-chapter in-game encyclopedia with search bar and illustrated entries)
 */
public class GrimoireScreen extends Screen {
    private enum Tab {
        OVERVIEW,
        BRANCHES,
        SYMBOLOGY,
        PATHS,
        CODEX,
        COVEN,
        WIKI
    }

    private Tab activeTab = Tab.OVERVIEW;
    private MagicBranch selectedBranch = MagicBranch.ALCHEMY;
    private SymbologySpell.School selectedSchool = SymbologySpell.School.CHARMS;
    private CodexEntry.Category selectedCategory = CodexEntry.Category.RITUAL;

    // Paths explorer state: null = Familiar & Soul Subsystems view; non-null = one of the 6 Major Paths
    private MajorPath inspectedPath = null;
    private boolean pathInitializedFromPlayer = false;
    private int pathLevelPage = 0; // 0 = Levels 1-5, 1 = Levels 6-10

    private int symbologyPage = 0;
    private int codexPage = 0;

    private GrimoireWikiRegistry.Chapter selectedWikiChapter = GrimoireWikiRegistry.Chapter.ECONOMY;
    private String wikiSearch = "";
    private int wikiPage = 0;
    private EditBox wikiSearchBox;
    private Button wikiPrevBtn;
    private Button wikiNextBtn;

    private int left;
    private int top;
    private static final int PANEL_W = 436;
    private static final int PANEL_H = 246;
    private static final int WIKI_ARTICLES_PER_PAGE = 3;

    public GrimoireScreen() {
        super(Component.translatable("screen.witchery_expansion.grimoire"));
    }

    @Override
    protected void init() {
        this.left = (this.width - PANEL_W) / 2;
        this.top = Math.max(24, (this.height - PANEL_H) / 2);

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
        this.wikiSearchBox = null;
        this.wikiPrevBtn = null;
        this.wikiNextBtn = null;

        int tabW = 60;
        int tabGap = 2;
        int tabY = top - 21;
        addTabBtn(0, tabW, tabGap, tabY, "screen.witchery_expansion.tab.overview", Tab.OVERVIEW);
        addTabBtn(1, tabW, tabGap, tabY, "screen.witchery_expansion.tab.branches", Tab.BRANCHES);
        addTabBtn(2, tabW, tabGap, tabY, "screen.witchery_expansion.tab.symbology", Tab.SYMBOLOGY);
        addTabBtn(3, tabW, tabGap, tabY, "screen.witchery_expansion.tab.paths", Tab.PATHS);
        addTabBtn(4, tabW, tabGap, tabY, "screen.witchery_expansion.tab.codex", Tab.CODEX);
        addTabBtn(5, tabW, tabGap, tabY, "screen.witchery_expansion.tab.coven", Tab.COVEN);
        addTabBtn(6, tabW, tabGap, tabY, "screen.witchery_expansion.tab.wiki", Tab.WIKI);

        IPlayerMagicData data = getClientData();
        if (data == null) return;

        switch (activeTab) {
            case BRANCHES -> initBranchesWidgets(data);
            case SYMBOLOGY -> initSymbologyWidgets();
            case PATHS -> initPathsWidgets(data);
            case CODEX -> initCodexWidgets(data);
            case COVEN -> initCovenWidgets(data);
            case WIKI -> initWikiWidgets();
            case OVERVIEW -> {
            }
        }
    }

    private void addTabBtn(int idx, int tabW, int tabGap, int tabY, String key, Tab target) {
        Button b = Button.builder(Component.translatable(key), btn -> switchTab(target))
                .bounds(left + 2 + idx * (tabW + tabGap), tabY, tabW, 19).build();
        b.active = (activeTab != target);
        addRenderableWidget(b);
    }

    private void initBranchesWidgets(IPlayerMagicData data) {
        int bx = left + 8;
        int by = top + 10;
        for (MagicBranch branch : MagicBranch.values()) {
            MagicBranch current = branch;
            String prefix = branch == data.getPrimarySpecialty() ? "★ "
                    : (branch == data.getSecondarySpecialty() ? "✦ " : "");
            Component label = Component.literal(prefix).append(Component.translatable(branch.getTranslationKey()));
            Button btn = Button.builder(label, b -> {
                this.selectedBranch = current;
                this.rebuildWidgets();
            }).bounds(bx, by, 106, 18).build();
            btn.active = (branch != selectedBranch);
            addRenderableWidget(btn);
            by += 20;
        }

        // Specialist assignment buttons for the selected Vocation
        Button primBtn = Button.builder(Component.translatable("screen.witchery_expansion.btn.set_primary"), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(
                        PathActionPacket.ACTION_SET_PRIMARY_SPECIALTY, selectedBranch.ordinal())))
                .bounds(left + PANEL_W - 148, top + 8, 74, 16).build();
        primBtn.active = data.getPrimarySpecialty() != selectedBranch;
        addRenderableWidget(primBtn);

        Button secBtn = Button.builder(Component.translatable("screen.witchery_expansion.btn.set_secondary"), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(
                        PathActionPacket.ACTION_SET_SECONDARY_SPECIALTY, selectedBranch.ordinal())))
                .bounds(left + PANEL_W - 70, top + 8, 62, 16).build();
        secBtn.active = data.getSecondarySpecialty() != selectedBranch && data.getPrimarySpecialty() != selectedBranch;
        addRenderableWidget(secBtn);

        List<SkillNode> nodes = SkillRegistry.byBranch(selectedBranch);
        int nx = left + 122;
        int ny = top + 72;
        for (SkillNode node : nodes) {
            boolean unlocked = data.hasSkill(node.id());
            boolean canUnlock = data.canUnlockSkill(node.id());
            String tierBadge = "[T" + node.tier() + "] ";
            String icon = unlocked ? "✔ " : (canUnlock ? "+ " : "🔒 ");
            Component btnText = Component.literal(icon + tierBadge)
                    .append(Component.translatable(node.getTranslationKey()))
                    .append(Component.literal(" (" + node.cost() + "p)"));
            Button nodeBtn = Button.builder(btnText, b ->
                    ModNetwork.CHANNEL.sendToServer(new UnlockSkillPacket(node.id())))
                    .bounds(nx, ny, 280, 18).build();
            nodeBtn.active = canUnlock;
            addRenderableWidget(nodeBtn);
            ny += 41;
        }
    }

    private void initSymbologyWidgets() {
        int x = left + 8;
        int y = top + 8;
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
        int maxPage = Math.max(0, (spells.size() - 1) / 8);

        Button prev = Button.builder(Component.literal("◀"), b -> {
            if (symbologyPage > 0) {
                symbologyPage--;
                rebuildWidgets();
            }
        }).bounds(left + PANEL_W - 50, y, 20, 17).build();
        prev.active = symbologyPage > 0;
        addRenderableWidget(prev);

        Button next = Button.builder(Component.literal("▶"), b -> {
            if (symbologyPage < maxPage) {
                symbologyPage++;
                rebuildWidgets();
            }
        }).bounds(left + PANEL_W - 27, y, 20, 17).build();
        next.active = symbologyPage < maxPage;
        addRenderableWidget(next);
    }

    private void initPathsWidgets(IPlayerMagicData data) {
        // Top selector: 6 Major Paths + Familiar/Soul view
        int sx = left + 6;
        int sy = top + 7;
        int sw = 55;
        for (MajorPath mp : MajorPath.selectablePaths()) {
            MajorPath cur = mp;
            String mark = data.getMajorPath() == mp ? "●" : "";
            Component lbl = Component.literal(mark).append(Component.translatable("path.witchery_expansion.short." + mp.getId()));
            Button b = Button.builder(lbl, btn -> {
                this.inspectedPath = cur;
                this.rebuildWidgets();
            }).bounds(sx, sy, sw, 16).build();
            b.active = (this.inspectedPath != cur);
            addRenderableWidget(b);
            sx += sw + 2;
        }

        Button subBtn = Button.builder(Component.translatable("screen.witchery_expansion.btn.subsystems"), btn -> {
            this.inspectedPath = null;
            this.rebuildWidgets();
        }).bounds(sx, sy, 56, 16).build();
        subBtn.active = (this.inspectedPath != null);
        addRenderableWidget(subBtn);

        if (inspectedPath != null) {
            // Level page toggle (Nvl 1-5 vs Nvl 6-10)
            Button p1 = Button.builder(Component.literal("Nvl 1-5"), b -> {
                this.pathLevelPage = 0;
                this.rebuildWidgets();
            }).bounds(left + PANEL_W - 110, top + 92, 48, 15).build();
            p1.active = (pathLevelPage != 0);
            addRenderableWidget(p1);

            Button p2 = Button.builder(Component.literal("Nvl 6-10"), b -> {
                this.pathLevelPage = 1;
                this.rebuildWidgets();
            }).bounds(left + PANEL_W - 58, top + 92, 50, 15).build();
            p2.active = (pathLevelPage != 1);
            addRenderableWidget(p2);

            if (inspectedPath == MajorPath.ANIMAGUS
                    && ((data.getMajorPath() == MajorPath.ANIMAGUS && data.getMajorPathLevel() >= 9)
                    || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative()))) {
                addRenderableWidget(Button.builder(Component.translatable("screen.witchery_expansion.btn.cycle_animal"), b ->
                        ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_CYCLE_ANIMAGUS_FORM)))
                        .bounds(left + PANEL_W - 196, top + 92, 82, 15).build());
            }
        }

        // Bottom action bar
        int btnY = top + PANEL_H - 25;
        addRenderableWidget(Button.builder(Component.translatable("screen.witchery_expansion.btn.morph"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_TOGGLE_MORPH));
            this.onClose();
        }).bounds(left + 8, btnY, 78, 18).build());

        Button actBtn = Button.builder(Component.translatable("screen.witchery_expansion.btn.path_ability"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_PATH_ACTIVE_ABILITY));
            this.onClose();
        }).bounds(left + 90, btnY, 78, 18).build();
        actBtn.active = data.getMajorPath() != MajorPath.NONE;
        addRenderableWidget(actBtn);

        Button packBtn = Button.builder(Component.translatable("screen.witchery_expansion.btn.path_pack"), b -> {
            ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_PATH_SUMMON_ALLIES));
            this.onClose();
        }).bounds(left + 172, btnY, 82, 18).build();
        packBtn.active = data.getMajorPath() != MajorPath.NONE;
        addRenderableWidget(packBtn);

        Button vaultBtn = Button.builder(Component.translatable("screen.witchery_expansion.btn.void_vault"), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_OPEN_VOID_VAULT)))
                .bounds(left + 258, btnY, 72, 18).build();
        vaultBtn.active = data.getEffectiveSpiritLevel() >= 8
                || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative());
        addRenderableWidget(vaultBtn);

        Button petBtn = Button.builder(Component.translatable("screen.witchery_expansion.btn.familiar_pocket"), b ->
                ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_TOGGLE_FAMILIAR_POCKET)))
                .bounds(left + 334, btnY, 70, 18).build();
        petBtn.active = !data.getFamiliarType().isEmpty();
        addRenderableWidget(petBtn);
    }

    private void initCodexWidgets(IPlayerMagicData data) {
        int x = left + 8;
        int y = top + 8;
        int btnW = 66;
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
            x += btnW + 3;
        }

        List<CodexEntry> list = CodexRegistry.all().stream()
                .filter(e -> e.category() == selectedCategory).toList();
        int maxPage = Math.max(0, (list.size() - 1) / 8);

        Button prev = Button.builder(Component.literal("◀"), b -> {
            if (codexPage > 0) {
                codexPage--;
                rebuildWidgets();
            }
        }).bounds(left + PANEL_W - 50, y, 20, 17).build();
        prev.active = codexPage > 0;
        addRenderableWidget(prev);

        Button next = Button.builder(Component.literal("▶"), b -> {
            if (codexPage < maxPage) {
                codexPage++;
                rebuildWidgets();
            }
        }).bounds(left + PANEL_W - 27, y, 20, 17).build();
        next.active = codexPage < maxPage;
        addRenderableWidget(next);
    }

    private void initCovenWidgets(IPlayerMagicData data) {
        int btnY = top + PANEL_H - 25;
        addRenderableWidget(Button.builder(Component.translatable("screen.witchery_expansion.btn.new_task"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_REQUEST_TASK)))
                .bounds(left + 8, btnY, 76, 18).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.witchery_expansion.btn.deliver_task"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_DELIVER_TASK)))
                .bounds(left + 88, btnY, 88, 18).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.witchery_expansion.btn.weekly"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_SHOW_WEEKLY)))
                .bounds(left + 180, btnY, 76, 18).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.witchery_expansion.btn.advisor"), b ->
                ModNetwork.CHANNEL.sendToServer(new CovenActionPacket(CovenActionPacket.ACTION_ADVISOR)))
                .bounds(left + 260, btnY, 66, 18).build());

        Button auraBtn = Button.builder(Component.literal("Aura: " + (data.isAuraEnabled() ? "SÍ" : "NO")), b -> {
            ModNetwork.CHANNEL.sendToServer(new PathActionPacket(PathActionPacket.ACTION_TOGGLE_AURA));
        }).bounds(left + 330, btnY, 74, 18).build();
        auraBtn.active = data.isGrandMasterSpecialist()
                || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative());
        addRenderableWidget(auraBtn);
    }

    private void initWikiWidgets() {
        int x = left + 5;
        int y = top + 7;
        int cw = 60;
        for (GrimoireWikiRegistry.Chapter ch : GrimoireWikiRegistry.Chapter.values()) {
            GrimoireWikiRegistry.Chapter cur = ch;
            Button btn = Button.builder(Component.literal(ch.tabLabel), b -> {
                this.selectedWikiChapter = cur;
                this.wikiPage = 0;
                this.rebuildWidgets();
            }).bounds(x, y, cw, 16).build();
            btn.active = (ch != selectedWikiChapter || !wikiSearch.isBlank());
            addRenderableWidget(btn);
            x += cw + 1;
        }

        int searchY = top + 26;
        this.wikiSearchBox = new EditBox(this.font, left + 8, searchY, PANEL_W - 110, 16,
                Component.translatable("screen.witchery_expansion.wiki_search"));
        this.wikiSearchBox.setMaxLength(64);
        this.wikiSearchBox.setHint(Component.translatable("screen.witchery_expansion.wiki_search"));
        this.wikiSearchBox.setValue(this.wikiSearch);
        this.wikiSearchBox.setResponder(text -> {
            this.wikiSearch = text == null ? "" : text;
            this.wikiPage = 0;
            updateWikiPageButtons();
        });
        addRenderableWidget(this.wikiSearchBox);

        addRenderableWidget(Button.builder(Component.literal("✕"), b -> {
            this.wikiSearch = "";
            this.wikiPage = 0;
            if (this.wikiSearchBox != null) {
                this.wikiSearchBox.setValue("");
            }
            updateWikiPageButtons();
        }).bounds(left + PANEL_W - 98, searchY, 18, 16).build());

        this.wikiPrevBtn = Button.builder(Component.literal("◀"), b -> {
            if (wikiPage > 0) {
                wikiPage--;
                updateWikiPageButtons();
            }
        }).bounds(left + PANEL_W - 76, searchY, 20, 16).build();
        addRenderableWidget(this.wikiPrevBtn);

        this.wikiNextBtn = Button.builder(Component.literal("▶"), b -> {
            List<GrimoireWikiRegistry.WikiArticle> articles = GrimoireWikiRegistry.getArticles(selectedWikiChapter, wikiSearch);
            int maxPage = Math.max(0, (articles.size() - 1) / WIKI_ARTICLES_PER_PAGE);
            if (wikiPage < maxPage) {
                wikiPage++;
                updateWikiPageButtons();
            }
        }).bounds(left + PANEL_W - 27, searchY, 20, 16).build();
        addRenderableWidget(this.wikiNextBtn);

        updateWikiPageButtons();
    }

    private void updateWikiPageButtons() {
        List<GrimoireWikiRegistry.WikiArticle> articles = GrimoireWikiRegistry.getArticles(selectedWikiChapter, wikiSearch);
        int maxPage = Math.max(0, (articles.size() - 1) / WIKI_ARTICLES_PER_PAGE);
        if (wikiPage > maxPage) {
            wikiPage = maxPage;
        }
        if (wikiPrevBtn != null) wikiPrevBtn.active = wikiPage > 0;
        if (wikiNextBtn != null) wikiNextBtn.active = wikiPage < maxPage;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (activeTab == Tab.WIKI && wikiSearchBox != null && wikiSearchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                wikiSearchBox.setFocused(false);
                return true;
            }
            if (wikiSearchBox.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEE16121C);
        graphics.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF7B5EA7);

        IPlayerMagicData data = getClientData();
        if (data != null) {
            switch (activeTab) {
                case OVERVIEW -> renderOverview(graphics, data);
                case BRANCHES -> renderBranches(graphics, data);
                case SYMBOLOGY -> renderSymbology(graphics, data);
                case PATHS -> renderPaths(graphics, data);
                case CODEX -> renderCodex(graphics, data);
                case COVEN -> renderCoven(graphics, data);
                case WIKI -> renderWiki(graphics);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderOverview(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 14;
        int y = top + 12;

        g.drawString(font, Component.translatable("screen.witchery_expansion.title_overview"), x, y, 0xE8D5FF);
        y += 14;

        g.drawString(font, "Nivel Brujería: " + data.getMagicLevel()
                + "  |  Puntos Talento: " + data.getSkillPoints()
                + "  |  Notoriedad: " + data.getNotoriety() + "/100", x, y, 0xFFD166);
        y += 12;

        int barW = PANEL_W - 28;
        float xpRatio = data.getXpForNextLevel() > 0 ? Math.min(1f, data.getXp() / data.getXpForNextLevel()) : 0f;
        g.drawString(font, String.format("XP General: %.0f / %.0f   |   Energía Infusión: %.0f / %.0f [%s]",
                data.getXp(), data.getXpForNextLevel(),
                data.getInfusionEnergy(), data.getMaxInfusionEnergy(),
                localizeInfusion(data.getInfusionType())), x, y, 0xC77DFF);
        y += 10;
        g.fill(x, y, x + barW, y + 5, 0xFF2D2638);
        g.fill(x, y, x + Math.round(barW * xpRatio), y + 5, 0xFFC77DFF);
        y += 10;

        String prim = data.getPrimarySpecialty() != null
                ? Component.translatable(data.getPrimarySpecialty().getTranslationKey()).getString()
                + " (R" + data.getBranchRank(data.getPrimarySpecialty()) + ")"
                : "Sin elegir";
        String sec = data.getSecondarySpecialty() != null
                ? Component.translatable(data.getSecondarySpecialty().getTranslationKey()).getString()
                + " (R" + data.getBranchRank(data.getSecondarySpecialty()) + ")"
                : "Sin elegir";
        g.drawString(font, "★ Especialidad: " + prim + "   |   ✦ Secundaria: " + sec, x, y, 0xFFEA00);
        y += 12;

        String pathTxt = Component.translatable(data.getMajorPath().getTranslationKey()).getString()
                + (data.getMajorPath() != MajorPath.NONE
                ? " Nvl " + data.getMajorPathLevel() + "/10 (" + Math.round(data.getPathXp()) + "/" + Math.round(data.getPathXpForNextLevel()) + " XP)"
                : "");
        String famTxt = data.getFamiliarType().isEmpty()
                ? "Ninguno"
                : localizeFamiliar(data.getFamiliarType()) + " Nvl " + data.getFamiliarLevel() + "/10";
        g.drawString(font, "Senda: " + pathTxt + "  |  Familiar: " + famTxt, x, y, 0x80ED99);
        y += 13;

        g.drawString(font, String.format("Altar: -%.0f%%  |  Brebajes: +%.0f%%  |  Rituales: +%.0f%%  |  Maldic.: +%.0f%%  |  Fam.: +%.0f%%",
                data.getAltarCostReduction() * 100f, data.getBrewPowerBonus() * 100f,
                data.getRitualStabilityBonus() * 100f, data.getCursePenetrationBonus() * 100f,
                data.getFamiliarSynergyBonus() * 100f), x, y, 0x64DFDF);
        y += 15;

        g.drawString(font, "Afinidades Elementales (revelan tu espíritu Animago inicial):", x, y, 0xFFFFFF);
        y += 12;

        int col = 0;
        for (Affinity aff : Affinity.values()) {
            int ax = x + (col % 3) * 130;
            int ay = y + (col / 3) * 24;
            float val = data.getAffinity(aff);
            g.drawString(font, Component.translatable(aff.getTranslationKey()).getString()
                    + String.format(" %.0f", val), ax, ay, aff.getColor());
            g.fill(ax, ay + 10, ax + 114, ay + 14, 0xFF2D2638);
            g.fill(ax, ay + 10, ax + Math.round(114 * Math.min(1f, val / 100f)), ay + 14, aff.getColor());
            col++;
        }

        int footY = top + PANEL_H - 15;
        String witcheryStatus = WitcheryCompat.isWitcheryLoaded()
                ? "Witchery Fork: CONECTADO"
                : "Witchery Fork: modo independiente";
        g.drawString(font, witcheryStatus + "  |  Horrocrux: " + (data.hasHorrocrux() ? "ANCLADO" : "No")
                + "  |  Tecla 'V': Metamorfosis", x, footY,
                WitcheryCompat.isWitcheryLoaded() ? 0x6BFF8E : 0xFFB703);
    }

    private void renderBranches(GuiGraphics g, IPlayerMagicData data) {
        int rx = left + 122;
        int ry = top + 10;

        int rank = data.getBranchRank(selectedBranch);
        int bxp = data.getBranchXp(selectedBranch);
        int nextXp = data.getBranchXpForNextRank(selectedBranch);
        String rankTitle = Component.translatable(data.getBranchRankTitleKey(selectedBranch)).getString();

        g.drawString(font, Component.translatable(selectedBranch.getTranslationKey()).getString()
                + " — " + rankTitle + " (" + rank + "/10)", rx, ry, selectedBranch.getColor());
        ry += 13;

        g.drawString(font, "XP Vocación: " + bxp + " / " + nextXp + "   |   Puntos: " + data.getSkillPoints(),
                rx, ry, 0xFFD166);
        float ratio = nextXp > 0 ? Math.min(1f, (float) bxp / nextXp) : 1f;
        g.fill(rx, ry + 10, rx + 278, ry + 14, 0xFF2D2638);
        g.fill(rx, ry + 10, rx + Math.round(278 * ratio), ry + 14, selectedBranch.getColor());
        ry += 17;

        // Vocation full descriptor & passive XP scaling summary
        g.drawString(font, Component.translatable(selectedBranch.getDescriptionKey()), rx, ry, 0xE2D9F3);
        ry += 10;
        g.drawString(font, Component.translatable(selectedBranch.getPassiveBonusKey()), rx, ry, 0x80ED99);

        List<SkillNode> nodes = SkillRegistry.byBranch(selectedBranch);
        int ny = top + 92;
        for (SkillNode node : nodes) {
            g.drawString(font, Component.translatable(node.getDescriptionKey()), rx + 4, ny, 0xC4B5D9);
            ny += 41;
        }
    }

    private void renderSymbology(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 12;
        int y = top + 30;
        List<SymbologySpell> spells = SymbologyRegistry.all().stream()
                .filter(s -> s.school() == selectedSchool)
                .toList();
        int start = symbologyPage * 8;
        int end = Math.min(spells.size(), start + 8);

        for (int i = start; i < end; i++) {
            SymbologySpell sp = spells.get(i);
            int grade = data.getSpellMasteryGrade(sp.id());
            int casts = data.getSpellCasts(sp.id());
            boolean locked = !sp.requiredSkillId().isEmpty() && !data.hasSkill(sp.requiredSkillId());
            int color = locked ? 0x8F859E : sp.school().rgb;
            String head = (locked ? "🔒 " : "✦ ") + sp.displayName() + " [" + sp.prettyStrokes() + "] — Grado "
                    + SymbologyRegistry.toRoman(grade)
                    + " (" + casts + " usos, " + Math.round(sp.energyCost()) + "⚡)";
            g.drawString(font, head, x, y, color);
            g.drawString(font, sp.summary(), x + 10, y + 9, 0xB8B8C8);
            y += 25;
        }
    }

    private void renderPaths(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 10;
        int y = top + 27;

        if (inspectedPath == null) {
            renderSecondarySubsystemsView(g, data, x, y);
            return;
        }

        MajorPath p = inspectedPath;
        boolean isActive = data.getMajorPath() == p;
        MajorPath opp = p.getOpposite();

        g.fill(x - 2, y - 2, left + PANEL_W - 8, y + 60, 0x88221A2E);
        String statusBadge = isActive
                ? " [ACTIVA — Nivel " + data.getMajorPathLevel() + "/10]"
                : " [Vista de Senda]";
        g.drawString(font, Component.translatable(p.getTranslationKey()).getString() + statusBadge,
                x + 3, y + 2, p.getColor());

        String axisInfo = Component.translatable(p.getAxisTranslationKey()).getString()
                + "  |  Opuesto: " + Component.translatable(opp.getTranslationKey()).getString();
        g.drawString(font, axisInfo, x + 3, y + 13, 0xCFC2E8);

        g.drawString(font, Component.translatable(p.getSummaryKey()), x + 3, y + 24, 0xFFFFFF);
        g.drawString(font, Component.translatable(p.getInitiationKey()), x + 3, y + 35, 0x90E0EF);

        if (isActive) {
            float next = data.getPathXpForNextLevel();
            float ratio = next > 0 ? Math.min(1f, data.getPathXp() / next) : 1f;
            String extra = p == MajorPath.ANIMAGUS
                    ? " | Espíritu: " + Component.translatable(data.getAnimagusForm().getTranslationKey()).getString()
                    : (p == MajorPath.VAMPIRE ? " | Sangre: " + data.getBloodPool() + "/500" : "");
            g.drawString(font, String.format("XP Senda: %.0f / %.0f%s", data.getPathXp(), next, extra),
                    x + 3, y + 46, 0xFFD166);
            g.fill(x + 210, y + 48, left + PANEL_W - 14, y + 53, 0xFF2D2638);
            g.fill(x + 210, y + 48, x + 210 + Math.round((PANEL_W - 234) * ratio), y + 53, p.getColor());
        } else {
            g.drawString(font, Component.translatable(p.getXpSourceKey()), x + 3, y + 46, 0xFFD166);
        }

        // Levels 1-10 progression descriptor list (5 levels per page so every line is spacious & clear!)
        y += 66;
        g.drawString(font, "Progresión por Nivel (" + (pathLevelPage == 0 ? "Niveles 1–5" : "Niveles 6–10") + "):",
                x + 2, y, 0xFFD166);
        y += 14;

        int startLvl = pathLevelPage == 0 ? 1 : 6;
        int endLvl = startLvl + 4;
        for (int lvl = startLvl; lvl <= endLvl; lvl++) {
            boolean unlocked = isActive && data.getMajorPathLevel() >= lvl;
            String prefix = unlocked ? "✔ Nvl " + lvl + ": " : "○ Nvl " + lvl + ": ";
            int col = unlocked ? 0x6BFF8E : 0xC8C0D8;
            g.drawWordWrap(font, Component.literal(prefix).append(Component.translatable(p.getLevelFeatureKey(lvl))),
                    x + 4, y, PANEL_W - 24, col);
            y += 22;
        }
    }

    private void renderSecondarySubsystemsView(GuiGraphics g, IPlayerMagicData data, int x, int y) {
        g.drawString(font, Component.translatable("screen.witchery_expansion.subsystems_title"), x, y, 0xFFD166);
        y += 14;

        // 1. Familiar Progression (1-10)
        g.fill(x - 2, y - 2, left + PANEL_W - 8, y + 44, 0x881B2C24);
        if (data.getFamiliarType().isEmpty()) {
            g.drawString(font, "1. Familiar Inmortal: Sin vincular", x + 4, y + 2, 0x80ED99);
            g.drawString(font, "Usa el Talismán de Familiar o /pet bind sobre Gato, Sapo, Búho o Lobo.", x + 4, y + 14, 0xC8D8CE);
            g.drawString(font, "Sube de Nivel 1 a 10 contigo (+HP, Siete Vidas, Bolsillo Espiritual y bonos).", x + 4, y + 26, 0x95D5B2);
        } else {
            float fNext = data.getFamiliarXpForNextLevel();
            g.drawString(font, "1. Familiar: " + data.getFamiliarName() + " [" + localizeFamiliar(data.getFamiliarType())
                    + "] — Nivel " + data.getFamiliarLevel() + "/10 (" + Math.round(data.getFamiliarXp())
                    + "/" + Math.round(fNext) + " XP)", x + 4, y + 2, 0x6BFF8E);
            g.drawString(font, "Estado: " + (data.getPocketedFamiliarTag().isEmpty() ? "En el Mundo" : "Guardado en Bolsillo Espiritual")
                    + "  |  Sinergia Total: +" + Math.round(data.getFamiliarSynergyBonus() * 100f) + "%", x + 4, y + 14, 0xC8D8CE);
            g.drawString(font, "Órdenes (/pet): follow (seguir), stay (quieto), attack (atacar), goto, summon, pocket.", x + 4, y + 26, 0x95D5B2);
        }
        y += 50;

        // 2. Soul Infusions & Mystic Branch
        g.fill(x - 2, y - 2, left + PANEL_W - 8, y + 42, 0x881C2638);
        g.drawString(font, "2. Infusión del Alma: " + localizeInfusion(data.getInfusionType())
                + "  |  Energía: " + Math.round(data.getInfusionEnergy()) + "/" + Math.round(data.getMaxInfusionEnergy()) + "⚡",
                x + 4, y + 2, 0x64DFDF);
        g.drawString(font, "Sintoniza la Mano de Foco sobre una Vela Ritual (Luz, Mundo, Otro Lado o Infernal).", x + 4, y + 14, 0xB8D8E8);
        g.drawString(font, "Escala con tus rangos de Hechicero, Médium y Senda Espiritual.", x + 4, y + 26, 0x90E0EF);
        y += 48;

        // 3. Physical Horcrux, Mirror Mansion & Animagus 5 Forms Reference
        g.fill(x - 2, y - 2, left + PANEL_W - 8, y + 46, 0x882A1B32);
        g.drawString(font, "3. Relicario Horrocrux Físico: " + (data.hasHorrocrux() ? "OCULTO Y ACTIVO" : "Ninguno")
                + "  |  Mansión del Espejo: Tier " + (data.getMirrorExpansionTier() + 1), x + 4, y + 2, 0xE0AAFF);
        g.drawString(font, "5 Formas Animagas por Afinidad: Tormenta/Espíritu->Búho | Sombra->Gato Negro", x + 4, y + 15, 0xD8CCF0);
        g.drawString(font, "Naturaleza->Ciervo Blanco | Escarcha->Sabueso Grim | Llama->Salamandra Ígnea.", x + 4, y + 27, 0xD8CCF0);
    }

    private void renderCodex(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 12;
        int y = top + 32;

        List<CodexEntry> list = CodexRegistry.all().stream()
                .filter(e -> e.category() == selectedCategory)
                .toList();
        int start = codexPage * 8;
        int end = Math.min(list.size(), start + 8);

        for (int i = start; i < end; i++) {
            CodexEntry entry = list.get(i);
            boolean unlocked = data.hasCodexEntry(entry.id());
            int titleColor = unlocked ? 0x6BFF8E : 0x8F859E;
            String prefix = unlocked ? "✔ " : "🔒 ";
            g.drawString(font, prefix + Component.translatable(entry.getNameKey()).getString()
                    + "  [" + entry.loreOrigin() + "]", x, y, titleColor);
            g.drawString(font, Component.translatable(entry.getDescriptionKey()), x + 12, y + 10, 0xB8B8C8);
            y += 25;
        }
    }

    private void renderCoven(GuiGraphics g, IPlayerMagicData data) {
        int x = left + 14;
        int y = top + 12;
        Minecraft mc = Minecraft.getInstance();
        int score = mc.player != null ? SupremeWitchSavedData.calculateMasteryScore(mc.player) : 0;

        g.drawString(font, Component.translatable("screen.witchery_expansion.quests_title"), x, y, 0xFFD166);
        y += 14;

        String prim = data.getPrimarySpecialty() != null
                ? Component.translatable(data.getPrimarySpecialty().getTranslationKey()).getString()
                + " (" + Component.translatable(data.getBranchRankTitleKey(data.getPrimarySpecialty())).getString() + ")"
                : "Sin consagrar (elígela en Vocaciones)";
        g.drawString(font, "★ Especialista: " + prim + "  |  Maestría XP: " + score + " pts", x, y, 0x6BFF8E);
        y += 12;

        g.drawString(font, "Hermanas del Aquelarre: " + data.getRecruitedCovenCount() + "/6"
                + "  |  Hitos Arcanos: " + data.getCompletedWonders().size() + "/7"
                + "  |  Contratos: " + data.getCovenTasksCompleted(), x, y, 0x64DFDF);
        y += 14;

        // Show all 7 Specialist Mastery Milestones clearly
        g.drawString(font, "Hitos de Maestría por Vocación (+140 XP de Especialidad cada uno):", x, y, 0xE0AAFF);
        y += 11;
        int wi = 0;
        for (SevenWonder w : SevenWonder.values()) {
            boolean done = data.hasCompletedWonder(w.getKey());
            int wx = x + (wi % 2) * 194;
            int wy = y + (wi / 2) * 11;
            g.drawString(font, (done ? "✔ " : "○ ") + w.getDisplayTitle(), wx, wy, done ? 0x80ED99 : 0x9E95B0);
            wi++;
        }
        y += 48;

        g.fill(x - 2, y - 2, left + PANEL_W - 12, y + 42, 0x88241C30);
        CovenTask task = CovenTaskManager.get(data.getActiveCovenTaskId());
        if (task == null) {
            g.drawString(font, "Contrato Activo: Ninguno", x + 4, y + 3, 0xCFCFCF);
            g.drawString(font, "Pulsa 'Pedir Tarea' para recibir encargos que otorgan XP de Vocación y Óbolos.",
                    x + 4, y + 16, 0xA094B8);
        } else {
            g.drawString(font, "Contrato: " + task.getTitle() + " [" + task.getCategory().displayName + "]",
                    x + 4, y + 3, 0x80ED99);
            g.drawWordWrap(font, Component.literal(task.getDescription()), x + 4, y + 15, PANEL_W - 36, 0xFFFFFF);
        }
        y += 48;

        WeeklyQuestEngine.WeeklyDecree d = WeeklyQuestEngine.getWeeklyDecree();
        boolean claimed = data.getLastWeeklyClaimedWeek() == d.weekNumber();
        g.drawString(font, "Decreto Semanal #" + d.weekNumber() + ": " + d.title()
                + (claimed ? " [COMPLETADO]" : ""), x, y, claimed ? 0x6BFF8E : 0xFFB703);
        g.drawString(font, d.objective() + " (+" + d.masteryBonus() + " Maestría)",
                x, y + 11, 0xD8CCF0);
    }

    private void renderWiki(GuiGraphics g) {
        List<GrimoireWikiRegistry.WikiArticle> articles =
                GrimoireWikiRegistry.getArticles(selectedWikiChapter, wikiSearch);
        int totalPages = Math.max(1, (articles.size() + WIKI_ARTICLES_PER_PAGE - 1) / WIKI_ARTICLES_PER_PAGE);
        if (wikiPage >= totalPages) wikiPage = totalPages - 1;

        String pageLabel = (wikiPage + 1) + "/" + totalPages;
        g.drawString(font, pageLabel, left + PANEL_W - 53 + (24 - font.width(pageLabel)) / 2, top + 30, 0xFFD166);

        int x = left + 10;
        int y = top + 48;

        if (articles.isEmpty()) {
            g.drawString(font, "No se encontraron entradas en la Wiki para esa búsqueda.", x, y + 14, 0xB8B8C8);
            return;
        }

        int start = wikiPage * WIKI_ARTICLES_PER_PAGE;
        int end = Math.min(articles.size(), start + WIKI_ARTICLES_PER_PAGE);
        int cardW = PANEL_W - 20;
        int cardH = 60;

        for (int i = start; i < end; i++) {
            GrimoireWikiRegistry.WikiArticle art = articles.get(i);
            g.fill(x, y, x + cardW, y + cardH, 0x99221A2E);
            g.renderOutline(x, y, cardW, cardH, (art.chapter().color & 0xFFFFFF) | 0x66000000);

            g.renderItem(art.icon(), x + 4, y + 4);
            g.drawString(font, art.title(), x + 24, y + 4, art.chapter().color);

            String recipeText = "▸ " + art.recipeOrTrigger();
            g.drawWordWrap(font, Component.literal(recipeText), x + 24, y + 14, cardW - 30, 0xFFD166);

            int recipeLines = font.split(Component.literal(recipeText), cardW - 30).size();
            int detailsY = y + 16 + Math.min(2, recipeLines) * 9;
            g.drawWordWrap(font, Component.literal(art.details()), x + 8, detailsY, cardW - 16, 0xE2D9F3);

            y += cardH + 4;
        }

        if (!wikiSearch.isBlank()) {
            g.drawString(font, "Resultados filtrados: " + articles.size(), x, top + PANEL_H - 12, 0x80ED99);
        } else {
            g.drawString(font, "Capítulo: " + selectedWikiChapter.tabLabel + "  |  " + articles.size() + " entradas",
                    x, top + PANEL_H - 12, 0xA094B8);
        }
    }

    private static String localizeInfusion(String raw) {
        if (raw == null || raw.isBlank()) return "Ninguna";
        return switch (raw.toLowerCase(java.util.Locale.ROOT)) {
            case "none" -> "Ninguna";
            case "light" -> "Luz";
            case "overworld" -> "Alma del Mundo";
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
