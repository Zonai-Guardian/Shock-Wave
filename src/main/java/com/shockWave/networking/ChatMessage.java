package com.shockWave.networking;

import java.util.ArrayList;

import com.shockWave.Game;
import com.shockWave.engine.EngineCalculator;
import com.shockWave.notification.Notification;
import com.shockWave.savers.Settings.SettingEnum;

import aurelienribon.tweenengine.TweenEquations;

public class ChatMessage {
    public static enum ChatMessageState {FADING_IN, DISPLAYING, FADING_OUT, TIMED_OUT} // Displaying is active when the chat message is being displayed.
                                                                // Fading out is active after the maximum time that it should be displayed is over. Then it is fading.
                                                                // Timed Out is active after the message finishes fading. It is not deleted because I might add the ability to view the chat history at some point.
    public String message;
    public String filteredMessage;

    public ChatMessageState state = ChatMessageState.FADING_IN;

    public String authorName; // Holds the name for if the player leaves the server and the player cannot be referenced anymore
    public String formattedTime;

    public long displayTimeStart;
    public long millisToDisplayFor;
    public int fadingFrame = 0;

    // Variables that will be updated frequently:
    public ArrayList<String> lines = null;
    public ArrayList<ChatLine> chatLines = null;

    public ChatMessage(String message, short authorID) {
        formattedTime = EngineCalculator.getLocalTime(null);

        // This will set the Display Time to 10 seconds plus 10 more seconds for every set of 75 letters (or however many letters the ChatManager says) (excluding spaces) and then convert it to milliseconds
        millisToDisplayFor = 1000 * (
            ChatManager.secondsToDisplayMessageFor + (
                String.join("", message.split(" ")).length() / ChatManager.messageLengthBorder
            )
        );

        this.message = message;
        this.filteredMessage = ChatManager.filterChatMessage(message);
        
        if (Game.client != null) {
            if (authorID == -3) {
                authorName = "Server";
            } else if (Game.client.playerManager.containsPlayer(authorID) && Game.client.playerManager.getPlayer(authorID).displayName != null) {
                authorName = Game.client.playerManager.getPlayer(authorID).displayName;
            } else if (Game.client.player.id == authorID && Game.client.player.displayName != null) {
                authorName = Game.client.player.displayName;
            } else {
                authorName = "(Name Retreival Error)";
            }
        } else {
            authorName = "(Name Retrieval Error)";
        }
    }
    
    public void update() {
        // Update the fadingFrame
        switch (state) {
            case FADING_IN:
                fadingFrame++;
                break;
            case DISPLAYING:
                if (isPastDisplayTime()) {
                    state = ChatMessageState.FADING_OUT;
                    // don't break, continue to fading
                } else {
                    break;
                }
            case FADING_OUT:
                fadingFrame++;
                // Don't check if it is finished fading, that will be done in the methods leading up to rendering because it needs to have lines filled.
                break;
            case TIMED_OUT:
                // Do nothing
                break;
        }
    }

