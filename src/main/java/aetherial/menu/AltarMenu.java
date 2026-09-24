package aetherial.menu;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.resources.Identifier;

import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.curse.AeCurseRemoval;
import aetherial.curse.CurseFate;
import aetherial.enchant.AeInscription;
import aetherial.enchant.AeOfferingPreparation;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.library.AeLibrary;
import aetherial.extract.AeExtraction;
import aetherial.extract.AeOverCapExtraction;
import aetherial.extract.AePurse;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeMenus;
import aetherial.structure.ComponentRole;
import aetherial.structure.AltarScan;
import aetherial.structure.RoomSurvey;

/**
 * The altar's screen, server side: section 2's <b>structure panel</b> and section 5's <b>extraction</b>.
 *
 * <p>Section 2 calls that panel mandatory rather than a nicety, and gives the reason: free placement has no
 * "pattern complete" moment and obstruction dimming has no way for a player to reason about it unaided, so a
 * room the game understands and the player does not is the default outcome without it. It is also the half of
 * the feedback that in-world highlighting cannot give — <i>what do I not have yet</i>.
 *
 * <p><b>There are slots now, and the javadoc that used to say there never would be was right at the time.</b>
 * It argued that a row of slots under a read-only panel is furniture implying an interaction that is not there,
 * and that the ritual surface could not be built until the tome item and a cost existed. Extraction turns out
 * not to need either: section 5 prices it in essence and experience, both of which exist, and it consumes no
 * tome. So the interaction is real and the slots are what it is made of.
 *
 * <p><b>The selection rides in the button id.</b> {@code ServerboundContainerButtonClickPacket} carries a
 * {@code VarInt} at 26.2, so one click sends a bitmask of every ticked row — one message, carrying exactly what
 * the player was looking at. The alternative was a synced data slot holding the selection, which would have
 * meant the server owning a piece of transient UI state and a round trip per tick of a checkbox; a menu that
 * has to be asked before it can be drawn is a menu that feels broken on any latency at all. Nothing is trusted:
 * the server rebuilds the candidate list from the stack in the slot and reads the mask against <i>that</i>.
 *
 * <p><b>The library size is a snapshot, like the survey, and the essence is not.</b> The client needs all three
 * to show the same verdict the server will reach, and they have different costs: the survey is a room scan, the
 * library is a walk over every shelf, and the balance is a synced field. The two expensive ones are sent once
 * through the extra-data buffer and the cheap one is re-read every frame. The consequence is stated rather than
 * hidden — file something into the library from a second altar and this one's panel will quote the old figure
 * until it is reopened — and the server's own check is what makes that a display lag rather than an exploit.
 *
 * <p><b>The survey is rebuilt client-side rather than pre-formatted on the server</b>, so that
 * {@link RoomSurvey}'s own arithmetic — the diminishing curve, the storage rule, the refusal to answer the
 * wrong question for a role — is the single source of truth for both sides. Sending finished strings would
 * have meant the server deciding what the panel says, which is the arrangement where a display bug and a
 * gameplay bug become indistinguishable.
 */
public class AltarMenu extends AbstractContainerMenu {
    /** The player's ordinary inventory is the 36 slots immediately after the altar's input slot. */
    public static final int INPUT_SLOT = 0;
    private static final int PLAYER_INVENTORY_SLOTS = 36;

    private static final EquipmentSlot[] ARMOUR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static final Map<EquipmentSlot, Identifier> EMPTY_ARMOUR_ICONS = Map.of(
        EquipmentSlot.HEAD, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
        EquipmentSlot.CHEST, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
        EquipmentSlot.LEGS, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
        EquipmentSlot.FEET, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS);

    /** Disjoint from extraction's six row bits and its two curse-fate bits. */
    public static final int INSCRIPTION_FLAG = 1 << 28;
    public static final int PREPARE_OFFERINGS_FLAG = 1 << 27;
    public static final int WITHDRAW_BOOK_FLAG = 1 << 26;
    private static final int PAGE_STATE_FLAG = 1 << 25;
    private static final int LIBRARY_SOURCE_FLAG = 1 << 24;
    private static final int INSCRIPTION_STATE_FLAG = 1 << 23;

    public static int inscriptionButtonId(int catalogIndex, int level, AeInscription.Source source) {
        if (catalogIndex < 0 || catalogIndex > 0xffff || level < 1 || level > 255) {
            throw new IllegalArgumentException("invalid inscription selection");
        }
        return INSCRIPTION_FLAG | (source == AeInscription.Source.LIBRARY ? LIBRARY_SOURCE_FLAG : 0)
            | (catalogIndex << 8) | level;
    }

