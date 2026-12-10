package com.shockWave.client.skills;

public class Skill {
    public String skillName;
    public String skillID;
    public String prequalSkillID = null; // This is the id of the skill that comes before it in the skill tree.
    
    public Skill(String skillName, String skillID, String prequalSkillID) {
        this.skillName = skillName;
        this.skillID = skillID;
        this.prequalSkillID = prequalSkillID;
    }

    public void init() {}
}
