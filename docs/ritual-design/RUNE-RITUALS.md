# Rune Inscriber ceremonies

## Change plan - 2026-10-03

- Goal: give applying prepared runes a visible ceremony, including the longest core-power timing,
  enchantment-specific shapes, high item lift, inward infusion and a gentle return.
- Base: `fix/phantom-mantle-icon-offset` at `7cfca80`; branch `feat/rune-inscriber-rituals`.
- Scope: Rune Inscriber block entity/registration/ticker and item renderer; menu input ownership and staged
  application; particle bridge/choreography; regression fixtures; deterministic motion study and documentation.
- Decisions: preparation stays at the altar; application stays at the standalone Inscriber. Preserve existing
  prices, eligibility and bonded wing wear. Starting transfers input custody to the workstation and closes
  its menu so players can watch. Commit the existing application once at the infusion boundary. No currency
  or rune is consumed before success. Closing, disconnecting or breaking must never copy or lose inputs;
  save actual inputs but never replay an unfinished ceremony after loading.
- Presentation: reuse selected-power motifs and core timing. The physical rune orbits the lifted target,
  focuses its glyph into the item, then disappears on successful transfer. Render and particles share one
  synchronized server clock; late viewers receive the same selected identity, pose and outcome.
- Validation: staged spending/output and busy-slot handling; refusal/interruption and block drops;
  update-tag round trip, disk persistence without replay, exact power/tier coverage; game-free choreography
  tests where needed; falsify new live fixtures, restore, run build and headless gametests; inspect deterministic
  motion study. Live rendering remains a client check.
- Intended commit: `Give prepared rune applications visible Inscriber ceremonies`.

## Implemented presentation

All five Rune powers use **160 work + 30 infusion + 10 seal + 40 return ticks: 12 seconds** at 20 TPS.
Ricochet keeps its existing Book carrier and core-length altar ceremony.

| Rune | Signature |
| --- | --- |
| Phantom Mantle | Two cyan wing arcs unfold around the lifted item. |
| Stasis | A suspended golden clock and held grains surround it. |
| Aim Assist | A mint targeting lens focuses around the bow. |
| Soulbound | An intertwined soul knot closes around the target. |
| Renewal | Living roots and green growth climb toward the item. |

The carrier orbits independently. During successful infusion its position and scale collapse into the actual
result; selected-power sparks converge on the same item origin. The result remains raised through sealing,
then descends gently. Failure preserves the carrier and returns both input silhouettes instead of celebrating.

The Inscriber owns the two physical inputs after start. All open menus close and busy slots refuse movement.
At the work boundary it resolves the original player again and uses the existing application rules and price
once. A vanished payer or changed input interrupts; insufficient funds refuse the transfer. Saved inputs
survive reload with no active ritual, and breaking drops each real input once. Presentation snapshots carry
the actual rune, selected motif, tier, start time and outcome to late viewers; snapshots never enter disk saves.
Creative's altar exemption stays confined to the altar; Inscriber prices retain their existing behavior.

## Verification

- Build and **588 unit tests** pass, including bounded choreography across every scene, motif and tier,
  continuous carrier infusion and whole-carrier return on interruption.
- **408 headless gametests** pass: five staged power transfers plus disconnect, unpaid infusion, physical
  block drops and stale-menu refunds after breaking/replacing an idle workstation. Those nine new fixtures
  were falsified by breaking selected snapshot identity, payer checks, final payment, input drops and menu
  custody guards; every corresponding case failed before the original source was restored.
  The stale-menu fixture uses a real server-player inventory: a plain mock Player silently discarded its
  refund and failed to expose duplication in the first falsification pass.
- `python tools/render_ritual_particles.py --runes` generates the [motion study](art/rune-rituals.gif) and
  [still sheet](art/rune-rituals.png) from the actual Java particle, item-pose and carrier-orbit plans.
  It approximates vanilla physics and shows carrier collapse with opacity; it is not a captured client render.

Client check: begin each prepared Rune transfer, watch its distinct signature and carrier infusion, wait for
the slow return, then reopen the Inscriber to collect the result. Confirm inventory Phantom Mantle wings have
the requested one-pixel lower position and cropped top row.