    public static int prepareOfferingsButtonId(int catalogIndex, int level) {
        return inscriptionButtonId(catalogIndex, level, AeInscription.Source.CRAFT) | PREPARE_OFFERINGS_FLAG;
    }

    /** Identifies one row in the library snapshot for a server-authoritative one-book withdrawal. */
    public static int withdrawBookButtonId(int libraryIndex) {
        if (libraryIndex < 0 || libraryIndex > 0xffff) {
            throw new IllegalArgumentException("invalid library selection");
        }
        return WITHDRAW_BOOK_FLAG | libraryIndex;
    }

    public static int pageStateButtonId(AltarLayout.Page page) {
        return PAGE_STATE_FLAG | page.ordinal();
    }

    public static int inscriptionStateButtonId(int catalogIndex, int level, AeInscription.Source source) {
        if (catalogIndex < 0 || catalogIndex > 0x7fff || level < 1 || level > 255) {
            throw new IllegalArgumentException("invalid saved inscription selection");
        }
        return INSCRIPTION_STATE_FLAG | (source == AeInscription.Source.LIBRARY ? LIBRARY_SOURCE_FLAG : 0)
            | (level << 15) | catalogIndex;
    }

    /**
     * Where the chosen curse's fate sits in the button id.
     *
     * <p>Far above {@code AltarLayout.MAX_ROWS} on purpose, so growing the row limit can never reach it — and
     * well inside the positive range of the {@code VarInt} the button packet carries at 26.2, so the click is
     * still a positive id when only this is set.
     *
     * <p><b>Two bits rather than one flag</b>, because section 6's choice turned out to be three-way: the user
     * settled that the player picks between filing the curse, minting it onto a book, and destroying it. A
     * single {@code DESTROY_FLAG} could only ever have carried two of those.
     */
    public static final int FATE_SHIFT = 20;

    /** The two bits {@link #FATE_SHIFT} names, as a mask. */
    public static final int FATE_MASK = 0b11 << FATE_SHIFT;

    /** That fate, as a button id can carry it. */
    public static int fateBits(CurseFate fate) {
        return fate.ordinal() << FATE_SHIFT;
    }

    private final ContainerLevelAccess access;

    private final RoomSurvey room;

    /**
     * How many books the room's shelves already hold, as of the moment the screen opened.
     *
     * <p>Sent rather than derived because the client cannot walk the shelves: they are block entities in a
     * radius it has no reason to have loaded the contents of. Capacity is derivable on both sides — shelf count
     * times a constant — so only the used half travels.
     */
    private int librarySize;
    private int blankBooks;
    private AeInscription.Offerings ritualStock;
    private final AeInscription.Offerings offerings;
    private final AltarViewState openingViewState;
    private AltarLayout.Page page;
    private Library library;
    private final RegistryAccess registries;
    private final List<BlockPos> pedestalPositions;
    private final List<Holder<Enchantment>> inscriptionCatalog;

    /**
     * The item being worked on.
     *
     * <p>The server slot is the altar block entity's persistent container. The client uses a local container
     * that receives ordinary slot synchronisation; it never owns the saved stack.
     */
    private final Container input;

