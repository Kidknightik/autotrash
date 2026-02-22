package com.autotrash.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class TrashFilterScreen extends Screen {
    private static final int PANEL_WIDTH = 320;
    private static final int LIST_TOP = 52;
    private static final int ROW_HEIGHT = 20;
    private static final int ROWS_PER_PAGE = 12;
    private static List<TrashItemRowData> CATALOG_CACHE;

    private final AutoTrashConfig config;

    private TextFieldWidget searchField;
    private ButtonWidget prevPageButton;
    private ButtonWidget nextPageButton;
    private final List<ButtonWidget> rowButtons = new ArrayList<>();
    private Set<String> editingSelection;
    private List<TrashItemRowData> filteredRows = List.of();
    private int page;

    public TrashFilterScreen(AutoTrashConfig config) {
        super(Text.translatable("screen.autotrash.title"));
        this.config = config;
    }

    @Override
    protected void init() {
        editingSelection = new HashSet<>(config.snapshot());
        rowButtons.clear();
        page = 0;

        int left = (width - PANEL_WIDTH) / 2;
        searchField = new TextFieldWidget(
                textRenderer,
                left,
                24,
                PANEL_WIDTH,
                20,
                Text.translatable("screen.autotrash.search")
        );
        searchField.setMaxLength(128);
        searchField.setChangedListener(this::applyFilter);
        searchField.setPlaceholder(Text.translatable("screen.autotrash.search"));
        addDrawableChild(searchField);

        for (int i = 0; i < ROWS_PER_PAGE; i++) {
            final int localIndex = i;
            int rowY = LIST_TOP + (i * ROW_HEIGHT);
            ButtonWidget rowButton = ButtonWidget.builder(
                    Text.empty(),
                    button -> toggleRow(localIndex)
            ).dimensions(left, rowY, PANEL_WIDTH, ROW_HEIGHT - 1).build();
            rowButtons.add(addDrawableChild(rowButton));
        }

        prevPageButton = addDrawableChild(ButtonWidget.builder(
                Text.literal("<"),
                button -> {
                    if (page > 0) {
                        page--;
                        refreshPage();
                    }
                }
        ).dimensions(left, height - 54, 30, 20).build());

        nextPageButton = addDrawableChild(ButtonWidget.builder(
                Text.literal(">"),
                button -> {
                    if ((page + 1) * ROWS_PER_PAGE < filteredRows.size()) {
                        page++;
                        refreshPage();
                    }
                }
        ).dimensions(left + PANEL_WIDTH - 30, height - 54, 30, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.translatable("screen.autotrash.save"),
                button -> saveAndClose()
        ).dimensions(left, height - 30, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.translatable("screen.autotrash.clear"),
                button -> {
                    editingSelection.clear();
                    refreshPage();
                }
        ).dimensions(left + 110, height - 30, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.translatable("screen.autotrash.close"),
                button -> close()
        ).dimensions(left + 220, height - 30, 100, 20).build());

        setInitialFocus(searchField);
        applyFilter("");
    }

    @Override
    public void close() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.setScreen(null);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);

        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFF);
        context.drawCenteredTextWithShadow(
                textRenderer,
                Text.translatable("screen.autotrash.selected_count", editingSelection.size()),
                width / 2,
                40,
                0xA8F7A8
        );

        int totalPages = Math.max(1, (filteredRows.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
        context.drawCenteredTextWithShadow(
                textRenderer,
                Text.translatable("screen.autotrash.page", page + 1, totalPages),
                width / 2,
                height - 48,
                0xD0D0D0
        );

        if (filteredRows.isEmpty()) {
            context.drawCenteredTextWithShadow(
                    textRenderer,
                    Text.translatable("screen.autotrash.no_results"),
                    width / 2,
                    LIST_TOP + 8,
                    0xAAAAAA
            );
        }
    }

    private void saveAndClose() {
        config.replaceTrackedItems(editingSelection);
        config.save();
        close();
    }

    private void applyFilter(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.toLowerCase(Locale.ROOT).trim();
        List<TrashItemRowData> filtered = new ArrayList<>();

        for (TrashItemRowData row : getCatalog()) {
            if (query.isEmpty()) {
                filtered.add(row);
                continue;
            }

            String id = row.itemId().toLowerCase(Locale.ROOT);
            String name = row.displayName().toLowerCase(Locale.ROOT);
            if (id.contains(query) || name.contains(query)) {
                filtered.add(row);
            }
        }

        filteredRows = filtered;
        page = 0;
        refreshPage();
    }

    private void refreshPage() {
        int start = page * ROWS_PER_PAGE;
        for (int i = 0; i < rowButtons.size(); i++) {
            int idx = start + i;
            ButtonWidget button = rowButtons.get(i);
            if (idx >= filteredRows.size()) {
                button.visible = false;
                continue;
            }

            TrashItemRowData row = filteredRows.get(idx);
            boolean selected = editingSelection.contains(row.itemId());
            String prefix = selected ? "[x] " : "[ ] ";
            button.setMessage(Text.literal(prefix + shortLabel(row.displayName(), 40)));
            button.visible = true;
            button.active = true;
        }

        prevPageButton.active = page > 0;
        nextPageButton.active = (page + 1) * ROWS_PER_PAGE < filteredRows.size();
    }

    private void toggleRow(int localIndex) {
        int idx = page * ROWS_PER_PAGE + localIndex;
        if (idx < 0 || idx >= filteredRows.size()) {
            return;
        }

        String itemId = filteredRows.get(idx).itemId();
        if (editingSelection.contains(itemId)) {
            editingSelection.remove(itemId);
        } else {
            editingSelection.add(itemId);
        }
        refreshPage();
    }

    private List<TrashItemRowData> getCatalog() {
        if (CATALOG_CACHE != null) {
            return CATALOG_CACHE;
        }

        List<TrashItemRowData> rows = new ArrayList<>();
        for (Item item : Registries.ITEM) {
            if (!(item instanceof BlockItem)) {
                continue;
            }

            String itemId = Registries.ITEM.getId(item).toString();
            String displayName = item.getName().getString();
            rows.add(new TrashItemRowData(itemId, displayName));
        }

        rows.sort(Comparator
                .comparing(TrashItemRowData::displayName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(TrashItemRowData::itemId));

        CATALOG_CACHE = List.copyOf(rows);
        return CATALOG_CACHE;
    }

    private static String shortLabel(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    private record TrashItemRowData(String itemId, String displayName) {
    }
}
