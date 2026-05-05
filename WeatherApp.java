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
    private static final Color BG_TOP    = new Color(0x07101E);
    private static final Color BG_BOT    = new Color(0x0D1B2A);
    private static final Color CARD      = new Color(0x0F1C2E);
    private static final Color CARD_HI   = new Color(0x162338);
    private static final Color BORDER    = new Color(0x1E3352);
    private static final Color BLUE      = new Color(0x3B82F6);
    private static final Color CYAN      = new Color(0x06B6D4);
    private static final Color PURPLE    = new Color(0x8B5CF6);
    private static final Color ORANGE    = new Color(0xF59E0B);
    private static final Color GREEN     = new Color(0x10B981);
    private static final Color RED       = new Color(0xEF4444);
    private static final Color TXT_HI    = new Color(0xF1F5F9);
    private static final Color TXT_MID   = new Color(0x94A3B8);
    private static final Color TXT_LO    = new Color(0x3D5270);

    // ── Fonts ─────────────────────────────────────────────────────────────
    private static final Font F_TITLE  = new Font("Segoe UI", Font.BOLD, 23);
    private static final Font F_CITY   = new Font("Segoe UI", Font.BOLD, 21);
    private static final Font F_COND   = new Font("Segoe UI", Font.PLAIN, 15);
    private static final Font F_BIG    = new Font("Segoe UI", Font.BOLD, 30);
    private static final Font F_MED    = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font F_SMALL  = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font F_INPUT  = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font F_BTN    = new Font("Segoe UI", Font.BOLD, 13);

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
                // Decorative glowing orbs
                paintOrb(g2, (int)(getWidth() * 0.75), (int)(getHeight() * 0.12), 180, BLUE, 18);
                paintOrb(g2, (int)(getWidth() * 0.15), (int)(getHeight() * 0.70), 140, PURPLE, 14);
                paintOrb(g2, (int)(getWidth() * 0.50), (int)(getHeight() * 0.45), 100, CYAN, 10);
                g2.dispose();
            }
            private void paintOrb(Graphics2D g2, int cx, int cy, int r, Color c, int a) {
                RadialGradientPaint rg = new RadialGradientPaint(cx, cy, r,
                    new float[]{0f, 1f}, new Color[]{new Color(c.getRed(), c.getGreen(), c.getBlue(), a), new Color(0, 0, 0, 0)});
                g2.setPaint(rg);
                g2.fillOval(cx - r, cy - r, r * 2, r * 2);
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
        JLabel title = new JLabel("Weather Monitor") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, BLUE, getWidth(), 0, CYAN));
                g2.setFont(getFont());
                g2.drawString(getText(), 0, g2.getFontMetrics().getAscent());
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(getFont());
                return new Dimension(fm.stringWidth(getText()) + 6, fm.getHeight() + 4);
            }
        };
        title.setFont(F_TITLE);

        JLabel sub = label("Real-time global conditions", F_SMALL, TXT_LO);
        JPanel ts = transparent(new GridLayout(2, 1, 0, 3));
        ts.add(title); ts.add(sub);
        titleRow.add(ts, BorderLayout.WEST);

        // Decorative badge
        JLabel badge = label("LIVE", new Font("Segoe UI", Font.BOLD, 9), GREEN);
        badge.setOpaque(true); badge.setBackground(new Color(GREEN.getRed(), GREEN.getGreen(), GREEN.getBlue(), 20));
        badge.setBorder(new CompoundBorder(new GlowBorder(GREEN, 8), new EmptyBorder(3, 8, 3, 8)));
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
        clearBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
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
        JLabel tag = label("CURRENT LOCATION", new Font("Segoe UI", Font.BOLD, 9), TXT_LO);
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

        JLabel lbl = label(labelTxt, new Font("Segoe UI", Font.BOLD, 9), new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 200));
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

        statusLbl = label("Enter a city to get started", F_SMALL, TXT_LO);
        JLabel clock = label("", F_SMALL, TXT_LO);
        new Timer(1000, e -> clock.setText(new SimpleDateFormat("HH:mm:ss").format(new Date()))).start();
        clock.setText(new SimpleDateFormat("HH:mm:ss").format(new Date()));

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
                g2.setColor(CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 18, 18));
                // Top shimmer
                g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 6), 0, getHeight() / 2, new Color(0, 0, 0, 0)));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() / 2, 18, 18));
                // Bottom accent glow
                g2.setPaint(new GradientPaint(0, getHeight() - 4, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 80), 0, getHeight(), new Color(0, 0, 0, 0)));
                g2.fillRect(0, getHeight() - 6, getWidth(), 6);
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
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color); g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, radius, radius));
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
            setForeground(Color.WHITE); setFont(new Font("Segoe UI", Font.BOLD, 13));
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
            g2.setColor(isEnabled() ? cur : cur.darker());
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
            // Top shine
            g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 30), 0, getHeight() / 2, new Color(0, 0, 0, 0)));
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() / 2, 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WeatherApp::new);
    }
}
