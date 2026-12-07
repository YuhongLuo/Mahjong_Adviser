package com.mahjong.vision;

import com.mahjong.logic.Tile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class TileRecognizer {
    // Standardized comparison size (fast and resilient to slight window resizing)
    private static final int COMPARE_W = 24;
    private static final int COMPARE_H = 32;
    private static final double MATCH_THRESHOLD = 0.18; // Lower = stricter match (0.0 to 1.0)

    private final Map<Tile, int[]> templates = new EnumMap<>(Tile.class);

    public TileRecognizer(String templateDirPath) {
        loadTemplates(templateDirPath);
    }

    /**
     * Loads reference tile images named like "1m.png", "5p.png", "E.png" from the templates folder.
     */
    public void loadTemplates(String dirPath) {
        templates.clear();
        File dir = new File(dirPath);
        if (!dir.exists() || !dir.isDirectory()) {
            dir.mkdirs();
            System.out.println("Created templates folder at: " + dir.getAbsolutePath());
            return;
        }

        File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".png"));
        if (files == null) return;

        for (File file : files) {
            String code = file.getName().substring(0, file.getName().lastIndexOf('.'));
            try {
                Tile tile = Tile.fromCode(code);
                BufferedImage img = ImageIO.read(file);
                if (img != null) {
                    templates.put(tile, toNormalizedVector(img));
                }
            } catch (IllegalArgumentException | IOException e) {
                System.err.println("Skipping template " + file.getName() + ": " + e.getMessage());
            }
        }
        System.out.println("Loaded " + templates.size() + " tile templates.");
    }

    /**
     * Crops a horizontal row of tiles using relative percentages (0.0 to 1.0) of the game window
     * and matches each slot against loaded templates.
     */
    public List<Tile> recognizeRow(BufferedImage boardImg, double startXRatio, double startYRatio,
                                   double widthRatio, double heightRatio, int slotCount) {
        List<Tile> detected = new ArrayList<>();
        if (templates.isEmpty()) {
            System.out.println("Warning: No templates loaded yet! Add cropped tile PNGs to templates/ folder.");
            return detected;
        }

        int imgW = boardImg.getWidth();
        int imgH = boardImg.getHeight();

        int rowX = (int) (imgW * startXRatio);
        int rowY = (int) (imgH * startYRatio);
        int rowW = (int) (imgW * widthRatio);
        int rowH = (int) (imgH * heightRatio);

        double slotWidth = (double) rowW / slotCount;

        for (int i = 0; i < slotCount; i++) {
            int x = rowX + (int) (i * slotWidth);
            int w = (int) slotWidth;
            if (x + w > imgW || rowY + rowH > imgH) continue;

            BufferedImage slotImg = boardImg.getSubimage(x, rowY, w, rowH);
            matchBestTile(slotImg).ifPresent(detected::add);
        }
        return detected;
    }

    /**
     * Helper tool: Slices your test_board.png into 14 raw slot images inside "debug_slices/"
     * so you can easily inspect coordinates and rename clean slices into "templates/1m.png", etc.
     */
    public void dumpDebugSlices(BufferedImage boardImg, double startXRatio, double startYRatio,
                                double widthRatio, double heightRatio, int slotCount, String outDir) {
        File dir = new File(outDir);
        dir.mkdirs();

        int imgW = boardImg.getWidth();
        int imgH = boardImg.getHeight();
        int rowX = (int) (imgW * startXRatio);
        int rowY = (int) (imgH * startYRatio);
        int rowW = (int) (imgW * widthRatio);
        int rowH = (int) (imgH * heightRatio);
        double slotWidth = (double) rowW / slotCount;

        for (int i = 0; i < slotCount; i++) {
            int x = rowX + (int) (i * slotWidth);
            int w = (int) slotWidth;
            if (x + w > imgW || rowY + rowH > imgH) continue;

            BufferedImage slot = boardImg.getSubimage(x, rowY, w, rowH);
            try {
                ImageIO.write(slot, "png", new File(dir, "slot_" + i + ".png"));
            } catch (IOException e) {
                System.err.println("Failed saving slice " + i + ": " + e.getMessage());
            }
        }
        System.out.println("Saved " + slotCount + " debug slices to: " + dir.getAbsolutePath());
    }

    private Optional<Tile> matchBestTile(BufferedImage slotImg) {
        int[] candidateVec = toNormalizedVector(slotImg);
        Tile bestTile = null;
        double lowestDiff = Double.MAX_VALUE;

        for (Map.Entry<Tile, int[]> entry : templates.entrySet()) {
            double diff = calculateDifference(candidateVec, entry.getValue());
            if (diff < lowestDiff) {
                lowestDiff = diff;
                bestTile = entry.getKey();
            }
        }

        if (bestTile != null && lowestDiff <= MATCH_THRESHOLD) {
            return Optional.of(bestTile);
        }
        return Optional.empty(); // Empty slot or unrecognized background
    }

    private int[] toNormalizedVector(BufferedImage src) {
        BufferedImage resized = new BufferedImage(COMPARE_W, COMPARE_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, COMPARE_W, COMPARE_H, null);
        g.dispose();

        int[] rgb = new int[COMPARE_W * COMPARE_H * 3];
        int idx = 0;
        for (int y = 0; y < COMPARE_H; y++) {
            for (int x = 0; x < COMPARE_W; x++) {
                int pixel = resized.getRGB(x, y);
                rgb[idx++] = (pixel >> 16) & 0xFF;
                rgb[idx++] = (pixel >> 8) & 0xFF;
                rgb[idx++] = pixel & 0xFF;
            }
        }
        return rgb;
    }

    private double calculateDifference(int[] a, int[] b) {
        long sumDiff = 0;
        for (int i = 0; i < a.length; i++) {
            sumDiff += Math.abs(a[i] - b[i]);
        }
        // Normalize to 0.0 (identical) - 1.0 (completely opposite)
        return (double) sumDiff / (a.length * 255.0);
    }
}
