package com.shockWave.networking;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;

import com.shockWave.Game;
import com.shockWave.engine.EngineCalculator;
import com.shockWave.graphics.GraphicsCalculator;
import com.shockWave.graphics.RenderEngine;
import com.shockWave.libraries.ConstantLibrary;

import aurelienribon.tweenengine.TweenEquations;
import io.github.bramatmire.profanity.ProfanityFilter;

public class ChatManager {
    
    private static ProfanityFilter profanityFilter = ProfanityFilter.defaultFilter();

    public ArrayList<ChatMessage> chatMessageHistory = new ArrayList<>();

    public static int secondsToDisplayMessageFor = 10; // Number of seconds to display message for before starting fading, fading length is dependent on message length
    public static int fadingFramesPerLine = EngineCalculator.secondsToFrames(0.25); // was 0.25 // How long each frame fades for (not counting overlap)
    public static double fadingLineOverlap= 0.5; // !!MUST BE <= 1!! Ammount of the fade time overlaps between lines
    public static int messageLengthBorder = 75; // This message doesn't reflect what it is for very well

    // For smoothly changing the border size
    private boolean hasRenderedMessagesRecently = false;
    private int maxBorderFadeFrame = EngineCalculator.secondsToFrames(0.4);
    private int borderFadeFrame = 0;

    public ChatManager() {}

    public void addChatMessage(String unfilteredMessage, short authorID) {
        chatMessageHistory.add(new ChatMessage(unfilteredMessage, authorID));
    }
    public void update() {
        // This incriments a frame counter for border faing.
        // It uses hasRenderedMessagesRecently to check if there are any messages being displayed that should have a border.
        if (hasRenderedMessagesRecently) {
            if (borderFadeFrame < maxBorderFadeFrame) {
                borderFadeFrame++;
            }
        } else {
            if (borderFadeFrame > 0) {
                borderFadeFrame--;
            }
        }

        for (ChatMessage cm : chatMessageHistory) {
            cm.update();
        }
    }

    // Static chat filtering methods
    public static String filterChatMessage(String message) {
        if (profanityFilter.containsProfanity(message)) {
            return blockOutMessage(message);
        } else {
            return message;
        }
    }
    private static String blockOutMessage(String message) {
        String newMessage = "";
        for (int i = 0; i < message.length(); i++) {
            newMessage += "*";
        }
        return newMessage;
    }

