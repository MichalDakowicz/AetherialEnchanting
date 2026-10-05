# Cellar batch merge and test deployment

Goal: finish the already approved Prospector, Sifting, Stagger and Fire Aspect III work, then merge all staged branch work into main so it can be tested together. The user requested no further enchantment intake.

Branch: `feat/cellar-enchantments`, carrying the existing altar/Rune Inscriber ceremonies, artifact/recipe work and eighteen completed new enchantments. Remote main is `76e20bf`; its only unshared commit is the merge of the Rune UI/color fixes already in this branch's ancestry. Preserve both histories.

Scope: finish the Stagger feature commit and current references, merge the completed branch into local main after incorporating the current origin/main, and copy the built jar through the existing deployJar task to the configured Modrinth NeoForge 26.2 profile. Check that the launcher is idle and retain the task's live-game overwrite guard.

Validation: full unit and dedicated game-test suites, disabled-behavior regression proofs restored before release, no remaining test mutations, clean tracked workspace, merged tree comparison against the verified feature tree, and matching built/deployed jar hashes. Client rendering and input checks remain for the user's combined playtest.

Intended commits: the Stagger feature commit, followed by local merge commits. No further feature work follows.

Remote publication was rejected by automatic approval review because publication authorization was unclear. Complete the user’s combined playtest through a local main merge and configured test jar; leave remote publication blocked.
