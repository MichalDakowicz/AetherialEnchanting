package aetherial.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

/**
 * Renewal, as far as a gametest can follow it — which turned out to be one case.
 *
 * <h2>Why the repair itself is not tested here</h2>
 *
 * <p><b>Nothing about a repair is reachable from a gametest</b>, in either direction, and the reason is one
 * the mod already knew half of. Both the successful path and the refusing one begin by asking the player what
 * they have banked, and essence lives in a <i>synced</i> attachment: the first {@code getData} on a holder
 * that has never carried one materialises the default and syncs it, so on a {@code makeMockServerPlayer} —
 * whose {@code connection} is null — <b>reading the balance throws exactly as writing it would</b>. See
 * {@code docs/API-NOTES-26.2.md}, <i>the trap this leaves in gametests</i>, which was widened after this file
 * proved it.
 *
 * <p>Two versions of a refusal case were written before that was understood, and the first of them is worth
 * recording because it <b>passed with the payment guards deliberately removed</b>: it posted a hundred tick
 * events inside a single game tick, and the repair clock reads the level's game time, which does not advance
 * while a tick is being processed. All hundred posts asked the same question and got the same answer. Falsify
 * a gametest before trusting it — that one would otherwise have shipped as cover it did not provide.
 *
 * <p>So the arithmetic is covered exhaustively in {@code RenewalRepairTest}, which needs no game at all, and
 * <b>the handler's behaviour in a live world is a user test row rather than a claim</b>.
 */
public final class RenewalTests {
    private RenewalTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "renewal_loads_and_goes_on_a_tool", RenewalTests::loads);
    }

    /**
     * The definition shipped, the registry took it, and it stays on the item it is put on.
     *
     * <p>Thin, and worth having anyway: Renewal's definition is generated JSON, so the failure this catches is
     * a datagen run that was never made or never committed — which does not break the build, does not break
     * any other test, and shows up in a live world as an enchantment that simply is not there. Falsified by
     * removing the generated file, which fails it on the registry lookup.
     */
    private static void loads(GameTestHelper helper) {
        Holder<Enchantment> renewal = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.RENEWAL);

        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.enchant(renewal, 1);

        if (pickaxe.getEnchantments().getLevel(renewal) != 1) {
            helper.fail(Component.literal("Renewal did not stay on the pickaxe it was put on"));
        }
        helper.succeed();
    }
}
