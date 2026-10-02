package aetherial.enchant;

/** Common-side seam so jump prediction can read the local input edge without loading client classes. */
public interface RocketeerJumpInput {
    boolean aetherial$freshRocketeerJump();
    boolean aetherial$doubleRocketeerPress();
}
