package com.mahjong.capture;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.RECT;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ScreenCapturer {
    private final Robot robot;
    private final boolean isWindows;

    public ScreenCapturer() throws AWTException {
        this.robot = new Robot();
        this.isWindows = System.getProperty("os.name").toLowerCase().contains("win");
    }

    /**
     * Captures the LianZhong window on Windows by matching part of its window title.
     * On macOS/Linux, loads a local test screenshot from disk so you can develop offline.
     */
    public Optional<BufferedImage> captureGameWindow(String windowTitleKeyword, String macFallbackImagePath) {
        if (!isWindows) {
            return loadTestImage(macFallbackImagePath);
        }

        HWND targetHwnd = findWindowByKeyword(windowTitleKeyword);
        if (targetHwnd == null) {
            System.out.println("Game window not found matching: " + windowTitleKeyword);
            return Optional.empty();
        }

        RECT rect = new RECT();
        if (!User32.INSTANCE.GetWindowRect(targetHwnd, rect)) {
            return Optional.empty();
        }

        int width = rect.right - rect.left;
        int height = rect.bottom - rect.top;
        if (width <= 0 || height <= 0) {
            return Optional.empty(); // Window is likely minimized
        }

        Rectangle captureBounds = new Rectangle(rect.left, rect.top, width, height);
        return Optional.of(robot.createScreenCapture(captureBounds));
    }

    /**
     * Scans all open Windows desktop windows and finds the first visible one containing the keyword.
     */
    private HWND findWindowByKeyword(String keyword) {
        final HWND[] found = new HWND[1];
        String lowerKeyword = keyword.toLowerCase();

        User32.INSTANCE.EnumWindows((hwnd, data) -> {
            if (!User32.INSTANCE.IsWindowVisible(hwnd)) {
                return true;
            }
            char[] buffer = new char[512];
            User32.INSTANCE.GetWindowText(hwnd, buffer, 512);
            String title = Native.toString(buffer).trim();

            if (!title.isEmpty() && title.toLowerCase().contains(lowerKeyword)) {
                found[0] = hwnd;
                return false; // Stop enumerating once found
            }
            return true;
        }, null);

        return found[0];
    }

    /**
     * Helper for Windows setup: lists all currently open window titles so you can verify the exact game title.
     */
    public List<String> listOpenWindowsOnWindows() {
        List<String> titles = new ArrayList<>();
        if (!isWindows) return titles;

        User32.INSTANCE.EnumWindows((hwnd, data) -> {
            if (User32.INSTANCE.IsWindowVisible(hwnd)) {
                char[] buffer = new char[512];
                User32.INSTANCE.GetWindowText(hwnd, buffer, 512);
                String title = Native.toString(buffer).trim();
                if (!title.isEmpty()) {
                    titles.add(title);
                }
            }
            return true;
        }, null);
        return titles;
    }

    /**
     * Loads a saved screenshot (e.g., "test_board.png") when testing on Mac.
     */
    public Optional<BufferedImage> loadTestImage(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return Optional.empty();
        }
        File file = new File(imagePath);
        if (!file.exists()) {
            System.out.println("Test screenshot not found at: " + file.getAbsolutePath());
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(ImageIO.read(file));
        } catch (IOException e) {
            System.err.println("Failed to read test image: " + e.getMessage());
            return Optional.empty();
        }
    }

    // Quick verification runner
    public static void main(String[] args) throws AWTException {
        ScreenCapturer capturer = new ScreenCapturer();
        // On Mac, looks for "test_board.png" in your project root folder
        Optional<BufferedImage> img = capturer.captureGameWindow("联众", "test_board.png");
        img.ifPresentOrElse(
                bi -> System.out.println("Captured image successfully! Size: " + bi.getWidth() + "x" + bi.getHeight()),
                () -> System.out.println("No image captured yet (place a test_board.png in project root to test on Mac).")
        );
    }
}
