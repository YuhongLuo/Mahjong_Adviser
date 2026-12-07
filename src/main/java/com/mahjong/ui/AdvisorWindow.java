package com.mahjong.ui;

import com.mahjong.capture.ScreenCapturer;
import com.mahjong.logic.BoardState;
import com.mahjong.logic.DiscardAdvisor;
import com.mahjong.logic.DiscardAdvisor.Recommendation;
import com.mahjong.logic.Tile;
import com.mahjong.vision.TileRecognizer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AdvisorWindow extends JFrame {
    // Adjust these 4 percentages to match your hand row in test_board.png
    private static final double HAND_START_X = 0.04; // 14% from left
    private static final double HAND_START_Y = 0.84; // 83% from top
    private static final double HAND_WIDTH   = 0.70; // 72% wide
    private static final double HAND_HEIGHT  = 0.10; // 10% tall

    private final BoardState boardState = new BoardState();
    private final DiscardAdvisor advisor = new DiscardAdvisor();
    private final TileRecognizer recognizer = new TileRecognizer("templates");
    private ScreenCapturer capturer;

    private final JTextField handField = new JTextField("1m 2m 3m 4m 5m 6m 2p 3p 5s 5s E E W R");
    private final JTextField discardsField = new JTextField("1p 4p 4p E");
    private final JSpinner meldsSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 4, 1));
    private final JTextArea resultArea = new JTextArea(7, 36);

    public AdvisorWindow() {
        try {
            capturer = new ScreenCapturer();
        } catch (AWTException e) {
            System.err.println("ScreenCapturer init failed: " + e.getMessage());
        }

        setTitle("Mahjong Adviser");
        setAlwaysOnTop(true);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(new Color(30, 34, 40));

        JPanel inputPanel = new JPanel(new GridLayout(3, 2, 8, 8));
        inputPanel.setOpaque(false);

        inputPanel.add(createLabel("My Hand (14 tiles):"));
        styleTextField(handField);
        inputPanel.add(handField);

        inputPanel.add(createLabel("Visible Discards/Melds:"));
        styleTextField(discardsField);
        inputPanel.add(discardsField);

        inputPanel.add(createLabel("Declared Melds Count:"));
        meldsSpinner.setFont(new Font("SansSerif", Font.BOLD, 13));
        inputPanel.add(meldsSpinner);

        // Button Row
        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 8, 0));
        buttonPanel.setOpaque(false);

        JButton captureBtn = createButton("Capture Screen", new Color(31, 111, 235));
        captureBtn.addActionListener(e -> captureAndAnalyze());

        JButton analyzeBtn = createButton("Analyze Manual", new Color(46, 160, 67));
        analyzeBtn.addActionListener(e -> runManualAnalysis());

        buttonPanel.add(captureBtn);
        buttonPanel.add(analyzeBtn);

        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        resultArea.setBackground(new Color(22, 25, 30));
        resultArea.setForeground(new Color(230, 237, 243));
        resultArea.setBorder(new EmptyBorder(8, 8, 8, 8));

        JPanel topSection = new JPanel(new BorderLayout(8, 10));
        topSection.setOpaque(false);
        topSection.add(inputPanel, BorderLayout.CENTER);
        topSection.add(buttonPanel, BorderLayout.SOUTH);

        root.add(topSection, BorderLayout.NORTH);
        root.add(new JScrollPane(resultArea), BorderLayout.CENTER);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
        runManualAnalysis();
    }

    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        return btn;
    }

    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(new Color(201, 209, 217));
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        return label;
    }

    private void styleTextField(JTextField field) {
        field.setFont(new Font("Monospaced", Font.PLAIN, 13));
        field.setBackground(new Color(22, 25, 30));
        field.setForeground(Color.WHITE);
        field.setCaretColor(Color.WHITE);
    }

    private void captureAndAnalyze() {
        if (capturer == null) {
            resultArea.setText("Screen capturer unavailable.");
            return;
        }
        Optional<BufferedImage> imgOpt = capturer.captureGameWindow("联众", "test_board.png");
        if (imgOpt.isEmpty()) {
            resultArea.setText("Could not capture game window or find test_board.png.");
            return;
        }

        BufferedImage board = imgOpt.get();
        // Dumps 14 raw slices so you can calibrate coordinates & build templates
        recognizer.dumpDebugSlices(board, HAND_START_X, HAND_START_Y, HAND_WIDTH, HAND_HEIGHT, 14, "debug_slices");

        List<Tile> detectedHand = recognizer.recognizeRow(
                board, HAND_START_X, HAND_START_Y, HAND_WIDTH, HAND_HEIGHT, 14);

        if (detectedHand.isEmpty()) {
            resultArea.setText("Captured screen (" + board.getWidth() + "x" + board.getHeight() + ").\n"
                    + "Check 'debug_slices/' folder to verify tile alignment,\n"
                    + "then copy/rename clean tile PNGs into 'templates/' (e.g., 1m.png).");
            return;
        }

        String handText = detectedHand.stream().map(Tile::getCode).collect(Collectors.joining(" "));
        handField.setText(handText);
        boardState.updateState(detectedHand, Collections.emptyList());
        displayRecommendations((int) meldsSpinner.getValue());
    }

    private void runManualAnalysis() {
        try {
            List<Tile> hand = BoardState.parseTiles(handField.getText());
            List<Tile> discards = BoardState.parseTiles(discardsField.getText());
            int melds = (int) meldsSpinner.getValue();

            boardState.updateState(hand, discards);
            displayRecommendations(melds);
        } catch (IllegalArgumentException ex) {
            resultArea.setText("Input Error: " + ex.getMessage() + "\nUse codes like: 1m 2p 3s E R Wh");
        }
    }

    private void displayRecommendations(int melds) {
        List<Recommendation> recs = advisor.getRecommendations(boardState, melds);
        if (recs.isEmpty()) {
            resultArea.setText("Enter your hand tiles above and click Analyze.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("TOP DISCARD SUGGESTIONS:\n");
        sb.append("----------------------------------------\n");
        for (int i = 0; i < Math.min(3, recs.size()); i++) {
            Recommendation r = recs.get(i);
            String status = (r.resultingShanten() == 0) ? "TENPAI (Ready)"
                    : (r.resultingShanten() < 0) ? "WINNING HAND!"
                    : r.resultingShanten() + " away";
            sb.append(String.format("%d. Discard [%s] -> %s\n   Outs: %d live tiles %s\n\n",
                    i + 1, r.discard().getCode(), status, r.liveOutsCount(), r.usefulTiles()));
        }
        resultArea.setText(sb.toString());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdvisorWindow().setVisible(true));
    }
}