    // Rendering and rendering getter methods
    private int getBorderSize(int maxBorderSize) {
        double progression = Math.max(0, Math.min(1, (double)borderFadeFrame / maxBorderFadeFrame));
        int width = (int)(maxBorderSize * EngineCalculator.tweenValue(progression, TweenEquations.easeInOutQuad));
        return width;
    }
    private ArrayList<ChatMessage> getMessagesToDisplay() {
        ArrayList<ChatMessage> messages = new ArrayList<>();

        for (ChatMessage cm : chatMessageHistory) {
            if (cm.shouldDisplayMessage()) {
                messages.add(cm);
            }
        }

        return messages;
    }
//         Hello world this is a very long message and I want to know if you can render it all anyway that's all so have fun!!!!
    public void render(Graphics2D g, double alphaDouble, boolean shouldRenderDebug) {
        // shouldRenderDebug is not currently used...
        
        g.setFont(ConstantLibrary.GUI.CHAT_FONT);
        FontMetrics fm = g.getFontMetrics();

        Point cornerOfBackground = new Point(50, 50);
        int horizontalBorderSize = 25;
        int verticalBorderSize = getBorderSize(horizontalBorderSize); // Border per side
        int cornerRoundness = (int)(verticalBorderSize);
        int maxChatWidth = 1000;
        int maxChatHeight = 600; // Will be changed to the height of the most number of lines that can fit in this height
        int maxChatLines = (int)(Math.floor((double)maxChatHeight / fm.getHeight()));
        maxChatHeight = maxChatLines * fm.getHeight();
        int currentChatHeight = 0;

        // Separate each message into separate lines and get total height
        ArrayList<ChatMessage> messagesToRender = new ArrayList<>(); // Messages that will be displayed because there is enough room for them
        ArrayList<ChatMessage> messagesThatShouldBeDisplayed = getMessagesToDisplay(); // Messages that could be displayed if there is enough room

        boolean hasAddedLastMessage = false;
        for (int i = messagesThatShouldBeDisplayed.size() - 1; i >= 0; i--) {
            ChatMessage cm = messagesThatShouldBeDisplayed.get(i);
            cm.setLines(GraphicsCalculator.separateStringIntoLines(cm.getMessageToDisplay(), maxChatWidth, fm)); 
            cm.setChatLines(); // Calculates alpha for each line and makes a list of ChatLine objects for rendering (they each include an alpha value)
            int messageHeight = cm.getMessageHeight(fm.getHeight());

            if (messageHeight == -1) {continue;} // Its state is TIMED_OUT

            boolean shouldAddMessage = false;
            if (messageHeight + currentChatHeight <= maxChatHeight) {
                shouldAddMessage = true;
            } else {
                // Set background height to as high as it goes. That prevents wierd height changes
                currentChatHeight = maxChatHeight;
                if (hasAddedLastMessage == false) {
                    shouldAddMessage = true;
                    hasAddedLastMessage = true; // Add one message past the height for last-line-fading
                } else {
                    // Don't render any more chat messages
                    break;
                }
            }
            if (shouldAddMessage) {
                if (hasAddedLastMessage == false) {
                    currentChatHeight += messageHeight;
                }
                messagesToRender.add(cm);
            }
        }

        // Set Rects
        Rectangle chatRect = new Rectangle(cornerOfBackground.x + horizontalBorderSize, Game.gameResolution.height - cornerOfBackground.y - verticalBorderSize, maxChatWidth, currentChatHeight);
        chatRect.y -= chatRect.height;
        Rectangle backgroundRect = new Rectangle(cornerOfBackground.x, Game.gameResolution.height - cornerOfBackground.y, chatRect.width + horizontalBorderSize * 2, chatRect.height + verticalBorderSize * 2);
        backgroundRect.y -= backgroundRect.height;
        
        // Render chat background
        g.setColor(Color.DARK_GRAY);
        RenderEngine.setGraphicsAlpha(alphaDouble, g);
        g.fillRoundRect(backgroundRect.x, backgroundRect.y, backgroundRect.width, backgroundRect.height, cornerRoundness, cornerRoundness);

        // Render chat messages until they are too tall
        int linesHeight = 0;

        g.setColor(Color.LIGHT_GRAY);
        if (messagesToRender.size() > 0) {
            hasRenderedMessagesRecently = true;
            boolean hasRenderedLastLine = false;
            for (int i = 0; i < messagesToRender.size(); i++) {
                ChatMessage cm = messagesToRender.get(i);
                // Render each line:
                for (int ii = cm.chatLines.size() - 1; ii >= 0; ii--) {
                    if (hasRenderedLastLine) {break;}
                    double lineAlpha = cm.chatLines.get(ii).alphaDouble; //alphaDouble * cl.alphaDouble;
                    if (linesHeight > maxChatHeight - fm.getHeight()) {
                        if (linesHeight < maxChatHeight && linesHeight > maxChatHeight - fm.getHeight()) {
                            lineAlpha = ((double)(maxChatHeight - linesHeight) / fm.getHeight());
                        } else {
                            lineAlpha = 0;
                        }
                        hasRenderedLastLine = true;
                    }
                    RenderEngine.setGraphicsAlpha(lineAlpha, g);

                    Point lineRenderPosition = new Point(chatRect.x, chatRect.y + chatRect.height - linesHeight - fm.getAscent() / 2 + fm.getDescent());

                    //g.drawString(((Double)cm.chatLines.get(ii).alphaDouble).toString(), lineRenderPosition.x, lineRenderPosition.y);
                    g.drawString(cm.chatLines.get(ii).text, lineRenderPosition.x, lineRenderPosition.y);

                    linesHeight += fm.getHeight();
                }
                linesHeight -= cm.getMessageHeightSubtraction(fm.getHeight());
                if (hasRenderedLastLine) {break;}
            }
        } else {
            hasRenderedMessagesRecently = false;
        }
        // Reset alpha
        RenderEngine.setGraphicsAlpha(1.0, g);
    }
}
