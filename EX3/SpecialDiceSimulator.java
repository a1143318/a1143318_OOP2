import javax.swing.*;
import java.awt.*;
import java.util.Random;

public class SpecialDiceSimulator extends JFrame {
    // 統計與分數變數
    private int score = 1000;     // 初始積分
    private int highScore = 1000; // 最高紀錄
    private int count = 0;
    private int totalSum = 0;
    private int winStreak = 0;    // 連中次數
    private int doubleCount = 0;  // 對子次數

    // 介面元件
    private JLabel scoreLabel;
    private JLabel infoLabel;
    private JLabel resultLabel;
    private DicePanel dice1Panel;
    private DicePanel dice2Panel;
    private JComboBox<String> guessBox; // 預測選項
    private JComboBox<String> betBox;   // 下注分數選項
    private JButton rollButton;
    private JButton resetButton;

    private Random random = new Random();
    private Timer animTimer;
    private int ticks = 0;

    public SpecialDiceSimulator() {
        // 1. 基礎視窗設定
        setTitle("特別版：雙骰猜大小模擬器 (積分版)");
        setSize(520, 420);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // 2. 上方：積分面板 + 統計資訊
        JPanel topPanel = new JPanel(new GridLayout(2, 1, 2, 4));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));

        scoreLabel = new JLabel("目前積分：1000 | 最高紀錄：1000", SwingConstants.CENTER);
        scoreLabel.setFont(new Font("微軟正黑體", Font.BOLD, 18));
        scoreLabel.setForeground(new Color(0, 102, 204));

        infoLabel = new JLabel("已擲 0 次 | 平均 0.00 | 對子 0 次 | 連中 0 次", SwingConstants.CENTER);
        infoLabel.setFont(new Font("微軟正黑體", Font.PLAIN, 13));
        infoLabel.setForeground(Color.DARK_GRAY);

        topPanel.add(scoreLabel);
        topPanel.add(infoLabel);
        add(topPanel, BorderLayout.NORTH);

        // 3. 中央：兩顆骰子並排 + 結果提示
        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
        JPanel diceContainer = new JPanel(new FlowLayout(FlowLayout.CENTER, 28, 12));

        dice1Panel = new DicePanel();
        dice2Panel = new DicePanel();
        diceContainer.add(dice1Panel);
        diceContainer.add(dice2Panel);

        resultLabel = new JLabel("選擇預測與下注分數，點擊「擲雙骰」開始！", SwingConstants.CENTER);
        resultLabel.setFont(new Font("微軟正黑體", Font.BOLD, 16));
        resultLabel.setForeground(Color.DARK_GRAY);

        centerPanel.add(diceContainer, BorderLayout.CENTER);
        centerPanel.add(resultLabel, BorderLayout.SOUTH);
        add(centerPanel, BorderLayout.CENTER);

        // 4. 下方：控制區（預測 + 下注 + 按鈕）
        JPanel bottomPanel = new JPanel(new GridLayout(2, 1, 5, 8));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(5, 15, 12, 15));

        JPanel selectPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        String[] options = {"不預測 (純擲骰)", "猜大 8~12 (1賠1)", "猜小 2~6 (1賠1)", "猜七 剛好7 (1賠3)"};
        guessBox = new JComboBox<>(options);
        guessBox.setFont(new Font("微軟正黑體", Font.PLAIN, 13));

        String[] bets = {"下注 50", "下注 100", "下注 200", "All In (全押)"};
        betBox = new JComboBox<>(bets);
        betBox.setSelectedIndex(1); // 預設下注 100
        betBox.setFont(new Font("微軟正黑體", Font.PLAIN, 13));

        selectPanel.add(new JLabel("玩法："));
        selectPanel.add(guessBox);
        selectPanel.add(new JLabel("籌碼："));
        selectPanel.add(betBox);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        rollButton = new JButton("擲雙骰");
        rollButton.setFont(new Font("微軟正黑體", Font.BOLD, 16));
        rollButton.setPreferredSize(new Dimension(130, 36));

        resetButton = new JButton("重置遊戲");
        resetButton.setFont(new Font("微軟正黑體", Font.PLAIN, 14));
        resetButton.setPreferredSize(new Dimension(110, 36));
        resetButton.setEnabled(false);

        btnPanel.add(rollButton);
        btnPanel.add(resetButton);

        bottomPanel.add(selectPanel);
        bottomPanel.add(btnPanel);
        add(bottomPanel, BorderLayout.SOUTH);

        // 5. 綁定事件
        rollButton.addActionListener(e -> startRoll());
        resetButton.addActionListener(e -> resetGame());

        setVisible(true);
    }

    /**
     * 取得本次實際下注金額（避免超過目前積分）
     */
    private int getCurrentBet() {
        int idx = betBox.getSelectedIndex();
        if (idx == 0) return Math.min(50, score);
        if (idx == 1) return Math.min(100, score);
        if (idx == 2) return Math.min(200, score);
        return score; // All In
    }

    private void startRoll() {
        int choice = guessBox.getSelectedIndex();
        if (choice != 0 && score <= 0) {
            resultLabel.setText("積分已歸零，請點擊「重置遊戲」重新開始！");
            resultLabel.setForeground(Color.RED);
            return;
        }

        rollButton.setEnabled(false);
        resetButton.setEnabled(false);
        guessBox.setEnabled(false);
        betBox.setEnabled(false);
        resultLabel.setText("骰子滾動中...");
        resultLabel.setForeground(Color.GRAY);

        ticks = 0;
        animTimer = new Timer(50, e -> {
            dice1Panel.setValue(random.nextInt(6) + 1);
            dice2Panel.setValue(random.nextInt(6) + 1);
            ticks++;

            if (ticks >= 10) {
                animTimer.stop();
                finishRoll();
                guessBox.setEnabled(true);
                betBox.setEnabled(true);
                resetButton.setEnabled(true);
                // 破產時鎖定擲骰按鈕
                rollButton.setEnabled(score > 0 || guessBox.getSelectedIndex() == 0);
            }
        });
        animTimer.start();
    }

    private void finishRoll() {
        int d1 = random.nextInt(6) + 1;
        int d2 = random.nextInt(6) + 1;
        int sum = d1 + d2;
        boolean isDouble = (d1 == d2);

        dice1Panel.setValue(d1);
        dice2Panel.setValue(d2);

        count++;
        totalSum += sum;
        if (isDouble) doubleCount++;

        int choice = guessBox.getSelectedIndex();
        int bet = getCurrentBet();
        String msg = String.format("點數 %d+%d = %d", d1, d2, sum);

        if (choice == 0) {
            // 純擲骰模式：不扣分，擲出對子送幸運分
            if (isDouble) {
                score += 50;
                msg += "【對子！】幸運獎勵 +50 分";
                resultLabel.setForeground(new Color(184, 134, 11));
            } else {
                resultLabel.setForeground(Color.BLACK);
            }
        } else {
            boolean win = (choice == 1 && sum >= 8) ||
                          (choice == 2 && sum <= 6) ||
                          (choice == 3 && sum == 7);

            if (win) {
                winStreak++;
                int multiplier = (choice == 3) ? 3 : 1; // 猜七 1賠3，其他 1賠1
                int delta = bet * multiplier;

                if (isDouble) {
                    delta *= 2; // 猜中且擲出對子，獎金翻倍
                    msg += "【對子翻倍!】";
                }
                if (winStreak >= 3) {
                    delta += 30; // 連勝 3 次以上額外獎勵
                    msg += "【連勝+30】";
                }

                score += delta;
                msg += String.format(" 猜中！+%d 分", delta);
                resultLabel.setForeground(new Color(0, 140, 60));
            } else {
                winStreak = 0;
                score -= bet;
                msg += String.format(" 沒猜中... -%d 分", bet);
                resultLabel.setForeground(Color.RED);
            }
        }

        if (score > highScore) highScore = score;
        if (score <= 0) {
            score = 0;
            msg = "積分歸零，已破產！請按「重置遊戲」";
            resultLabel.setForeground(Color.RED);
        }

        resultLabel.setText(msg);
        updateLabels();
    }

    private void updateLabels() {
        double avg = count == 0 ? 0.0 : (double) totalSum / count;
        scoreLabel.setText(String.format("目前積分：%d | 最高紀錄：%d", score, highScore));
        infoLabel.setText(String.format(
            "已擲 %d 次 | 平均 %.2f | 對子 %d 次 | 連中 %d 次",
            count, avg, doubleCount, winStreak
        ));
    }

    private void resetGame() {
        score = 1000;
        count = 0;
        totalSum = 0;
        doubleCount = 0;
        winStreak = 0;
        dice1Panel.setValue(0);
        dice2Panel.setValue(0);
        resultLabel.setText("遊戲已重置，祝你好運！");
        resultLabel.setForeground(Color.DARK_GRAY);
        updateLabels();
        rollButton.setEnabled(true);
        resetButton.setEnabled(false);
    }

    /**
     * 自訂骰子繪圖元件
     */
    private static class DicePanel extends JPanel {
        private int value = 0;

        DicePanel() {
            setPreferredSize(new Dimension(110, 110));
        }

        void setValue(int val) {
            this.value = val;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(Color.WHITE);
            g2.fillRoundRect(5, 5, 100, 100, 20, 20);
            g2.setColor(Color.DARK_GRAY);
            g2.drawRoundRect(5, 5, 100, 100, 20, 20);

            if (value == 0) {
                g2.setFont(new Font("SansSerif", Font.BOLD, 36));
                g2.drawString("?", 45, 68);
                return;
            }

            if (value == 1) g2.setColor(Color.RED);
            else if (value == 6) g2.setColor(new Color(0, 140, 60));
            else g2.setColor(Color.BLACK);

            if (value % 2 == 1) drawDot(g2, 55, 55);
            if (value >= 2) { drawDot(g2, 30, 30); drawDot(g2, 80, 80); }
            if (value >= 4) { drawDot(g2, 80, 30); drawDot(g2, 30, 80); }
            if (value == 6) { drawDot(g2, 30, 55); drawDot(g2, 80, 55); }
        }

        private void drawDot(Graphics2D g2, int x, int y) {
            g2.fillOval(x - 8, y - 8, 16, 16);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SpecialDiceSimulator());
    }
}
