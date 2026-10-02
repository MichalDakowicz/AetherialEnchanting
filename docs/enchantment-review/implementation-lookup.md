# Lookup implementation plan

Goal: show reviewed Standard/Aetherial category, Book/Rune carrier, and current ordinary-enchanting/altar-only access as independent lookup filters and detail facts. Keep origin grouping and over-cap tier indication independent of category. Show any artifact gate as a separate requirement.

Scope: `EnchantmentLookupScreen`, `LookupDescription`, a focused lookup filter helper and tests in the client screen package. Localization keys are coordinated with the main implementation. No registry, enchantment data, or gameplay changes in this slice.

Validation: focused unit tests for combined filters and registry-based classification tests through the main integration run; compile and live-client layout check by the main implementation. Check the 320×240 layout and item snapshot behavior.

Base: `feat/reviewed-enchants-runes-artifacts` working tree. Intended commit: `feat: separate enchantment category and acquisition filters` (main integration owns the commit).

Open review: individual acquisition routes and remaining carrier choices stay at their current implemented values until reviewed. The lookup reads registry tags and the current catalog rather than presenting a proposed route as live gameplay.

## Verification

Combined filter unit tests and registry classification/game tests pass in the final integrated build:
553 unit tests and 361 required game tests. Four filter dimensions are independent; Minecraft over-cap
tier does not change Standard category. All 41 custom entries currently retain altar access. Rendered
layout remains a client check in [Later tuning review](REVIEW-CHOICES.md).
