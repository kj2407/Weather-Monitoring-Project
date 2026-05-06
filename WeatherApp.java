import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.regex.*;

public class WeatherApp {

    // ── Palette ──────────────────────────────────────────────────────────
    private static final Color BG_TOP    = new Color(0x020617);
    private static final Color BG_BOT    = new Color(0x000000);
    private static final Color CARD      = new Color(0x051326);
    private static final Color CARD_HI   = new Color(0x0B2A4A);
    private static final Color BORDER    = new Color(0x0EA5E9);
    private static final Color BLUE      = new Color(0x00F0FF);
    private static final Color CYAN      = new Color(0x00F0FF);
    private static final Color PURPLE    = new Color(0xB026FF);
    private static final Color ORANGE    = new Color(0xFF003C);
    private static final Color GREEN     = new Color(0x39FF14);
    private static final Color RED       = new Color(0xFF003C);
    private static final Color TXT_HI    = new Color(0xE2E8F0);
    private static final Color TXT_MID   = new Color(0x00F0FF);
    private static final Color TXT_LO    = new Color(0x3B82F6);

    // ── Fonts ─────────────────────────────────────────────────────────────
    private static final Font F_TITLE  = new Font("Monospaced", Font.BOLD, 24);
    private static final Font F_CITY   = new Font("Monospaced", Font.BOLD, 22);
    private static final Font F_COND   = new Font("Monospaced", Font.PLAIN, 14);
    private static final Font F_BIG    = new Font("Monospaced", Font.BOLD, 34);
    private static final Font F_MED    = new Font("Monospaced", Font.BOLD, 13);
    private static final Font F_SMALL  = new Font("Monospaced", Font.PLAIN, 11);
    private static final Font F_INPUT  = new Font("Monospaced", Font.PLAIN, 14);
    private static final Font F_BTN    = new Font("Monospaced", Font.BOLD, 13);

    // ── State ─────────────────────────────────────────────────────────────
    private JFrame frame;
    private JTextField cityInput;
    private PillButton searchBtn, clearBtn;
    private JLabel emojiLbl, cityLbl, condLbl;
    private JLabel tempLbl, humLbl, windLbl;
    private JLabel statusLbl;
    private float[] tick = {0f};

    public WeatherApp() {
        frame = new JFrame("Weather Monitor");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(560, 700);
        frame.setMinimumSize(new Dimension(500, 630));
        frame.setLocationRelativeTo(null);

        // Animated root panel
        JPanel root = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setPaint(new GradientPaint(0, 0, BG_TOP, 0, getHeight(), BG_BOT));
                g2.fillRect(0, 0, getWidth(), getHeight());
                
                // Futuristic grid
                g2.setColor(new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 15));
                int gridSize = 30;
                for (int x = 0; x < getWidth(); x += gridSize) g2.drawLine(x, 0, x, getHeight());
                for (int y = 0; y < getHeight(); y += gridSize) g2.drawLine(0, y, getWidth(), y);
                
