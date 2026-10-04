# Magnet implementation plan

Goal: make Magnet I–III on equipped leggings attract dropped items, experience orbs, and essence orbs from 8/12/16 blocks. The key toggles it from level I; the per-player setting is saved and defaults on. This is a Standard, altar-only Book enchantment with no backlash.

Files: stage `AeMagnet.java`, `MagnetPath.java`, and `MagnetTests.java` under `build/intake-wip/magnet` at their final source-relative paths. Main will move them into source and own `AeEnchantments`, `AeAttachments`, client key mapping, serverbound payload registration, generated data, language, and test registration.

Movement: server-side entity tick chooses the nearest enabled, enchanted player. It never changes an item's pickup target or delay. A bounded three-dimensional route around block collision uses cached waypoints and ordinary entity velocity; vanilla physics and pickup decide the actual motion and collection. Failed routes are cached for 20 ticks too, so sealed rooms do not trigger a full search every tick. Search visits loaded chunks only. No teleport or movement through solid blocks. The attraction pauses where no collision-free route can be found within the loaded chunks and search budget.

Validation: game tests must falsify radius boundaries, all three entity kinds, disabled/unequipped behavior, delay and owner restrictions, actual routing around a solid wall for every entity kind, and dispatch through the production entity-tick listener. Main runs compilation and the relevant game tests after integration. Intended commit: one Magnet feature commit after the shared registration and generated data are in place.

## Integration correction

The approved 8/12/16-block attraction uses spatial distance, so restricting routes to one horizontal floor would leave nearby drops above or below the wearer immovable. Integration expands the bounded path to six adjacent cells with A* priority and uses collision-tested three-dimensional waypoints. Gentle vertical steering compensates native gravity while a valid route exists; native entity movement still owns collision and pickup. Failed routes remain cached for twenty ticks and never load chunks. Add a real vertical item-travel test as well as wall travel for all three entity kinds. Key defaults to M, is rebindable in controls, and the server reports the resulting toggle state. Saved setting survives death and reconnect.