    public String getMessageToDisplay() {
        String newMessage = "";
        if (Game.settings.isSettingEnabled(SettingEnum.SHOULD_SHOW_CHAT_TIMES)) {
            newMessage += "[" + formattedTime + "] ";
        }
        if (Game.settings.isSettingEnabled(SettingEnum.SHOULD_SHOW_CHAT_NAMES)) {
            newMessage += "{" + authorName + "} ";
        }
        if (Game.settings.isSettingEnabled(SettingEnum.SHOULD_FILTER_CHAT)) {
            newMessage += filteredMessage;
        } else {
            newMessage += message;
        }

        return newMessage;
        //return state.toString() + ", " + fadingFrame;
    }
    private boolean isPastDisplayTime() {
        return System.currentTimeMillis() - displayTimeStart > millisToDisplayFor;
    }
    public boolean shouldDisplayMessage() {
        return Game.keyBindings.actionsHeld.contains("show_chat") || (state == ChatMessageState.FADING_IN || state == ChatMessageState.DISPLAYING || state == ChatMessageState.FADING_OUT);
    }
    public int getMessageHeightSubtraction(int heightPerLine) { // heightPerLine needs to be calculated with FontMetrics and the Font that will be used to render the message text.
        if (state == ChatMessageState.DISPLAYING || state == ChatMessageState.TIMED_OUT) {
            return 0;
        }
        int totalHeight = lines.size() * heightPerLine;
        int smoothHeight = getMessageHeight(heightPerLine);
        return totalHeight - smoothHeight;
    }
    public int getMessageHeight(int heightPerLine) { // heightPerLine needs to be calculated with FontMetrics and the Font that will be used to render the message text.
        if (lines == null) { // messageLines should always be set shortly before calling this method, and if not then it should at least have something in it.
            System.out.println("messageLines is null in ChatMessage.getSmoothedHeight()!");
            EngineCalculator.printStackTrace();
            return -100;
        }
        switch (state) {
            case FADING_IN:
                if (fadingFrame >= getMaxFadingFrame()) {
                    displayTimeStart = System.currentTimeMillis();
                    fadingFrame = 0;
                    state = ChatMessageState.DISPLAYING;
                } else {
                    return (int)((double)(lines.size() * heightPerLine) * getFadingProgress());
                }
                break;
            case FADING_OUT:
                if (fadingFrame >= getMaxFadingFrame()) {
                    state = ChatMessageState.TIMED_OUT;
                } else {
                    return (int)(((double)lines.size() * heightPerLine) * getFadingProgress());
                }
        }
        if (state == ChatMessageState.DISPLAYING) {
            return lines.size() * heightPerLine;
        } else {
            return -1;
        }
    }
    private double getFadingProgress() {
        int maxFadingFrame = getMaxFadingFrame();
        double progression =  Math.max(0, Math.min(1.0, EngineCalculator.tweenValue((double)fadingFrame / maxFadingFrame, TweenEquations.easeOutSine)));
        if (state == ChatMessageState.FADING_OUT) {progression = 1.0 - progression;}
        return progression;
    }
    private int getMaxFadingFrame() {
        return lines.size() * ChatManager.fadingFramesPerLine - (lines.size() > 1 ? ((int)(lines.size() * ChatManager.fadingFramesPerLine * ChatManager.fadingLineOverlap)) : 0);
    }
    public void setLines(ArrayList<String> lines) {
        this.lines = lines;
    }
    public void setChatLines() { // This is to get the lines and alphas linked, the lines should have been made by ChatManager before calling this method.
        if (lines == null) { // messageLines should always be set shortly before calling this method, and if not then it should at least have something in it.
            System.out.println("messageLines is null in ChatMessage.getChatLines()!");
            EngineCalculator.printStackTrace();
            chatLines = null; // Cause errors so that it is easier to debut
            return;
        }

        ArrayList<ChatLine> chatLines = new ArrayList<>();
        
        int tempFrame = 0;

        if (state == ChatMessageState.FADING_OUT) { // This offsets the calculations so that the fade-out happens before the moving chat box or other messages take its place
            tempFrame -= ChatManager.fadingFramesPerLine;
            tempFrame += ChatManager.fadingFramesPerLine * ChatManager.fadingLineOverlap; // Overlap
        }
        
        switch (state) {
            case FADING_IN:
                ArrayList<ChatLine> tempLines = new ArrayList<>();
                for (int i = lines.size() - 1; i >= 0; i--) {
                    String lineText = lines.get(i);
                    double alpha = 1.0;
                    if (fadingFrame <= tempFrame) {
                        // Fading frame has not yet come to the fading window for this line
                        alpha = 0.0;
                    } else if (fadingFrame >= tempFrame + ChatManager.fadingFramesPerLine) {
                        // Fading frame is past the fading window for this line
                        alpha = 1.0;
                    } else {
                        // Fading frame is in the fading window for this line
                        double fadingProgression = fadingFrame == 0 ? 0 : EngineCalculator.tweenValue((double)(tempFrame - fadingFrame) / ChatManager.fadingFramesPerLine, TweenEquations.easeInQuad);
                        alpha = Math.max(0, Math.min(1, fadingProgression));
                    }
                        
                    tempLines.add(new ChatLine(lineText, alpha));
                    tempFrame += ChatManager.fadingFramesPerLine; // Increase tempFrame
                    tempFrame -= ChatManager.fadingFramesPerLine * ChatManager.fadingLineOverlap; // Decrease tempFrame to account for line fading overlap
                }
                // Reverse the order of the lines
                for (int i = tempLines.size() - 1; i >= 0; i--) {
                    chatLines.add(tempLines.get(i));
                }
                break;
            case FADING_OUT:
                for (int i = 0; i < lines.size(); i++) {
                    String lineText = lines.get(i);
                    double alpha = 1.0;
                    if (fadingFrame <= tempFrame) {
                        // Fading frame has not yet come to the fading window for this line
                        alpha = 1.0;
                    } else if (fadingFrame >= tempFrame + ChatManager.fadingFramesPerLine) {
                        // Fading frame is past the fading window for this line
                        alpha = 0.0;
                    } else {
                        // Fading frame is in the fading window for this line
                        double fadingProgression = fadingFrame == 0 ? 0 : EngineCalculator.tweenValue((double)(tempFrame - fadingFrame) / ChatManager.fadingFramesPerLine, TweenEquations.easeInQuad);
                        alpha = 1.0 - Math.max(0, Math.min(1, fadingProgression));
                    }
                        
                    chatLines.add(new ChatLine(lineText, alpha));
                    tempFrame += ChatManager.fadingFramesPerLine; // Increase tempFrame
                    tempFrame -= ChatManager.fadingFramesPerLine * ChatManager.fadingLineOverlap; // Decrease tempFrame to account for line fading overlap
                }
                break;
            case DISPLAYING:
                for (String text : lines) {
                    chatLines.add(new ChatLine(text, 1.0));
                }
                break;
            case TIMED_OUT:
                for (String text : lines) {
                    chatLines.add(new ChatLine(text, 1.0));
                }
                break;
        }
        // if (state == ChatMessageState.FADING_OUT) {alpha = 1.0 - alpha;}
        this.chatLines = chatLines;
    }
}
