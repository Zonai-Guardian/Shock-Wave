package com.shockWave.graphics.animations;

import java.awt.image.BufferedImage;

import com.shockWave.Game;
import com.shockWave.engine.EngineCalculator;

public class AnimationHandler {
    private String animationName = null;
    private double animationFrame = 0;
    private int maxAnimationFrame = -1;
    private double animationSpeed = 1.0;
    private boolean shouldLoop = false;
    
    public AnimationHandler() {}

    public boolean updateAnimation(double delta) { // Returns true if the animation finished.
        animationFrame += animationSpeed * delta;
        if (animationFrame > maxAnimationFrame) {
            if (shouldLoop) {
                animationFrame = 0; // Restart the loop
                return true; // Not completely sure whether this should be here...
            } else {
                animationFrame = maxAnimationFrame; // Set to end
                return true;
            }
        }

        return false;
    }

    public void startAnimation(String animationName, Double animationSpeed, Boolean shouldLoop) {
        this.animationName = animationName;
        this.animationSpeed = animationSpeed;
        this.shouldLoop = shouldLoop;
        animationFrame = 0;
        maxAnimationFrame = getAnimation().getLength();
    }
    private Animation getAnimation() {
        if (this.animationName != null) {
            return Game.animations.getAnimation(animationName);
        } else {
            System.out.println("animationName is null in AnimatinoHandler.getAnimation()!");
            EngineCalculator.printStackTrace();
            return null;
        }
    }
    public BufferedImage getFrame() {
        return getAnimation().getFrame((int)Math.round(animationFrame));
    }
}
