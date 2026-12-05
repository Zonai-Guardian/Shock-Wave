package com.shockWave.networking;

public class ChatLine {
    public final String text;
    public final double alphaDouble;

    public ChatLine(String text, Double alphaDouble) {
        this.text = text;
        if (alphaDouble == null) {
            this.alphaDouble = 1.0;
        } else {
            this.alphaDouble = alphaDouble;
        }
    }
}