                // Animated Scanline
                int scanY = (int) (tick[0] * getHeight() * 2) % (getHeight() + 100) - 50;
                GradientPaint scanlinePaint = new GradientPaint(0, scanY - 30, new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 0), 0, scanY, new Color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), 100));
                g2.setPaint(scanlinePaint);
                g2.fillRect(0, scanY - 30, getWidth(), 30);
                g2.setColor(CYAN);
                g2.drawLine(0, scanY, getWidth(), scanY);
                
                g2.dispose();
            }
        };
        root.setOpaque(true);

        // Animate background gently
        new Timer(60, e -> { tick[0] = (tick[0] + 0.01f) % 1f; root.repaint(); }).start();

        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCards(), BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);

        frame.setContentPane(root);
        frame.setVisible(true);

        searchBtn.addActionListener(e -> fetchWeather());
        cityInput.addActionListener(e -> fetchWeather());
        clearBtn.addActionListener(e -> clearData());
    }

    // ── Header ────────────────────────────────────────────────────────────
    private JPanel buildHeader() {
        JPanel p = transparent(new BorderLayout(0, 16));
        p.setBorder(new EmptyBorder(30, 28, 18, 28));

        // Title
        JPanel titleRow = transparent(new BorderLayout());
        JLabel title = new JLabel("SYS.WEATHER_MONITOR") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                // Glitch effect based on tick
                if (Math.random() > 0.95) {
                    g2.translate((int)(Math.random() * 4 - 2), (int)(Math.random() * 2 - 1));
                    g2.setColor(RED);
                    g2.drawString(getText(), -1, g2.getFontMetrics().getAscent());
                    g2.setColor(CYAN);
                    g2.drawString(getText(), 1, g2.getFontMetrics().getAscent());
                }
                g2.setColor(CYAN);
                g2.setFont(getFont());
                g2.drawString(getText(), 0, g2.getFontMetrics().getAscent());
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(getFont());
                return new Dimension(fm.stringWidth(getText()) + 10, fm.getHeight() + 4);
            }
        };
        title.setFont(F_TITLE);

        JLabel sub = label("> Uplink established. Awaiting coordinates.", F_SMALL, TXT_LO);
        JPanel ts = transparent(new GridLayout(2, 1, 0, 3));
        ts.add(title); ts.add(sub);
        titleRow.add(ts, BorderLayout.WEST);

        // Decorative badge
        JLabel badge = label("SYS.ONLINE", new Font("Monospaced", Font.BOLD, 9), GREEN);
        badge.setOpaque(true); badge.setBackground(new Color(GREEN.getRed(), GREEN.getGreen(), GREEN.getBlue(), 20));
        badge.setBorder(new CompoundBorder(new GlowBorder(GREEN, 0), new EmptyBorder(3, 8, 3, 8)));
        titleRow.add(badge, BorderLayout.EAST);

        // Search row
        JPanel search = transparent(new BorderLayout(10, 0));
        cityInput = new JTextField();
        cityInput.setFont(F_INPUT);
        cityInput.setBackground(new Color(0x0B1622));
        cityInput.setForeground(TXT_HI);
        cityInput.setCaretColor(BLUE);
        cityInput.setBorder(new CompoundBorder(new GlowBorder(BORDER, 10), new EmptyBorder(12, 16, 12, 16)));
        placeholder(cityInput, "Enter city name...");

        searchBtn = new PillButton("Search", BLUE, new Color(0x60A5FA));
        searchBtn.setPreferredSize(new Dimension(110, 46));

        search.add(cityInput, BorderLayout.CENTER);
        search.add(searchBtn, BorderLayout.EAST);

        p.add(titleRow, BorderLayout.NORTH);
        p.add(search, BorderLayout.CENTER);
        return p;
    }

    // ── Cards ─────────────────────────────────────────────────────────────
    private JPanel buildCards() {
        JPanel p = transparent(new BorderLayout(0, 12));
        p.setBorder(new EmptyBorder(0, 28, 14, 28));

        // Hero card
        JPanel hero = buildHeroCard();

        // 3 metric cards
        JPanel row = transparent(new GridLayout(1, 3, 12, 0));
        row.setBorder(new EmptyBorder(12, 0, 0, 0));
        tempLbl = new JLabel("--"); humLbl = new JLabel("--"); windLbl = new JLabel("--");
        row.add(metricCard("TEMPERATURE", tempLbl, ORANGE, "°C"));
        row.add(metricCard("HUMIDITY", humLbl, CYAN, "%"));
        row.add(metricCard("WIND SPEED", windLbl, PURPLE, "m/s"));

        // Clear button
        JPanel bot = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        clearBtn = new PillButton("Clear", new Color(0x162338), BORDER);
        clearBtn.setForeground(TXT_MID);
        clearBtn.setPreferredSize(new Dimension(100, 34));
        clearBtn.setFont(new Font("Monospaced", Font.BOLD, 12));
        bot.add(clearBtn);

        p.add(hero, BorderLayout.NORTH);
        p.add(row, BorderLayout.CENTER);
        p.add(bot, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildHeroCard() {
        JPanel card = glassCard(new BorderLayout(18, 0), BLUE);
        card.setBorder(new CompoundBorder(new GlowBorder(new Color(0x1E3352), 18), new EmptyBorder(22, 24, 22, 24)));

        emojiLbl = new JLabel("🌍");
        emojiLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 52));
        emojiLbl.setPreferredSize(new Dimension(72, 72));

        JPanel info = transparent(new GridLayout(3, 1, 0, 4));
        JLabel tag = label("TARGET.COORDINATES", new Font("Monospaced", Font.BOLD, 10), TXT_LO);
        cityLbl = new JLabel("--"); cityLbl.setFont(F_CITY); cityLbl.setForeground(TXT_HI);
        condLbl = new JLabel("Search for a city to begin"); condLbl.setFont(F_COND); condLbl.setForeground(TXT_MID);
        info.add(tag); info.add(cityLbl); info.add(condLbl);

        card.add(emojiLbl, BorderLayout.WEST);
        card.add(info, BorderLayout.CENTER);
        return card;
    }

    private JPanel metricCard(String labelTxt, JLabel valLbl, Color accent, String unit) {
        JPanel card = glassCard(new BorderLayout(0, 8), accent);
        card.setBorder(new CompoundBorder(new GlowBorder(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 70), 16), new EmptyBorder(16, 16, 14, 16)));

        JLabel lbl = label(labelTxt, new Font("Monospaced", Font.BOLD, 10), new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 200));
        valLbl.setFont(F_BIG); valLbl.setForeground(TXT_HI);
        JLabel unitLbl = label(unit, F_SMALL, TXT_LO);

        JPanel bot = transparent(new BorderLayout());
        bot.add(valLbl, BorderLayout.WEST);
        bot.add(unitLbl, BorderLayout.SOUTH);

        card.add(lbl, BorderLayout.NORTH);
        card.add(bot, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(0x050C16));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setPaint(new GradientPaint(0, 0, BLUE, getWidth() / 2, 0, PURPLE));
                g2.fillRect(0, 0, getWidth(), 1);
                g2.dispose();
            }
        };
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(7, 28, 7, 28));

        statusLbl = label("> Awaiting command sequence...", F_SMALL, TXT_LO);
        JLabel clock = label("", F_SMALL, TXT_LO);
        new Timer(1000, e -> clock.setText("[ " + new SimpleDateFormat("HH:mm:ss").format(new Date()) + " ]")).start();
        clock.setText("[ " + new SimpleDateFormat("HH:mm:ss").format(new Date()) + " ]");

        bar.add(statusLbl, BorderLayout.WEST);
        bar.add(clock, BorderLayout.EAST);
        return bar;
    }

    // ── Business Logic ────────────────────────────────────────────────────
    @SuppressWarnings({"UseSpecificCatch", "CallToPrintStackTrace"})
    private void fetchWeather() {
        String city = cityText();
        if (city.isEmpty()) { setStatus("Please enter a city name.", RED); return; }

        searchBtn.setEnabled(false); searchBtn.setText("Searching...");
        cityLbl.setText(city); condLbl.setText("Fetching..."); emojiLbl.setText("🔄");
        tempLbl.setText("--"); humLbl.setText("--"); windLbl.setText("--");
        setStatus("Fetching weather for " + city + "...", TXT_MID);

        new Thread(() -> {
            try {
                URL url = URI.create("https://api.openweathermap.org/data/2.5/weather?q=" + city
                        + "&appid=4e70aaad02f9af43019d5dcb9e1f73bb&units=metric").toURL();
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setRequestMethod("GET"); c.setConnectTimeout(8000); c.setReadTimeout(8000);
                BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close(); c.disconnect();

                String desc  = extractStr(sb.toString(), "description");
                String name  = extractStr(sb.toString(), "name");
                double temp  = extractNum(sb.toString(), "temp");
                double hum   = extractNum(sb.toString(), "humidity");
                double wind  = extractNum(sb.toString(), "speed");
                desc = Character.toUpperCase(desc.charAt(0)) + desc.substring(1);
                String emoji = toEmoji(desc), fd = desc, fn = name, fe = emoji;
                double ft = temp, fh = hum, fs = wind;

                SwingUtilities.invokeLater(() -> {
                    cityLbl.setText(fn); condLbl.setText(fd); emojiLbl.setText(fe);
                    tempLbl.setText(String.format("%.1f", ft));
                    humLbl.setText(String.format("%.0f", fh));
                    windLbl.setText(String.format("%.1f", fs));
                    searchBtn.setEnabled(true); searchBtn.setText("Search");
                    setStatus("Updated at " + new SimpleDateFormat("HH:mm").format(new Date()), GREEN);
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    condLbl.setText("City not found"); emojiLbl.setText("❓"); cityLbl.setText("--");
                    searchBtn.setEnabled(true); searchBtn.setText("Search");
                    setStatus("Could not fetch data. Check the city name.", RED);
                });
                e.printStackTrace();
            }
        }).start();
    }

    private void clearData() {
        emojiLbl.setText("🌍"); cityLbl.setText("--"); condLbl.setText("Search for a city to begin");
        tempLbl.setText("--"); humLbl.setText("--"); windLbl.setText("--");
        placeholder(cityInput, "Enter city name...");
        setStatus("Cleared.", TXT_LO);
    }

    private void setStatus(String msg, Color c) { statusLbl.setText(msg); statusLbl.setForeground(c); }

    private String cityText() {
        String t = cityInput.getText().trim();
        return t.equals("Enter city name...") ? "" : t;
    }

    private String toEmoji(String cond) {
        String c = cond.toLowerCase();
        if (c.contains("clear") || c.contains("sunny")) return "☀";
        if (c.contains("thunder") || c.contains("storm")) return "⛈";
        if (c.contains("rain") || c.contains("drizzle")) return "🌧";
        if (c.contains("snow") || c.contains("blizzard")) return "❄";
        if (c.contains("mist") || c.contains("fog") || c.contains("haze")) return "🌫";
        if (c.contains("cloud") || c.contains("overcast")) return "☁";
        return "🌡";
    }

    private String extractStr(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        if (!m.find()) throw new IllegalStateException("Field not found: " + key);
        return m.group(1);
    }

    private double extractNum(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").matcher(json);
        if (!m.find()) throw new IllegalStateException("Field not found: " + key);
        return Double.parseDouble(m.group(1));
    }

    // ── UI Helpers ────────────────────────────────────────────────────────
    private static JPanel transparent(LayoutManager lm) { JPanel p = new JPanel(lm); p.setOpaque(false); return p; }

    private static JLabel label(String t, Font f, Color c) {
        JLabel l = new JLabel(t); l.setFont(f); l.setForeground(c); return l;
    }

    private static JPanel glassCard(LayoutManager lm, Color accent) {
        return new JPanel(lm) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(CARD.getRed(), CARD.getGreen(), CARD.getBlue(), 220));
                g2.fillRect(0, 0, getWidth(), getHeight());
                
                // Tech border
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 50));
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
                
                // HUD Corner brackets
                g2.setColor(accent);
                int len = 15;
                g2.setStroke(new BasicStroke(2f));
                // Top-left
                g2.drawLine(0, 0, len, 0); g2.drawLine(0, 0, 0, len);
                // Top-right
                g2.drawLine(getWidth()-1, 0, getWidth()-1-len, 0); g2.drawLine(getWidth()-1, 0, getWidth()-1, len);
                // Bottom-left
                g2.drawLine(0, getHeight()-1, len, getHeight()-1); g2.drawLine(0, getHeight()-1, 0, getHeight()-1-len);
                // Bottom-right
                g2.drawLine(getWidth()-1, getHeight()-1, getWidth()-1-len, getHeight()-1); g2.drawLine(getWidth()-1, getHeight()-1, getWidth()-1, getHeight()-1-len);
                
                g2.dispose();
            }
            @Override public boolean isOpaque() { return false; }
        };
    }

    private static void placeholder(JTextField f, String ph) {
        f.setForeground(TXT_LO); f.setText(ph);
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { if (f.getText().equals(ph)) { f.setText(""); f.setForeground(TXT_HI); } }
            public void focusLost(FocusEvent e)  { if (f.getText().isEmpty()) { f.setForeground(TXT_LO); f.setText(ph); } }
        });
    }

    // ── Inner: GlowBorder ─────────────────────────────────────────────────
    static class GlowBorder extends AbstractBorder {
        private final Color color; private final int radius;
        GlowBorder(Color c, int r) { color = c; radius = r; }
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 120));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRect(x, y, w - 1, h - 1);
            
            // Subtle glowing drop shadow around rect
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 30));
            g2.drawRect(x - 1, y - 1, w + 1, h + 1);
            g2.drawRect(x + 1, y + 1, w - 3, h - 3);
            
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(4, 4, 4, 4); }
        @Override public Insets getBorderInsets(Component c, Insets i) { i.set(4,4,4,4); return i; }
    }

    // ── Inner: PillButton ─────────────────────────────────────────────────
    static class PillButton extends JButton {
        private Color base, hover, cur;
        private float alpha = 0; private boolean over = false;
        PillButton(String text, Color base, Color hover) {
            super(text); this.base = base; this.hover = hover; this.cur = base;
            setContentAreaFilled(false); setFocusPainted(false); setBorderPainted(false);
            setForeground(Color.WHITE); setFont(new Font("Monospaced", Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 20, 8, 20));
            Timer t = new Timer(12, e -> {
                alpha = over ? Math.min(1f, alpha + 0.1f) : Math.max(0f, alpha - 0.1f);
                cur = blend(base, hover, alpha); repaint();
            });
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { over = true; t.start(); }
                public void mouseExited(MouseEvent e)  { over = false; t.start(); }
            });
        }
        private Color blend(Color a, Color b, float t) {
            return new Color(
                clamp((int)(a.getRed()   + t * (b.getRed()   - a.getRed()))),
                clamp((int)(a.getGreen() + t * (b.getGreen() - a.getGreen()))),
                clamp((int)(a.getBlue()  + t * (b.getBlue()  - a.getBlue())))
            );
        }
        private int clamp(int v) { return Math.max(0, Math.min(255, v)); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            g2.setColor(new Color(cur.getRed(), cur.getGreen(), cur.getBlue(), 80));
            g2.fillRect(0, 0, getWidth()-1, getHeight()-1);
            
            g2.setColor(cur);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRect(0, 0, getWidth()-1, getHeight()-1);
            
            // tiny corner accents
            g2.fillRect(0, 0, 4, 4);
            g2.fillRect(getWidth()-5, getHeight()-5, 4, 4);
            
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WeatherApp::new);
    }
}
