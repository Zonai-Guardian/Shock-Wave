package com.shockWave.graphics.animations;
import java.awt.image.BufferedImage;

public class AnimationFrame {

    public int frameLength;
    public BufferedImage image;

    public AnimationFrame(BufferedImage image, int frameLength) {
        this.image = image;
        this.frameLength = frameLength;
    }
    
}
