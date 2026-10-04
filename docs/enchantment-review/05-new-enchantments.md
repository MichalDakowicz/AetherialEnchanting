# New enchantment intake decisions

These additions are approved through Cellar on 2026-10-04. They extend the reviewed roster;
the earlier 41-enchantment review remains the reference for existing powers.

## Mounted Frost Walker — d2b4a50c

Frost Walker on the controlling rider's boots freezes water beneath horses, donkeys and mules.
The rider supplies the enchantment level; the mount supplies the effect position and grounded state.
Only Frost Walker is dispatched, using its existing datapack definition. Vanilla radius, water/air
predicates, temporary frosted ice and ordinary on-foot behavior remain intact. No enchantment is added
to horse armor, and unsupported vehicles gain nothing. The mod currently declares no Frost Walker backlash.

Implemented and verified with the full 410-test headless suite. Disabling the new location hook fails
the mount regression. Rendered riding and melting behavior remain client checks.