    /** Server side: built from the altar's cached survey and its shelves. */
    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize) {
        this(containerId, inventory, access, room, librarySize, 0,
            new AeInscription.Offerings(0, 0, 0, 0), AltarViewState.DEFAULT,
            new AeInscription.Offerings(0, 0, 0, 0), Library.EMPTY);
    }

    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize, AeInscription.Offerings offerings, Library library) {
        this(containerId, inventory, access, room, librarySize, 0, offerings, library);
    }

    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize, int blankBooks, AeInscription.Offerings offerings, Library library) {
        this(containerId, inventory, access, room, librarySize, blankBooks,
            new AeInscription.Offerings(0, 0, 0, 0), AltarViewState.DEFAULT, offerings, library);
    }

    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room,
                     int librarySize, int blankBooks, AeInscription.Offerings ritualStock,
                     AltarViewState openingViewState, AeInscription.Offerings offerings, Library library) {
        super(AeMenus.ALTAR.get(), containerId);
        this.access = access;
        this.room = room;
        this.librarySize = librarySize;
        this.blankBooks = blankBooks;
        this.ritualStock = ritualStock;
        this.offerings = offerings;
        this.openingViewState = openingViewState;
        this.page = openingViewState.page();
        this.library = library;
        this.registries = inventory.player.level().registryAccess();
        this.inscriptionCatalog = AeInscription.catalog(this.registries);
        this.pedestalPositions = this.access.evaluate(
            (level, pos) -> AltarScan.componentsOf(level, pos, ComponentRole.PEDESTAL), List.of());
        this.input = inventory.player.level().isClientSide()
            ? new SimpleContainer(1)
            : this.access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof AltarBlockEntity altar
                ? altar.itemContainer() : new SimpleContainer(1), new SimpleContainer(1));

        // Anything may go in, including a bare stick. A slot that silently refused would leave the player
        // guessing; the verdict has a sentence for every reason it will not proceed, and "this has nothing to
        // take" is one of them.
        //
        // Positioned from AltarLayout and not from anything about this room: the panel is a fixed size now, so
        // the slot is in the same place whatever the player has built. It used to move down as the room grew
        // absent roles, which was the panel growing a line per role -- see that class for why it does not.
        this.addSlot(new Slot(this.input, INPUT_SLOT, AltarLayout.slotX() + 1, AltarLayout.slotY() + 1) {
            @Override
            public boolean isActive() {
                return AltarMenu.this.page != AltarLayout.Page.STORAGE;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                AltarMenu.this.slotsChanged(AltarMenu.this.input);
            }
        });
        int inventoryY = AltarLayout.inventoryY(ComponentRole.values().length);
        this.addInventoryExtendedSlots(inventory, AltarLayout.inventoryX(), inventoryY);
        this.addInventoryHotbarSlots(inventory, AltarLayout.inventoryX(),
            AltarLayout.hotbarY(ComponentRole.values().length));
        this.addEquipmentSlots(inventory);
    }

    /** Armour and offhand surround the inventory grid in the empty side columns. */
    private void addEquipmentSlots(Inventory inventory) {
        for (int index = 0; index < ARMOUR_SLOTS.length; index++) {
            EquipmentSlot equipment = ARMOUR_SLOTS[index];
            this.addSlot(new ArmorSlot(inventory, inventory.player, equipment,
                equipment.getIndex(Inventory.INVENTORY_SIZE), AltarLayout.armourX(),
                AltarLayout.armourY(index, ComponentRole.values().length), EMPTY_ARMOUR_ICONS.get(equipment)));
        }

        this.addSlot(new Slot(inventory, Inventory.SLOT_OFFHAND, AltarLayout.offhandX(),
                AltarLayout.offhandY(ComponentRole.values().length)) {
            @Override
            public void setByPlayer(ItemStack stack, ItemStack previous) {
                inventory.player.onEquipItem(EquipmentSlot.OFFHAND, previous, stack);
                super.setByPlayer(stack, previous);
            }

            @Override
            public Identifier getNoItemIcon() {
                return InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD;
            }
        });
    }

    /** Client side, through {@code IContainerFactory} — the buffer carries the snapshot and the position. */
    public AltarMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, inventory, levelAccessOf(inventory, buffer.readBlockPos()), readSurvey(buffer),
            buffer.readVarInt(), buffer.readVarInt(), readOfferings(buffer), readViewState(buffer),
            readOfferings(buffer), readLibrary(buffer));
    }

    /** What the panel draws. Never null; an altar in a bare room answers zero to everything. */
    public RoomSurvey room() {
        return this.room;
    }

    /** Books already shelved, as of opening. See the field's javadoc for why this is a snapshot. */
    public int librarySize() {
        return this.librarySize;
    }

    /** Ordinary books available to become enchanted transport books when the screen opened. */
    public int blankBooks() {
        return this.blankBooks;
    }

    public AeInscription.Offerings ritualStock() {
        return this.ritualStock;
    }

    public AltarViewState openingViewState() {
        return this.openingViewState;
    }

    public AltarLayout.Page page() {
        return this.page;
    }

    public void setPage(AltarLayout.Page page) {
        this.page = page;
    }

    public AeInscription.Offerings offerings() {
        return this.access.evaluate((level, pos) -> AeInscription.Offerings.of(
            this.pedestalPositions.stream()
                .map(level::getBlockEntity)
                .filter(PedestalBlockEntity.class::isInstance)
                .map(PedestalBlockEntity.class::cast)
                .map(PedestalBlockEntity::offering)
                .toList()), this.offerings);
    }

    public Library library() {
        return this.library;
    }

    /** Removes one row count from this menu's snapshot after a successful or locally predicted withdrawal. */
    public boolean removeFromLibrarySnapshot(LibraryEntry entry) {
        var remaining = this.library.remove(entry);
        remaining.ifPresent(value -> this.library = value);
        return remaining.isPresent();
    }

    public List<Holder<Enchantment>> inscriptionCatalog() {
        return this.inscriptionCatalog;
    }

    public AeInscription.Verdict inscriptionVerdict(Holder<Enchantment> enchantment, int level,
                                                    AeInscription.Source source, Player player) {
        return AeInscription.check(this.registries, this.input(), enchantment, level, source,
            this.room, this.offerings(), this.library, AePurse.reading(player));
    }

    /** What is in the altar's slot right now. Correct on both sides — slots are synced. */
    public ItemStack input() {
        return this.input.getItem(INPUT_SLOT);
    }

    /** Everything on the item in the slot, in the order both sides agree on. */
    public List<AeExtraction.Candidate> candidates() {
        return AeExtraction.candidates(this.input());
    }

    /**
     * The candidates a bitmask selects, refusing anything out of range.
     *
     * <p>Shared by the screen — which builds the mask — and the server, which is handed it. One reading of a
     * mask, so a row the player ticked and an enchantment the altar pulled cannot be two different things.
     *
     * <p>Bits past {@link AltarLayout#MAX_ROWS} are ignored rather than honoured. The screen cannot draw those
     * rows, so a mask that names one did not come from a player looking at a panel.
     */
    public List<AeExtraction.Candidate> chosen(int mask) {
        List<AeExtraction.Candidate> all = this.candidates();
        List<AeExtraction.Candidate> picked = new ArrayList<>();
        for (int index = 0; index < Math.min(all.size(), AltarLayout.MAX_ROWS); index++) {
            if ((mask & (1 << index)) != 0) {
                picked.add(all.get(index));
            }
        }
        return picked;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, AeBlocks.ALTAR.get());
    }

    /**
     * Commits whichever of the two extractions the selection describes. The button id <i>is</i> the selection —
     * see the class javadoc.
     *
     * <p><b>There is no mode bit, and that is deliberate.</b> Section 5's over-cap ritual is a different
     * operation with a different price, a different batch rule and a real failure chance, and the obvious way
     * to reach it would be a toggle the player sets first. A hidden mode is the shape of every accidental
     * gamble ever shipped. So the operation is <i>derived from the rows that are ticked</i>: an over-cap row
     * means the ritual, and the screen changes the button's label, the price and the stated odds in front of
     * the player before they can press it. A mixed selection belongs to neither and is refused by both —
     * {@code ExtractionVerdict.OVER_CAP_NEEDS_RITUAL} on one side and {@code OverCapVerdict.NOT_OVER_CAP} on
     * the other — which is also why the server derives it from its own candidate list rather than from
     * anything the client said.
     *
     * <p>Server side only in practice, because that is where the packet lands; the guard is against a client
     * that calls it locally to feel responsive, which would run the ritual against a world it cannot change and
     * report an answer the server never agreed to.
     *
     * <p>Returns true when the click was understood, not when the ritual succeeded. That is what the
     * superclass's contract means by the boolean, and a refusal is a perfectly well-understood click.
     */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId <= 0 || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }

        if ((buttonId & INSCRIPTION_FLAG) != 0) {
            if ((buttonId & PREPARE_OFFERINGS_FLAG) != 0) {
                return this.prepareOfferings(serverPlayer, buttonId);
            }
            return this.inscribe(serverPlayer, buttonId);
        }
        if ((buttonId & WITHDRAW_BOOK_FLAG) != 0) {
            return this.withdrawBook(serverPlayer, buttonId & 0xffff);
        }
        if ((buttonId & PAGE_STATE_FLAG) != 0) {
            int ordinal = buttonId & 0x3;
            if (ordinal >= AltarLayout.Page.values().length) return false;
            this.page = AltarLayout.Page.values()[ordinal];
            this.access.execute((level, pos) -> {
                if (level.getBlockEntity(pos) instanceof AltarBlockEntity altar) altar.setViewPage(this.page);
            });
            return true;
        }
        if ((buttonId & INSCRIPTION_STATE_FLAG) != 0) {
            int catalogIndex = buttonId & 0x7fff;
            int inscriptionLevel = (buttonId >>> 15) & 0xff;
            if (catalogIndex >= this.inscriptionCatalog.size() || inscriptionLevel < 1) return false;
            AeInscription.Source source = (buttonId & LIBRARY_SOURCE_FLAG) != 0
                ? AeInscription.Source.LIBRARY : AeInscription.Source.CRAFT;
            String enchantmentId = this.inscriptionCatalog.get(catalogIndex).unwrapKey()
                .orElseThrow().identifier().toString();
            this.access.execute((level, pos) -> {
                if (level.getBlockEntity(pos) instanceof AltarBlockEntity altar) {
                    altar.setInscriptionView(enchantmentId, inscriptionLevel, source);
                }
            });
            return true;
        }

        this.access.execute((level, pos) -> {
            if (!(level instanceof ServerLevel serverLevel)
                    || !(serverLevel.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }

            ItemStack stack = this.input();
            List<AeExtraction.Candidate> chosen = this.chosen(buttonId);

            boolean moved;
            if (chosen.stream().anyMatch(AeExtraction.Candidate::curse)) {
                moved = this.purge(serverLevel, altar, serverPlayer, stack, chosen, fateOf(buttonId));
            } else if (chosen.stream().anyMatch(AeExtraction.Candidate::overCap)) {
                moved = this.ritual(serverLevel, altar, serverPlayer, stack, chosen);
            } else {
                moved = AeExtraction.perform(serverLevel, altar, AePurse.of(serverPlayer), stack, chosen).allowed();
                if (moved) {
                    this.giveEnchantedBooks(serverPlayer, chosen);
                }
            }

            // The stack is mutated in place, so the slot has to be told: SimpleContainer only notices a
            // setItem, and an item whose components changed underneath it would keep showing its old tooltip
            // until something else happened to dirty the menu.
            if (moved) {
                this.input.setChanged();
                this.broadcastChanges();
            }
        });
        return true;
    }

    /** Takes one stored entry from the real shelves and returns it as a vanilla enchanted book. */
    private boolean withdrawBook(ServerPlayer player, int libraryIndex) {
        List<LibraryEntry> entries = this.library.entries();
        if (libraryIndex < 0 || libraryIndex >= entries.size()) {
            return false;
        }
        LibraryEntry entry = entries.get(libraryIndex);
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }
            AeLibrary.resolve(level.registryAccess(), entry).ifPresent(enchantment -> {
                if (!altar.take(level, entry)) {
                    return;
                }
                ItemStack book = EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, entry.level()));
                if (!player.getInventory().add(book)) {
                    player.drop(book, false);
                }
                this.removeFromLibrarySnapshot(entry);
                this.librarySize--;
                this.broadcastChanges();
            });
        });
        return true;
    }

    private boolean prepareOfferings(ServerPlayer player, int buttonId) {
        int catalogIndex = (buttonId >>> 8) & 0xffff;
        int requestedLevel = buttonId & 0xff;
        if ((buttonId & LIBRARY_SOURCE_FLAG) != 0 || catalogIndex >= this.inscriptionCatalog.size()
                || requestedLevel < 1) return false;
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) return;
            AeOfferingPreparation.Result result = AeOfferingPreparation.prepare(level, altar, this.input(),
                this.inscriptionCatalog.get(catalogIndex), requestedLevel);
            player.sendSystemMessage(Component.translatable("message.aetherial.preparation."
                + result.name().toLowerCase(java.util.Locale.ROOT)), true);
            if (result == AeOfferingPreparation.Result.LAUNCHED) player.closeContainer();
        });
        return true;
    }

    private boolean inscribe(ServerPlayer player, int buttonId) {
        int catalogIndex = (buttonId >>> 8) & 0xffff;
        int level = buttonId & 0xff;
        List<Holder<Enchantment>> catalog = this.inscriptionCatalog();
        if (catalogIndex >= catalog.size() || level < 1) {
            return false;
        }
        AeInscription.Source source = (buttonId & LIBRARY_SOURCE_FLAG) != 0
            ? AeInscription.Source.LIBRARY : AeInscription.Source.CRAFT;
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel levelWorld)
                    || !(levelWorld.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }
            AeInscription.Result result = AeInscription.perform(levelWorld, altar, AePurse.of(player),
                this.input(), catalog.get(catalogIndex), level, source);
            if (result.succeeded()) {
                this.input.setItem(INPUT_SLOT, result.output());
                this.broadcastChanges();
            }
            player.sendSystemMessage(Component.translatable(result.succeeded()
                ? "message.aetherial.inscription.succeeded"
                : "gui.aetherial.altar.inscription.refused."
                    + result.verdict().name().toLowerCase(java.util.Locale.ROOT)), true);
        });
        return true;
    }

    /**
     * Section 5's over-cap ritual, and the one place in the mod where a player is told an outcome rather than
     * shown one.
     *
     * <p><b>An action-bar line is a placeholder and is labelled one.</b> Section 3 is explicit that the GUI is
     * for the decision and the world is for the drama — the ritual should close the screen and play out over
     * ticks, with the failure happening where the player can see it. None of that staging exists yet, and the
     * alternative to a message is <i>silence</i>: a player who stakes several hundred essence, loses the roll
     * and is shown nothing at all has been given a bug rather than a gamble. Section 5 requires the loss to be
     * legible, so it is legible in the cheapest way that is honest, and section 3 will replace it.
     *
     * <p>Only a success dirties the slot, which is why this returns what it does. A failure changed the purse
     * and nothing else.
     */
    private boolean ritual(ServerLevel level, AltarBlockEntity altar, ServerPlayer player, ItemStack stack,
                           List<AeExtraction.Candidate> chosen) {
        AeOverCapExtraction.Result result =
            AeOverCapExtraction.perform(level, altar, AePurse.of(player), stack, chosen);

        if (result.ran()) {
            // 26.2 note: Player#displayClientMessage is gone. ServerPlayer#sendSystemMessage(Component,
            // boolean overlay) replaces it, and overlay = true is the action bar -- the workspace API
            // notes already carry the rename.
            player.sendSystemMessage(Component.translatable(result.succeeded()
                ? "message.aetherial.ritual.succeeded"
                : "message.aetherial.ritual.failed"), true);
        }
        if (result.succeeded()) {
            this.giveEnchantedBooks(player, chosen);
        }
        return result.succeeded();
    }

    /** Gives one physical transport book per extracted enchantment, dropping only when inventory is full. */
    private void giveEnchantedBooks(ServerPlayer player, List<AeExtraction.Candidate> chosen) {
        for (AeExtraction.Candidate candidate : chosen) {
            ItemStack book = EnchantmentHelper.createBook(
                new EnchantmentInstance(candidate.enchantment(), candidate.level()));
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
        }
    }

    /**
     * Section 6's forced curse removal.
     *
     * <p><b>Three outcomes rather than two</b>, so unlike the over-cap ritual this cannot report with a
     * boolean's worth of message: a purge that failed and a purge that locked the curse on for ever are the
     * same amount of essence and completely different news. The lock is the harshest thing the mod can do to a
     * player and section 6 requires it to be legible; being told it in the same breath as an ordinary failure
     * would be the mod hiding its own worst outcome.
     *
     * <p><b>A lock dirties the slot as surely as a success does</b>, which is why this returns what it does.
     * Nothing came off the item, but something was written to it.
     */
    private boolean purge(ServerLevel level, AltarBlockEntity altar, ServerPlayer player, ItemStack stack,
                          List<AeExtraction.Candidate> chosen, CurseFate fate) {
        AeCurseRemoval.Result result =
            AeCurseRemoval.perform(level, altar, AePurse.of(player), stack, chosen, fate);

        // The minted book, handed over here because this is where a real player is -- AeCurseRemoval takes a
        // Purse rather than a ServerPlayer so a gametest can reach it at all, which means it can build the
        // stack and cannot give it away. Dropped at the player's feet when the inventory is full, which is
        // what every vanilla surface does and is the only alternative to deleting what they just paid for.
        if (!result.minted().isEmpty() && !player.getInventory().add(result.minted())) {
            player.drop(result.minted(), false);
        }

        if (result.ran()) {
            String key;
            if (!result.succeeded()) {
                key = result.locked() ? "message.aetherial.curse.locked" : "message.aetherial.curse.resisted";
            } else {
                key = switch (fate) {
                    case TO_LIBRARY -> "message.aetherial.curse.filed";
                    case TO_BOOK -> "message.aetherial.curse.booked";
                    case DESTROYED -> "message.aetherial.curse.destroyed";
                };
            }
            player.sendSystemMessage(Component.translatable(key), true);
        }
        return result.succeeded() || result.locked();
    }

    /**
     * Which fate the click asked for.
     *
     * <p>The one piece of this screen that is <b>not</b> derivable from the ticked rows, because it is a
     * decision about an operation rather than about an enchantment — so it rides in two bits beside the mask.
     * They sit far above {@code AltarLayout.MAX_ROWS}, so they can never collide with a row, and
     * {@link #chosen} already ignores every bit up there.
     *
     * <p><b>An unrecognised value means {@link CurseFate#TO_LIBRARY}</b>, which is the first of the two fates
     * that conserve the curse. Two bits carry four values and the enum has three, so one is reachable from a
     * malformed packet — and it resolves to the option that destroys nothing, which is the right way round for
     * a rule section 6 states as conservation-unless-asked.
     */
    private static CurseFate fateOf(int buttonId) {
        int index = (buttonId & FATE_MASK) >>> FATE_SHIFT;
        CurseFate[] fates = CurseFate.values();
        return index < fates.length ? fates[index] : CurseFate.TO_LIBRARY;
    }

    /**
     * Gives the worked item back when the screen closes.
     *
     * <p>The altar holds nothing between visits, so an item left in the slot goes to the player's inventory or
     * to the floor rather than into the block. Without this the stack would simply cease to exist, because the
     * container it lives in is the menu.
     */
    @Override
    public void removed(Player player) {
        super.removed(player);
    }

    /** Shift-right-click files an enchanted book; ordinary Shift-click still uses quick move. */
    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput input, Player player) {
        if (input == ContainerInput.QUICK_MOVE && buttonNum == 1
                && slotIndex > INPUT_SLOT && slotIndex < this.slots.size()
                && this.slots.get(slotIndex).getItem().is(Items.ENCHANTED_BOOK)) {
            if (!player.level().isClientSide()) {
                this.fileBook(player, this.slots.get(slotIndex));
            }
            return;
        }
        super.clicked(slotIndex, buttonNum, input, player);
    }

    private void fileBook(Player player, Slot slot) {
        this.access.execute((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
                return;
            }
            ItemStack book = slot.getItem();
            ItemEnchantments enchantments =
                book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            List<LibraryEntry> entries = new ArrayList<>(enchantments.size());
            for (Holder<Enchantment> enchantment : enchantments.keySet()) {
                entries.add(AeLibrary.entryOf(enchantment, enchantments.getLevel(enchantment)));
            }
            if (entries.isEmpty() || !altar.fileAll(level, entries)) {
                player.sendSystemMessage(Component.translatable("message.aetherial.library.full"));
                return;
            }
            for (LibraryEntry entry : entries) {
                this.library = this.library.add(entry, Integer.MAX_VALUE).orElseThrow();
                this.librarySize++;
            }
            book.shrink(1);
            if (book.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            this.broadcastChanges();
            player.sendSystemMessage(Component.translatable("message.aetherial.library.filed_book"));
        });
    }

    /**
     * Shift-click, both ways.
     *
     * <p>Was empty while the menu had no slots, and is now the ordinary two-way move: out of the altar's slot
     * into the player, and out of the player into the altar's slot. The player's own two blocks are
     * <b>deliberately not</b> wired to each other — shift-clicking in a container screen means "send this to
     * the other side", and a mod that also shuffled the hotbar into the backpack would be inventing a gesture.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack inSlot = slot.getItem();
        ItemStack before = inSlot.copy();
        int playerStart = INPUT_SLOT + 1;
        int playerInventoryEnd = playerStart + PLAYER_INVENTORY_SLOTS;

        if (slotIndex != INPUT_SLOT && this.page == AltarLayout.Page.STORAGE) {
            if (inSlot.is(Items.ENCHANTED_BOOK)) {
                if (!player.level().isClientSide()) this.fileBook(player, slot);
                return before;
            }
            if (inSlot.is(Items.BOOK) || RitualStorageBlockEntity.slotOf(inSlot) >= 0) {
                if (!player.level().isClientSide()) this.storeSupply(player, slot);
                return before;
            }
            // The worked-item slot is inactive and invisible on this page. Falling through to the ordinary
            // move would still put an unsupported stack into it, leaving the player with an item they cannot
            // see or retrieve until changing pages.
            return ItemStack.EMPTY;
        }

        if (slotIndex == INPUT_SLOT) {
            if (!this.moveItemStackTo(inSlot, playerStart, playerInventoryEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(inSlot, INPUT_SLOT, playerStart, false)) {
            return ItemStack.EMPTY;
        }

        if (inSlot.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    private void storeSupply(Player player, Slot slot) {
        ItemStack stack = slot.getItem();
        boolean ordinaryBook = stack.is(Items.BOOK);
        int ritualSlot = RitualStorageBlockEntity.slotOf(stack);
        int moved = this.access.evaluate((world, pos) -> {
            if (!(world instanceof ServerLevel level)
                    || !(level.getBlockEntity(pos) instanceof AltarBlockEntity altar)) return 0;
            return ordinaryBook ? altar.insertBlankBooks(level, stack) : altar.insertRitualItems(level, stack);
        }, 0);
        if (moved <= 0) {
            player.sendSystemMessage(Component.translatable(ordinaryBook
                ? "message.aetherial.book_storage.full" : "message.aetherial.ritual_storage.full"));
            return;
        }
        stack.shrink(moved);
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (ordinaryBook) {
            this.blankBooks += moved;
        } else {
            this.ritualStock = addOffering(this.ritualStock, ritualSlot, moved);
        }
        this.broadcastChanges();
    }

    private static AeInscription.Offerings addOffering(AeInscription.Offerings stock, int slot, int count) {
        return new AeInscription.Offerings(
            stock.lapis() + (slot == 0 ? count : 0),
            stock.amethyst() + (slot == 1 ? count : 0),
            stock.diamonds() + (slot == 2 ? count : 0),
            stock.tomes() + (slot == 3 ? count : 0));
    }

    /**
     * Writes a survey into the open buffer.
     *
     * <p>Kept here rather than on {@link RoomSurvey} because that class is game-free by rule — the arithmetic
     * has to unit-test without a game — and a stream codec is the most {@code net.minecraft} thing there is.
     *
     * <p>Roles go on the wire by <b>name</b>, not by ordinal. An ordinal is smaller and would make reordering
     * the enum a silent corruption of every open screen in a running game; the panel is opened by one player at
     * a time and the saving is a handful of bytes.
     */
    public static void writeSurvey(RegistryFriendlyByteBuf buffer, RoomSurvey survey) {
        buffer.writeVarInt(survey.tallies().size());
        survey.tallies().forEach((role, tally) -> {
            buffer.writeUtf(role.name());
            buffer.writeVarInt(tally.count());
            buffer.writeDouble(tally.effectiveCount());
        });
    }

    public static void writeInscriptionSnapshot(RegistryFriendlyByteBuf buffer, AltarMenu menu) {
        AeInscription.Offerings ritualStock = menu == null
            ? new AeInscription.Offerings(0, 0, 0, 0) : menu.ritualStock();
        writeOfferings(buffer, ritualStock);

        AltarViewState state = menu == null ? AltarViewState.DEFAULT : menu.openingViewState();
        buffer.writeVarInt(state.page().ordinal());
        buffer.writeUtf(state.enchantmentId());
        buffer.writeVarInt(state.level());
        buffer.writeVarInt(state.source().ordinal());

        AeInscription.Offerings offerings = menu == null
            ? new AeInscription.Offerings(0, 0, 0, 0) : menu.offerings();
        writeOfferings(buffer, offerings);

        Map<LibraryEntry, Integer> entries = menu == null ? Map.of() : menu.library().tallies();
        buffer.writeVarInt(entries.size());
        entries.forEach((entry, count) -> {
            buffer.writeUtf(entry.enchantmentId());
            buffer.writeVarInt(entry.level());
            buffer.writeVarInt(count);
        });
    }

    private static void writeOfferings(RegistryFriendlyByteBuf buffer, AeInscription.Offerings offerings) {
        buffer.writeVarInt(offerings.lapis());
        buffer.writeVarInt(offerings.amethyst());
        buffer.writeVarInt(offerings.diamonds());
        buffer.writeVarInt(offerings.tomes());
    }

    private static AeInscription.Offerings readOfferings(RegistryFriendlyByteBuf buffer) {
        return new AeInscription.Offerings(buffer.readVarInt(), buffer.readVarInt(),
            buffer.readVarInt(), buffer.readVarInt());
    }

    private static AltarViewState readViewState(RegistryFriendlyByteBuf buffer) {
        AltarLayout.Page[] pages = AltarLayout.Page.values();
        AeInscription.Source[] sources = AeInscription.Source.values();
        int page = buffer.readVarInt();
        String enchantmentId = buffer.readUtf();
        int level = buffer.readVarInt();
        int source = buffer.readVarInt();
        return new AltarViewState(pages[Math.clamp(page, 0, pages.length - 1)], enchantmentId, level,
            sources[Math.clamp(source, 0, sources.length - 1)]);
    }

    private static Library readLibrary(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        Map<LibraryEntry, Integer> entries = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            LibraryEntry entry = new LibraryEntry(buffer.readUtf(), buffer.readVarInt());
            int count = buffer.readVarInt();
            if (i < 4096) entries.put(entry, count);
        }
        return Library.of(entries);
    }

    private static RoomSurvey readSurvey(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        Map<ComponentRole, RoomSurvey.Tally> tallies = new EnumMap<>(ComponentRole.class);

        for (int i = 0; i < size; i++) {
            String name = buffer.readUtf();
            int count = buffer.readVarInt();
            double effective = buffer.readDouble();

            // A role this client does not know is skipped rather than thrown on. The two sides are the same
            // jar in every ordinary case, and the one case where they are not -- a server a version ahead --
            // should cost a missing line on a panel rather than a disconnect.
            for (ComponentRole role : ComponentRole.values()) {
                if (role.name().equals(name)) {
                    tallies.put(role, new RoomSurvey.Tally(count, effective));
                    break;
                }
            }
        }
        return new RoomSurvey(tallies);
    }

    private static ContainerLevelAccess levelAccessOf(Inventory inventory, BlockPos pos) {
        return ContainerLevelAccess.create(inventory.player.level(), pos);
    }
}
