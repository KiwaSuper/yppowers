package com.yppowers.config;

/** Configuration for Ritual trial requirements across all 17 powers. */
public final class RitualConfig {
    public boolean enabled = true;
    public int divinityWardenHoldSeconds = 10;
    public int goatSprintKillGoal = 10;
    public int timeWarperTimeStopKillGoal = 5;
    public int gambitDangerEscapeGoal = 5;
    public int punchBossKillGoal = 1;
    public int poseidonUnderwaterKillGoal = 10;
    public int shadowArcherMorphedKillGoal = 10;
    public int bootsAirborneKillGoal = 10;
    public int deletionSwapKillGoal = 5;
    public int fireGodPotionTrialSeconds = 60;
    public int fireGodLavaTrialSeconds = 30;
    public int iceEmperorFreezeKillGoal = 10;
    public int thorLightningKillGoal = 10;
    public int falloutMinionKillGoal = 15;
    public int spideyWebKillGoal = 10;
    public int spiritChannelerAllFormsGoal = 3;
    public int illusionistThrownKillGoal = 5;
    public int kitsuneFoxfireKillGoal = 10;

    public void validate() {
        divinityWardenHoldSeconds = ConfigMath.clamp(divinityWardenHoldSeconds, 1, 300, 10);
        goatSprintKillGoal = ConfigMath.clamp(goatSprintKillGoal, 1, 500, 10);
        timeWarperTimeStopKillGoal = ConfigMath.clamp(timeWarperTimeStopKillGoal, 1, 500, 5);
        gambitDangerEscapeGoal = ConfigMath.clamp(gambitDangerEscapeGoal, 1, 500, 5);
        punchBossKillGoal = ConfigMath.clamp(punchBossKillGoal, 1, 50, 1);
        poseidonUnderwaterKillGoal = ConfigMath.clamp(poseidonUnderwaterKillGoal, 1, 500, 10);
        shadowArcherMorphedKillGoal = ConfigMath.clamp(shadowArcherMorphedKillGoal, 1, 500, 10);
        bootsAirborneKillGoal = ConfigMath.clamp(bootsAirborneKillGoal, 1, 500, 10);
        deletionSwapKillGoal = ConfigMath.clamp(deletionSwapKillGoal, 1, 500, 5);
        fireGodPotionTrialSeconds = ConfigMath.clamp(fireGodPotionTrialSeconds, 5, 600, 60);
        fireGodLavaTrialSeconds = ConfigMath.clamp(fireGodLavaTrialSeconds, 5, 300, 30);
        if (fireGodLavaTrialSeconds > fireGodPotionTrialSeconds) {
            fireGodLavaTrialSeconds = fireGodPotionTrialSeconds;
        }
        iceEmperorFreezeKillGoal = ConfigMath.clamp(iceEmperorFreezeKillGoal, 1, 500, 10);
        thorLightningKillGoal = ConfigMath.clamp(thorLightningKillGoal, 1, 500, 10);
        falloutMinionKillGoal = ConfigMath.clamp(falloutMinionKillGoal, 1, 500, 15);
        spideyWebKillGoal = ConfigMath.clamp(spideyWebKillGoal, 1, 500, 10);
        spiritChannelerAllFormsGoal = ConfigMath.clamp(spiritChannelerAllFormsGoal, 1, 3, 3);
        illusionistThrownKillGoal = ConfigMath.clamp(illusionistThrownKillGoal, 1, 500, 5);
        kitsuneFoxfireKillGoal = ConfigMath.clamp(kitsuneFoxfireKillGoal, 1, 500, 10);
    }
}
