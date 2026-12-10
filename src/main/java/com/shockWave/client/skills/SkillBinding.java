package com.shockWave.client.skills;

public class SkillBinding {
    public String actionName; // The trigger action for the skill
    public String skillName;  // What skill is attempted when the trigger action is pressed

    public SkillBinding(String actionName, String skillName) {
        this.actionName = actionName;
        this.skillName = skillName;
    }
}
