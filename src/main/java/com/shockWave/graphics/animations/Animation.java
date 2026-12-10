package com.shockWave.graphics.animations;
import java.awt.image.BufferedImage;
import java.util.ArrayList;

public class Animation {
    public ArrayList<AnimationFrame> frames = new ArrayList<>();
    public String name;
    public boolean loops;
    
    public Animation(String newName) {
        name = newName;
    }
    public Animation(String newName, boolean loopAnimation) {
        name = newName;
        loops = loopAnimation;
    }
    public Animation(Animation newAnimation, String newName, boolean loopAnimation) {
        frames = newAnimation.frames;
        name = newName;
        loops = loopAnimation;
    }
    public int getLength() {
        int length = 0;
        for (AnimationFrame frame : frames) {
            length += frame.frameLength;
        }
        return length;
    }
    public BufferedImage getFrame(int tick) {
        int currentTick = 0;
        for (AnimationFrame frame : frames) {
            if (currentTick >= tick) {
                return frame.image;
            }
            currentTick += frame.frameLength;
            if (currentTick >= tick) {
                return frame.image;
            }
        }
        System.out.println("Last tried tick: " + currentTick + ", requested tick: " + tick);
        System.out.println("Failed to find image in animation " + name + " for tick " + tick + " in Animation.getFrame()");
        return frames.get(0).image;
    }
    public void reverseFrames() {
        frames = new ArrayList<>(frames.reversed());
    }
}
