# Prospector and Stagger playtest follow-up

Goal: make Prospector's through-wall cube outlines identify ore by its primary color, play a cue to the miner when a reveal activates, and reduce activation frequency to 2/4/6 percent with a ten-second cooldown. Make Stagger also slow mob movement by the same 25/40/55 percent as its attack clocks for three seconds.

Branch base: `fix/enchantment-playtest-feedback` from `a451ae0`. Scope owned here: `AeProspector`, `ProspectorRules`, `ProspectorHighlights`, `ProspectorRevealPayload`, `AeStagger`, `StaggerRules`, and their focused unit/game tests. Root owns shared config/registration, reviewed reference updates, integration, build, game tests, falsification, and commits.

Prospector: replace position-only reveal entries with immutable position/color entries. Derive colors on the server from ore blocks so outlines remain correct through walls and never require client chunk loading. Use a deliberate vanilla ore palette, with a deterministic fallback for convention-tagged modded ores. Give the sampled non-ore backlash outline one plausible ore color, and keep it otherwise indistinguishable. Keep the existing bounded loaded-chunk scan, miner-only packet, expiry and world cleanup. On successful activation play one miner-directed cue, independent of where the ores are relative to the view. The Cellar choice was 2/4/6 percent and 200 ticks.

Stagger: use a distinct transient movement-speed modifier on affected mobs. Apply/refresh it with the existing state and strongest-active-slow rule; remove it at the exact expiry boundary and on stale state cleanup. Keep its identifier separate from Frostbite so both effects combine and each cleans up independently. The Cellar choice was to use the same 25/40/55 percent for movement and attack clocks.

Validation: add meaningful game tests for ore color correspondence and false-outline plausibility, packet color round-trip and bounds, and movement modifier magnitude, stronger reproc/expiry, boss immunity and Frostbite coexistence. Unit tests cover the chosen tier chances and movement strengths at boundaries. Root will run targeted and full verification, including falsification of packet color and Stagger movement effect, after integration. Rendered outline hue, perceived sound and movement feel still require a client playtest.

Intended commits: root to commit Prospector and Stagger follow-ups separately after shared integration and required verification.
