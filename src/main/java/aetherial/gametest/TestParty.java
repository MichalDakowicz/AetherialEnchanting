package aetherial.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;

import aetherial.extract.Purse;
import aetherial.ritual.RitualParty;

/**
 * The player a staged ritual is performed for, faked — for the reason {@link TestPurse} is: the only server
 * player a gametest can build throws the moment its essence is read.
 *
 * <p>Records what it was handed and what it was told, so a case can say <i>the book went to the player</i> and
 * <i>the player was told why it stopped</i> rather than only that the item changed.
 */
final class TestParty implements RitualParty {
    private final TestPurse purse;

    private final List<ItemStack> received = new ArrayList<>();

    private final List<String> told = new ArrayList<>();

    TestParty(TestPurse purse) {
        this.purse = purse;
    }

    @Override
    public Purse purse() {
        return this.purse;
    }

    @Override
    public void receive(ItemStack stack) {
        this.received.add(stack);
    }

    @Override
    public void tell(Component message) {
        this.told.add(message.getContents() instanceof TranslatableContents key ? key.getKey() : message.getString());
    }

    /** Always found. A case about the payer leaving builds its own resolver. */
    Resolver resolver() {
        return level -> Optional.of(this);
    }

    TestPurse wallet() {
        return this.purse;
    }

    List<ItemStack> received() {
        return this.received;
    }

    boolean wasTold(String key) {
        return this.told.contains(key);
    }

    List<String> told() {
        return this.told;
    }
}
