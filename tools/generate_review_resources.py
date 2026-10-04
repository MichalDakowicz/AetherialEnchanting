"""Deterministic rune workstation resources and reviewed player-facing text; no bitmap generation."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    # Block models belong to generate_block_art.py; resource regeneration must not restore the old cube.
    write_json(RES / "data/aetherial/recipe/rune.json", {
        "type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": ["minecraft:calcite", "minecraft:amethyst_shard"],
        "result": {"id": "aetherial:rune", "count": 1},
    })
    write_json(RES / "data/aetherial/recipe/rune_inscriber.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["CAC", "CDC", "BBB"],
        "key": {"C": "minecraft:calcite", "A": "minecraft:amethyst_shard",
                "D": "minecraft:diamond", "B": "minecraft:smooth_basalt"},
        "result": {"id": "aetherial:rune_inscriber", "count": 1},
    })
    path = RES / "assets/aetherial/lang/en_us.json"
    lang = json.loads(path.read_text(encoding="utf-8"))
    values = {
        "item.aetherial.rune": "Rune",
        "block.aetherial.rune_inscriber": "Rune Inscriber",
        "entity.aetherial.artifact_relic": "Artifact Relic",
        "tooltip.aetherial.rune.blank": "Prepare this calcite tablet at an altar.",
        "tooltip.aetherial.rune.prepared": "Apply at a Rune Inscriber. The artifact is already paid.",
        "gui.aetherial.rune.apply": "Begin Ritual",
        "message.aetherial.rune.infused": "Rune infused. Collect your item after it settles.",
        "gui.aetherial.rune.item": "Item",
        "gui.aetherial.rune.carrier": "Rune",
        "gui.aetherial.rune.price": "%s essence · %s XP",
        "gui.aetherial.altar.tab.artifacts": "Artifacts",
        "gui.aetherial.artifact.craft": "Craft Artifact",
        "gui.aetherial.artifact.recipes": "Artifact recipes",
        "gui.aetherial.artifact.materials": "Materials",
        "gui.aetherial.artifact.offerings": "Place materials on pedestals; keep the altar empty.",
        "message.aetherial.artifact.needs_ingredients": "The pedestals do not hold every required material.",
        "gui.aetherial.altar.inscription.refused.needs_rune_carrier": "Prepare this power on a blank rune.",
        "gui.aetherial.altar.inscription.refused.needs_rune_inscriber": "Withdraw the rune and use a Rune Inscriber.",
        "gui.aetherial.altar.inscription.refused.wrong_rune_power": "A rune holds one rune power.",
        "gui.aetherial.altar.inscription.refused.needs_artifact": "Place the required artifact on a pedestal.",
        "gui.aetherial.altar.storage.rune_count": "Blank runes: %s",
        "gui.aetherial.altar.storage.ordinary": "Blank carriers",
        "gui.aetherial.altar.storage.ordinary_count": "%s books · %s runes",
        "gui.aetherial.altar.storage.enchanted": "Prepared carriers",
        "gui.aetherial.guide.runes": "Runes",
        "gui.aetherial.guide.runes.body": "Phantom Mantle, Stasis, Aim Assist, Soulbound and Renewal use runes only. Craft a blank rune from calcite and an amethyst shard. Prepare one power at the altar using its reagents and required artifact. Put the prepared rune and one supported item in a Rune Inscriber, then begin the ritual. Its menu closes while the rune orbits and infuses the raised item. The shown essence and XP are spent at infusion; collect the item after it settles. Prepared runes store on shelves; blank runes store beside blank books. Extraction uses a matching blank carrier. A paid rune needs no second artifact. Old books carrying these powers convert into runes when carried or loaded from a shelf; other book enchantments and bonded wing wear are preserved.",
        "gui.aetherial.guide.artifacts": "Artifacts",
        "gui.aetherial.guide.artifact_finds": "Artifact finds",
        "gui.aetherial.guide.artifact_finds.body": "Explore new terrain for relics. Outer End islands: Drifting Reliquary, Skybound Heart. Ancient Cities: Silent Reliquary, Still Hourglass. Deep caves: Quiet Monolith, Nullstone. Mineshafts: Buried Reliquary, Deepcore Geode. Old-growth forests: Ancient Root, Heartwood Resin. Amethyst geodes: Resonant Chime, Echo Bell. Rare player-credited mob rewards: Shulker, Hunter's Prism or Seeker's Eye; Evoker, Soul Anchor; Breeze, Rebound Core or Forked Stormstone; Ravager, Usurper's Coin; Phantom, Stormglass or Storm Plume; Enderman, Rift Pearl; large Magma Cube, Emberheart; Guardian, Abyssal Iris; Blaze, Furnace Ember. Chest finds: buried treasure, Essence Vessel; woodland mansion, Verdant Spindle or Crimson Chalice; stronghold library, Horizon Dial; Trial Chambers, Clockwork Scarab. Returned Risen mobs and Pilfer's extra loot rolls cannot award these rare death rewards.",
        "gui.aetherial.guide.artifacts.body": "All twenty artifacts can be found through rare mob rewards, selected chests or world reliquaries. Eight can also be made on altar pedestals through the Artifacts tab. Keep the altar slot empty for those recipes. The enchantment lookup and Inscription tab name the artifact required when first creating a gated power or entering its upper range. Preparation consumes one artifact. Physical extraction, shelf withdrawal and paid-carrier application do not charge another. Depleted reliquaries remain empty.",
        "gui.aetherial.guide.components.body": "Unbinding Stone: permits extraction; more stones raise batch size. Pedestal: holds offerings and permits inscription or artifact crafting. Aetherial Shelf: holds sixteen prepared books or runes. Brazier: supports dangerous inscription, over-cap depth and integrity refill. Warding Obelisk: permits curse purging and reduces its risk. Book Storage: supplies blank books and runes. Ritual Storage: supplies common reagents. Rune Inscriber: applies prepared rune powers.",
        "gui.aetherial.guide.books": "Carriers and shelves",
        "gui.aetherial.guide.books.body": "Books carry most enchantments; the five rune powers use calcite tablets. Each shelf holds sixteen prepared carriers. Shift-right-click a prepared carrier through the altar to file it, or use the shelf inventory. The Storage tab lists exact levels and lets you withdraw one physical copy. Blank books and runes belong in Book Storage. Extraction consumes one matching blank carrier per selected power; Phantom Mantle retains the wings' wear.",
        "gui.aetherial.lookup.filter_category": "Category: %s",
        "gui.aetherial.lookup.filter_carrier": "Carrier: %s",
        "gui.aetherial.lookup.filter_access": "Access: %s",
        "gui.aetherial.lookup.filter_origin": "Origin: %s",
        "gui.aetherial.lookup.detail_category": "Category: %s",
        "gui.aetherial.lookup.detail_carrier": "Carrier: %s",
        "gui.aetherial.lookup.detail_access": "Access: %s",
        "gui.aetherial.lookup.detail_ordinary": "Ordinary table and altar",
        "gui.aetherial.lookup.detail_altar_only": "Altar inscription only",
        "gui.aetherial.lookup.artifact_gate": "New preparation through this level requires %s; a paid transfer does not pay again.",
        "gui.aetherial.lookup.rune_application": "Runes are applied at the Rune Inscriber.",
        "gui.aetherial.lookup.consequence.hover_lost": "Backlash: hover starts, then ends early. Ending a marked hover drops you without restarting flight.",
        "gui.aetherial.lookup.consequence.aim_assist_lost": "Backlash: arrows fire off course without guidance; ammunition costs stay ordinary.",
        "gui.aetherial.lookup.consequence.returned_spent": "Backlash: the kept item returns with 10% integrity and about 75% durability wear.",
        "gui.aetherial.lookup.consequence.stasis_failed": "Backlash: during cooldown, one hit becomes ×1.5 only if it remains nonfatal. Ready saves never fail from Stasis backlash.",
        "gui.aetherial.lookup.consequence.vision_blackout": "Backlash: your sight goes dark for 1.5 seconds.",
        "gui.aetherial.lookup.consequence.ricochet_lost": "Backlash: the first eligible redirect fails and that arrow's chain ends with an ordinary impact.",
        "gui.aetherial.lookup.action.projectile_redirect": "First eligible projectile redirect",
        "enchantment.aetherial.airborn.desc": "Removes the airborne mining penalty. Levels II–IV give 2 / 4 / 6 seconds of hover on a fresh midair crouch press. Ready hover always starts. Backlash ends it early, or a user-ended marked hover drops without restarting flight. Recharge begins five seconds after the actual exit; fall distance remains.",
        "enchantment.aetherial.stasis.desc": "A chestplate or elytra prevents a funded fatal hit for 8 integrity, with a 60 / 45 / 30 second cooldown. Stasis never backlashes while ready. During cooldown, backlash multiplies one nonfatal hit by 1.5 only when the result is still nonfatal.",
        "enchantment.aetherial.soulbound.desc": "Keeps the item through death and returns it on respawn. Backlash leaves 10% maximum integrity and about 75% durability wear without breaking the item. keepInventory needs no rescue or roll.",
        "enchantment.aetherial.vision.desc": "Extends underwater visibility. Level II adds dark vision without a potion. Incoming-hit backlash blacks out sight for 1.5 seconds.",
        "enchantment.aetherial.aim_assist.desc": "Highlights an initially visible target near the crosshair. Power adds 4 blocks of range per level. Arrows turn toward it in clear flight, with no obstacle detours, then fly unguided for the final 6 blocks. Backlash sends the volley off course. Fireworks are unaffected.",
    }
    for group, options in {
        "category": {"all": "All", "standard": "Standard", "aetherial": "Aetherial"},
        "carrier": {"all": "All", "book": "Book", "rune": "Rune"},
        "access": {"all": "All", "ordinary": "Table + altar", "altar_only": "Altar only"},
        "origin": {"all": "All", "aetherial": "This mod", "minecraft": "Minecraft", "other": "Other mods"},
    }.items():
        for key, text in options.items():
            values[f"gui.aetherial.lookup.{group}.{key}"] = text
    for key, text in {
        "allowed": "Ready", "needs_item": "Insert an item", "needs_rune": "Insert a prepared rune",
        "one_item": "One item at a time", "unsupported": "Unsupported item", "incompatible": "Incompatible enchantment",
        "already_present": "Power already present", "above_ceiling": "Above the level ceiling",
        "needs_currency": "Not enough essence or XP",
    }.items():
        values[f"message.aetherial.rune.{key}"] = text
    names = {
        "skybound_heart": "Skybound Heart", "still_hourglass": "Still Hourglass", "hunters_prism": "Hunter's Prism",
        "soul_anchor": "Soul Anchor", "rebound_core": "Rebound Core", "essence_vessel": "Essence Vessel",
        "nullstone": "Nullstone", "deepcore_geode": "Deepcore Geode", "verdant_spindle": "Verdant Spindle",
        "crimson_chalice": "Crimson Chalice", "forked_stormstone": "Forked Stormstone", "usurpers_coin": "Usurper's Coin",
        "stormglass": "Stormglass", "rift_pearl": "Rift Pearl", "echo_bell": "Echo Bell", "horizon_dial": "Horizon Dial",
        "clockwork_scarab": "Clockwork Scarab", "emberheart": "Emberheart", "abyssal_iris": "Abyssal Iris",
        "furnace_ember": "Furnace Ember", "seekers_eye": "Seeker's Eye", "heartwood_resin": "Heartwood Resin", "storm_plume": "Storm Plume",
    }
    for key, text in names.items():
        values[f"item.aetherial.{key}"] = text
    lang.update(values)
    write_json(path, lang)


if __name__ == "__main__":
    main()
