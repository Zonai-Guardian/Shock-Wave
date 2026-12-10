package com.shockWave.libraries;

import java.util.HashMap;
import java.util.Map;

import com.shockWave.Game;
import com.shockWave.engine.EngineCalculator;
import com.shockWave.graphics.animations.Animation;

public class AnimationLibrary {
    private Map<String, Animation> animationMap = new HashMap<String, Animation>();

    public AnimationLibrary() {}

    public void loadAnimation(String fileName, String animationName, String path, int frameLength, boolean reverseFrames, boolean mirrorX, boolean mirrorY, boolean loops) {
        addAnimation(Game.fileModifier.loadFlatAnimation(fileName, animationName, path, frameLength, reverseFrames, mirrorX, mirrorY, loops));
    }
    public void addAnimation(Animation animation) {
        if (animation == null) {System.out.println("animation is null in AnimationLibrary.addAnimation()!");}
        animationMap.put(animation.name, animation);
    }
    public boolean doesAnimationExist(String name) {
        return animationMap.containsKey(name);
    }
    public Animation getAnimation(String name) {
        if (doesAnimationExist(name)) {
            return animationMap.get(name);
        } else {
            // There is no animation for that name
            System.out.println("There is no animation with the name \"" + name + "\" in AnimationLibrary.getAnimation()!");
            EngineCalculator.printStackTrace();
            return null;
        }
    }
}
