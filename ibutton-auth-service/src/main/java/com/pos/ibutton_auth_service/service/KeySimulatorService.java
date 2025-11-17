package com.pos.ibutton.service;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.*;
import java.awt.event.KeyEvent;

@Service
public class KeySimulatorService {

    private static final Logger logger = LoggerFactory.getLogger(KeySimulatorService.class);
    private Robot robot;

    public KeySimulatorService() {
        try {
            this.robot = new Robot();
            this.robot.setAutoDelay(40);
//            this.robot.setAutoRepeatOn(false);
        } catch (AWTException e) {
            logger.error("Failed to initialize Robot for key simulation", e);
            throw new RuntimeException("Failed to initialize key simulation", e);
        }
    }

    /**
     * Simulates typing a string of characters
     */
    public void sendString(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }

        try {
            logger.debug("Sending string: {}", text);

            for (char c : text.toCharArray()) {
                typeCharacter(c);
                Thread.sleep(10); // Small delay between characters
            }

            // Add period at the end like the original Node.js version
            typeCharacter('.');

            logger.debug("Finished sending string: {}", text);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("String sending interrupted", e);
        } catch (Exception e) {
            logger.error("Error sending string: {}", text, e);
        }
    }

    /**
     * Simulates typing characters in order (equivalent to sendCharsInOrder)
     */
    public void sendCharsInOrder(String text) {
        sendString(text);
    }

    /**
     * Simulates pressing a hotkey
     */
    public void hitHotkey(int keyCode) {
        try {
            robot.keyPress(keyCode);
            robot.keyRelease(keyCode);
            logger.debug("Hotkey pressed: {}", keyCode);
        } catch (Exception e) {
            logger.error("Error pressing hotkey: {}", keyCode, e);
        }
    }

    /**
     * Types a single character
     */
    private void typeCharacter(char character) {
        try {
            if (Character.isUpperCase(character)) {
                robot.keyPress(KeyEvent.VK_SHIFT);
                robot.keyPress(Character.toUpperCase(character));
                robot.keyRelease(Character.toUpperCase(character));
                robot.keyRelease(KeyEvent.VK_SHIFT);
            } else if (Character.isLowerCase(character)) {
                int keyCode = Character.toUpperCase(character);
                robot.keyPress(keyCode);
                robot.keyRelease(keyCode);
            } else if (Character.isDigit(character)) {
                int keyCode = character - '0' + KeyEvent.VK_0;
                robot.keyPress(keyCode);
                robot.keyRelease(keyCode);
            } else {
                // Handle special characters
                typeSpecialCharacter(character);
            }
        } catch (Exception e) {
            logger.error("Error typing character: {}", character, e);
        }
    }

    /**
     * Types special characters
     */
    private void typeSpecialCharacter(char character) {
        int keyCode;
        boolean needShift = false;

        switch (character) {
            case '.':
                keyCode = KeyEvent.VK_PERIOD;
                break;
            case ',':
                keyCode = KeyEvent.VK_COMMA;
                break;
            case ' ':
                keyCode = KeyEvent.VK_SPACE;
                break;
            case '-':
                keyCode = KeyEvent.VK_MINUS;
                break;
            case '_':
                keyCode = KeyEvent.VK_MINUS;
                needShift = true;
                break;
            case ':':
                keyCode = KeyEvent.VK_SEMICOLON;
                needShift = true;
                break;
            case ';':
                keyCode = KeyEvent.VK_SEMICOLON;
                break;
            case '!':
                keyCode = KeyEvent.VK_1;
                needShift = true;
                break;
            case '@':
                keyCode = KeyEvent.VK_2;
                needShift = true;
                break;
            case '#':
                keyCode = KeyEvent.VK_3;
                needShift = true;
                break;
            case '$':
                keyCode = KeyEvent.VK_4;
                needShift = true;
                break;
            case '%':
                keyCode = KeyEvent.VK_5;
                needShift = true;
                break;
            case '^':
                keyCode = KeyEvent.VK_6;
                needShift = true;
                break;
            case '&':
                keyCode = KeyEvent.VK_7;
                needShift = true;
                break;
            case '*':
                keyCode = KeyEvent.VK_8;
                needShift = true;
                break;
            case '(':
                keyCode = KeyEvent.VK_9;
                needShift = true;
                break;
            case ')':
                keyCode = KeyEvent.VK_0;
                needShift = true;
                break;
            default:
                logger.warn("Unsupported character: {}", character);
                return;
        }

        if (needShift) {
            robot.keyPress(KeyEvent.VK_SHIFT);
        }

        robot.keyPress(keyCode);
        robot.keyRelease(keyCode);

        if (needShift) {
            robot.keyRelease(KeyEvent.VK_SHIFT);
        }
    }

    /**
     * Check if key simulation is available
     */
    public boolean isAvailable() {
        return robot != null;
    }
}