package aetherial.gametest;

import java.util.HashSet;
import java.util.Set;
import java.lang.annotation.ElementType;

import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IStackHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeManager;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.compat.jei.AeJeiPlugin;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.registry.AeItems;
import aetherial.rune.AeRunes;

/** Runs only in the isolated JEI fixture; ordinary servers never resolve any JEI type here. */
public final class RuneJeiTests {
    private RuneJeiTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "jei_keeps_blank_and_all_eleven_rune_variants", RuneJeiTests::catalogue);
    }

    private static void catalogue(GameTestHelper helper) {
        // @JeiPlugin has CLASS retention; runtime reflection misses it. JEI discovers it from FML's ASM scan.
        boolean discoverable = ModList.get().getAllScanData().stream()
            .flatMap(scan -> scan.getAnnotatedBy(JeiPlugin.class, ElementType.TYPE))
            .anyMatch(annotation -> annotation.memberName().equals(AeJeiPlugin.class.getName()));
        require(helper, discoverable, "JEI cannot discover the Rune plugin");
        IStackHelper stacks = registeredStackHelper();
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, false, helper.getLevel().registryAccess());
        for (UidContext context : UidContext.values()) {
            Set<Object> identities = new HashSet<>();
            Object blank = stacks.getUidForStack(new ItemStack(AeItems.RUNE.get()), context);
            int prepared = 0;
            for (ItemStack stack : CreativeModeTabs.searchTab().getDisplayItems()) {
                if (!AeRunes.isRune(stack)) continue;
                Object identity = stacks.getUidForStack(stack, context);
                require(helper, identities.add(identity), "JEI collapsed a Rune power/level in " + context);
                require(helper, stacks.isEquivalent(stack, stack.copy(), context), "JEI split an identical Rune copy");
                if (AeRunes.isPrepared(stack)) {
                    prepared++;
                    require(helper, !blank.equals(identity), "JEI merged a prepared Rune with the blank tablet");
                }
            }
            require(helper, prepared == 11 && identities.size() == 12 && identities.contains(blank),
                "JEI did not retain the blank tablet and all 11 prepared Rune variants in " + context);

            var mantle = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AeEnchantments.PHANTOM_MANTLE);
            ItemStack pristine = AeRunes.create(mantle, 1);
            AePhantomMantle.bind(pristine, 0);
            ItemStack worn = pristine.copy();
            AePhantomMantle.bind(worn, 231);
            worn.set(DataComponents.CUSTOM_NAME, Component.literal("Renamed rune"));
            require(helper, stacks.isEquivalent(pristine, worn, context), "JEI split the same Rune by wing wear/name");
        }
        helper.succeed();
    }

    private static IStackHelper registeredStackHelper() {
        try {
            // Exercise the shipped JEI implementation rather than a fake registration or a copy of its UID
            // algorithm. Reflection confines its private library linkage to this opt-in test fixture; main
            // compilation and the compatibility plugin still depend only on the public API.
            Class<?> registrationClass = Class.forName("mezz.jei.library.load.registration.SubtypeRegistration");
            ISubtypeRegistration registration = (ISubtypeRegistration) registrationClass.getConstructor().newInstance();
            new AeJeiPlugin().registerItemSubtypes(registration);
            Object interpreters = registrationClass.getMethod("getInterpreters").invoke(registration);
            Class<?> interpreterClass = Class.forName("mezz.jei.library.ingredients.subtypes.SubtypeInterpreters");
            ISubtypeManager manager = (ISubtypeManager) Class.forName("mezz.jei.library.ingredients.subtypes.SubtypeManager")
                .getConstructor(interpreterClass).newInstance(interpreters);
            return (IStackHelper) Class.forName("mezz.jei.common.util.StackHelper")
                .getConstructor(ISubtypeManager.class).newInstance(manager);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot load the pinned JEI subtype regression fixture", e);
        }
    }

    private static void require(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
