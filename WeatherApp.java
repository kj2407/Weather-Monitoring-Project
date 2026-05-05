import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WeatherApp {
    private JFrame frame;
    private JTextField cityInput;
    private JButton getWeatherButton, viewDataButton;
    private JPanel detailsPanel;
    private JLabel weatherLabel, temperatureLabel, humidityLabel, windSpeedLabel;
    public WeatherApp() {
        // Load and resize icons
        loadScaledIcon("weather_icon.png");
        loadScaledIcon("temperature_icon.png");
        loadScaledIcon("humidity_icon.png");
        loadScaledIcon("wind_speed_icon.png");

        // Main frame setup
        frame = new JFrame("Weather Monitoring App 🌙");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(450, 450);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(new Color(30, 30, 30)); // Dark background

        // Header panel
        JPanel headerPanel = new JPanel(new FlowLayout());
        headerPanel.setBackground(new Color(30, 30, 30));

        JLabel cityLabel = new JLabel("Enter City:");
        cityLabel.setForeground(Color.WHITE);

        cityInput = new JTextField(15);
        cityInput.setBackground(new Color(45, 45, 45));
        cityInput.setForeground(Color.WHITE);
        cityInput.setCaretColor(Color.WHITE);
        cityInput.setBorder(BorderFactory.createLineBorder(new Color(100, 100, 100)));

        getWeatherButton = new JButton("Get Weather");
        styleButton(getWeatherButton);

        viewDataButton = new JButton("Clear Data");
        styleButton(viewDataButton);

        headerPanel.add(cityLabel);
        headerPanel.add(cityInput);
        headerPanel.add(getWeatherButton);
        headerPanel.add(viewDataButton);

        // Weather details panel
        detailsPanel = new JPanel(new GridLayout(4, 1, 0, 8));
        detailsPanel.setBackground(new Color(40, 40, 40));
        detailsPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.DARK_GRAY), "Weather Info", 0, 0, null, Color.LIGHT_GRAY));

        weatherLabel = new JLabel("Weather:");
        weatherLabel.setIcon(loadScaledIcon("weather_icon.png"));
        temperatureLabel = new JLabel("Temperature:");
        temperatureLabel.setIcon(loadScaledIcon("temperature_icon.png"));
        humidityLabel = new JLabel("Humidity:");
        humidityLabel.setIcon(loadScaledIcon("humidity_icon.png"));
        windSpeedLabel = new JLabel("Wind Speed:");
        windSpeedLabel.setIcon(loadScaledIcon("wind_speed_icon.png"));

        for (JLabel label : new JLabel[]{weatherLabel, temperatureLabel, humidityLabel, windSpeedLabel}) {
            label.setForeground(Color.WHITE);
            label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            label.setIconTextGap(10);
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
            row.setBackground(new Color(40, 40, 40));
            row.add(label);
            detailsPanel.add(row);
        }

        frame.add(headerPanel, BorderLayout.NORTH);
        frame.add(detailsPanel, BorderLayout.CENTER);

        getWeatherButton.addActionListener(e -> fetchWeatherData());
        viewDataButton.addActionListener(e -> clearWeatherData());

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private ImageIcon loadScaledIcon(String iconPath) {
        java.io.File iconFile = new java.io.File(iconPath);
        if (!iconFile.exists()) {
            return null;
        }
        Image img = new ImageIcon(iconPath).getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH);
        return new ImageIcon(img);
    }

    private void styleButton(JButton button) {
        button.setBackground(new Color(70, 130, 180)); // Steel blue
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
    }

    @SuppressWarnings({"UseSpecificCatch", "CallToPrintStackTrace"})
    private void fetchWeatherData() {
        String city = cityInput.getText().trim();
        if (city.isEmpty()) {
            weatherLabel.setText("Please enter a city name.");
            weatherLabel.setForeground(Color.PINK);
            return;
        }

        String apiKey = "4e70aaad02f9af43019d5dcb9e1f73bb";
        String urlString = "https://api.openweathermap.org/data/2.5/weather?q=" + city + "&appid=" + apiKey + "&units=metric";

        getWeatherButton.setEnabled(false);
        weatherLabel.setText("Loading...");
        weatherLabel.setForeground(Color.LIGHT_GRAY);
        temperatureLabel.setText("");
        humidityLabel.setText("");
        windSpeedLabel.setText("");

        new Thread(() -> {
            try {
                URL url = URI.create(urlString).toURL();
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder content = new StringBuilder();
                String inputLine;
                while ((inputLine = in.readLine()) != null) {
                    content.append(inputLine);
                }
                in.close();
                conn.disconnect();

                String weather = extractStringField(content.toString(), "description");
                double temperature = extractNumberField(content.toString(), "temp");
                double humidity = extractNumberField(content.toString(), "humidity");
                double windSpeed = extractNumberField(content.toString(), "speed");

                SwingUtilities.invokeLater(() -> {
                    weatherLabel.setText("Weather: " + weather);
                    weatherLabel.setForeground(Color.WHITE);
                    temperatureLabel.setText("Temperature: " + String.format("%.1f°C", temperature));
                    humidityLabel.setText("Humidity: " + String.format("%.1f%%", humidity));
                    windSpeedLabel.setText("Wind Speed: " + String.format("%.1fm/s", windSpeed));
                    getWeatherButton.setEnabled(true);
                });

            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    weatherLabel.setText("Error fetching data. Try another city.");
                    weatherLabel.setForeground(Color.PINK);
                    getWeatherButton.setEnabled(true);
                });
                e.printStackTrace();
            }
        }).start();
    }

    private String extractStringField(String json, String fieldName) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("Field not found: " + fieldName);
        }
        return matcher.group(1);
    }

    private double extractNumberField(String json, String fieldName) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("Field not found: " + fieldName);
        }
        return Double.parseDouble(matcher.group(1));
    }

    private void clearWeatherData() {
        weatherLabel.setText("Weather:");
        temperatureLabel.setText("Temperature:");
        humidityLabel.setText("Humidity:");
        windSpeedLabel.setText("Wind Speed:");
        weatherLabel.setForeground(Color.WHITE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(WeatherApp::new);
    }
}
