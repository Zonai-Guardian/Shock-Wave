package com.shockWave.client.skills;

import java.util.ArrayList;

public class SkillManager {
    ArrayList<SkillBinding> skillBindings = new ArrayList<>();

    ArrayList<Skill> skills = new ArrayList<>();

    public SkillManager() {}

    public void loadData() {
        // Create skill bindings (or load them from file)
        
        boolean successfullyLoadedSkillBindings = false;
        // Try to load bindings from file
        if (successfullyLoadedSkillBindings == false) {
            // Load default bindings
            skillBindings.add(new SkillBinding("jump", "jump"));
            skillBindings.add(new SkillBinding("dodge", "dodge"));
            skillBindings.add(new SkillBinding("skill1", "laser"));
            skillBindings.add(new SkillBinding("skill2", "beacon"));
            skillBindings.add(new SkillBinding("skill3", "bomb"));
        }

        // Load skills (most custom behavior, stats, etc. are defined here)
        //skills.add()
    }
}
