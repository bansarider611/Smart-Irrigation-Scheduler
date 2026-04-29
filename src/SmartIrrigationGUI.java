import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.RotateTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SmartIrrigationGUI extends Application {

    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("hh:mm:ss a | MMM d, yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a");

    private final Controller controller = new Controller();
    private MonitorThread thread;

    private Label clockLabel;
    private Label systemStateLabel;
    private Label moistureValueLabel;
    private Label moistureTagLabel;
    private Label temperatureValueLabel;
    private Label temperatureTagLabel;
    private Label weatherValueLabel;
    private Label weatherTagLabel;
    private Label pumpValueLabel;
    private Label pumpTagLabel;
    private Label statusHeadlineLabel;
    private Label suggestionLabel;
    private Label thresholdLabel;
    private Label lastUpdateLabel;
    private Label autoModeDetailLabel;
    private Label sensorStatusValueLabel;
    private Label pumpStatusValueLabel;
    private Label schedulerStatusValueLabel;
    private Label autoModeStatusValueLabel;
    private Label moistureGaugeValueLabel;
    private Arc moistureArc;
    private ScrollPane dashboardScrollPane;
    private VBox mainContent;
    private VBox rightPanel;
    private HBox statsRow;
    private HBox analyticsRow;
    private StackPane overviewCard;
    private StackPane gaugeCard;
    private StackPane chartCard;
    private StackPane logsCard;
    private StackPane quickScheduleCard;
    private StackPane manualControlCard;
    private StackPane systemStatusCard;
    private StackPane settingsCard;
    private StackPane helpCard;
    private Button dashboardNavButton;
    private Button schedulerNavButton;
    private Button logsNavButton;
    private Button settingsNavButton;
    private Button analyticsNavButton;
    private Button helpNavButton;
    private final List<ScheduleItem> scheduleItems = new ArrayList<>();
    private int customScheduleCount = 1;
    private Label wateredMetricLabel;
    private Label durationMetricLabel;
    private Label savedMetricLabel;
    private Label settingsStatusLabel;
    private Label helpStatusLabel;
    private Label weatherApiStatusLabel;

    private TextField moistureInput;
    private TextField temperatureInput;
    private TextField latitudeInput;
    private TextField longitudeInput;
    private ComboBox<String> rainInput;
    private TextField thresholdInput;
    private ComboBox<String> defaultRainInput;
    private Button startButton;
    private Button stopButton;
    private CheckBox autoModeToggle;
    private double irrigationThreshold = 30;
    private SensorData latestData = new SensorData(34, 28.6, false);

    private final ObservableList<LogEntry> logEntries = FXCollections.observableArrayList();
    private final XYChart.Series<String, Number> moistureSeries = new XYChart.Series<>();
    private TableView<LogEntry> logsTable;
    private final List<StackPane> statCards = new ArrayList<>();
    private final Set<String> executedScheduleKeys = new HashSet<>();

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");

        HBox header = buildHeader();
        VBox sidebar = buildSidebar();
        mainContent = buildMainContent();
        rightPanel = buildRightPanel();

        HBox body = new HBox(18, sidebar, mainContent, rightPanel);
        body.setPadding(new Insets(14, 18, 18, 18));
        HBox.setHgrow(mainContent, Priority.ALWAYS);
        body.getStyleClass().add("dashboard-body");

        dashboardScrollPane = new ScrollPane(body);
        dashboardScrollPane.setFitToWidth(true);
        dashboardScrollPane.setFitToHeight(true);
        dashboardScrollPane.setPannable(true);
        dashboardScrollPane.getStyleClass().add("dashboard-scroll");

        root.setTop(header);
        root.setCenter(dashboardScrollPane);

        Scene scene = new Scene(root, 1280, 820);
        File stylesheet = new File("resources/dashboard.css");
        if (stylesheet.exists()) {
            scene.getStylesheets().add(stylesheet.toURI().toString());
        }

        stage.setTitle("Smart Irrigation Scheduler");
        stage.setScene(scene);
        stage.setMinWidth(1024);
        stage.setMinHeight(700);
        stage.setMaximized(true);
        stage.show();

        DatabaseManager.initialize();
        seedDashboard();
        startClock();
        startScheduleWatcher();
        updateScheduleStatus();
        applyResponsiveLayout(stage.getWidth(), stage.getHeight());
        showSection("dashboard");

        stage.widthProperty().addListener((obs, oldValue, newValue) -> applyResponsiveLayout(stage.getWidth(), stage.getHeight()));
        stage.heightProperty().addListener((obs, oldValue, newValue) -> applyResponsiveLayout(stage.getWidth(), stage.getHeight()));

        stage.setOnCloseRequest(event -> stopMonitoring());
    }

    private HBox buildHeader() {
        Label logo = new Label("\uD83C\uDF3F");
        logo.getStyleClass().add("title-logo");

        Label title = new Label("Smart Irrigation Scheduler");
        title.getStyleClass().add("app-title");

        HBox titleBox = new HBox(12, logo, title);
        titleBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        systemStateLabel = new Label("System Offline");
        systemStateLabel.getStyleClass().addAll("pill", "status-pill");

        clockLabel = new Label("--:--:--");
        clockLabel.getStyleClass().add("pill");

        HBox header = new HBox(14, titleBox, spacer, systemStateLabel, clockLabel);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 22, 6, 22));
        return header;
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox(18);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);

        Label brand = new Label("Irrigation Hub");
        brand.getStyleClass().add("sidebar-brand");

        dashboardNavButton = navButton("\u2302  Dashboard", true);
        schedulerNavButton = navButton("\u23F2  Scheduler", false);
        logsNavButton = navButton("\u2630  Logs", false);
        settingsNavButton = navButton("\u2699  Settings", false);
        analyticsNavButton = navButton("\uD83D\uDCCA  Analytics", false);
        helpNavButton = navButton("\u003F  Help", false);

        dashboardNavButton.setOnAction(event -> {
            activateNav(dashboardNavButton);
            showSection("dashboard");
            statusHeadlineLabel.setText("Dashboard ready");
            suggestionLabel.setText("Core system health, live readings, and recent decisions are gathered here.");
        });
        schedulerNavButton.setOnAction(event -> {
            activateNav(schedulerNavButton);
            showSection("scheduler");
            statusHeadlineLabel.setText("Scheduler ready");
            suggestionLabel.setText("Enable scheduled runs or add a custom slot to keep irrigation prepared.");
        });
        logsNavButton.setOnAction(event -> {
            activateNav(logsNavButton);
            showSection("logs");
            statusHeadlineLabel.setText("Log history ready");
            suggestionLabel.setText("The log table tracks sensor checks, irrigation decisions, and schedule actions.");
        });
        analyticsNavButton.setOnAction(event -> {
            activateNav(analyticsNavButton);
            showSection("analytics");
            statusHeadlineLabel.setText("Analytics ready");
            suggestionLabel.setText("Use the gauge and trend chart to watch moisture changes over time.");
        });
        settingsNavButton.setOnAction(event -> {
            activateNav(settingsNavButton);
            showSection("settings");
            statusHeadlineLabel.setText("Settings ready");
            suggestionLabel.setText("Adjust the threshold, default rain state, and automation behavior from this panel.");
        });
        helpNavButton.setOnAction(event -> {
            activateNav(helpNavButton);
            showSection("help");
            statusHeadlineLabel.setText("Guidance ready");
            suggestionLabel.setText("Enter moisture from 0 to 100, temperature from -20 C to 60 C, then press Start Irrigation.");
        });

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        StackPane plantArt = buildSidebarPlantArt();

        Label footer = new Label("Water smart. Grow steady.");
        footer.getStyleClass().add("sidebar-footer");
        footer.setWrapText(true);

        sidebar.getChildren().addAll(
            brand,
            dashboardNavButton,
            schedulerNavButton,
            logsNavButton,
            settingsNavButton,
            analyticsNavButton,
            helpNavButton,
            spacer,
            plantArt,
            footer
        );
        return sidebar;
    }

    private VBox buildMainContent() {
        VBox mainContent = new VBox(16);
        mainContent.setPrefWidth(860);
        mainContent.setFillWidth(true);

        moistureValueLabel = valueLabel("34%");
        temperatureValueLabel = valueLabel("28.6 C");
        weatherValueLabel = valueLabel("Sunny");
        pumpValueLabel = valueLabel("OFF");
        moistureTagLabel = tagLabel("Dry");
        temperatureTagLabel = tagLabel("Normal");
        weatherTagLabel = tagLabel("No Rain");
        pumpTagLabel = tagLabel("Idle");

        statsRow = new HBox(14);
        statsRow.setFillHeight(true);
        StackPane moistureCard = buildStatCard("\uD83D\uDCA7", "Soil Moisture", moistureValueLabel, moistureTagLabel, "stat-icon-blue");
        StackPane temperatureCard = buildStatCard("\uD83C\uDF21", "Temperature", temperatureValueLabel, temperatureTagLabel, "stat-icon-orange");
        StackPane weatherCard = buildStatCard("\u2601", "Weather", weatherValueLabel, weatherTagLabel, "stat-icon-sky");
        StackPane pumpCard = buildStatCard("\u26A1", "Pump Status", pumpValueLabel, pumpTagLabel, "stat-icon-gold");
        statCards.clear();
        statCards.add(moistureCard);
        statCards.add(temperatureCard);
        statCards.add(weatherCard);
        statCards.add(pumpCard);
        statsRow.getChildren().addAll(moistureCard, temperatureCard, weatherCard, pumpCard);

        overviewCard = buildOverviewCard();
        gaugeCard = buildGaugeCard();
        chartCard = buildChartCard();
        analyticsRow = new HBox(14);
        analyticsRow.setFillHeight(true);
        analyticsRow.getChildren().addAll(gaugeCard, chartCard);

        logsCard = buildLogsCard();
        settingsCard = buildSettingsCard();
        helpCard = buildHelpCard();
        VBox.setVgrow(logsCard, Priority.ALWAYS);

        mainContent.getChildren().addAll(statsRow, analyticsRow, logsCard, overviewCard, settingsCard, helpCard);
        return mainContent;
    }

    private VBox buildRightPanel() {
        quickScheduleCard = buildQuickScheduleCard();
        manualControlCard = buildManualControlCard();
        systemStatusCard = buildSystemStatusCard();
        VBox rightPanel = new VBox(14, manualControlCard, quickScheduleCard, systemStatusCard);
        rightPanel.setPrefWidth(340);
        rightPanel.setFillWidth(true);
        return rightPanel;
    }

    private StackPane buildStatCard(String icon, String title, Label valueLabel, Label tagLabel, String iconStyle) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().addAll("stat-icon", iconStyle);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("card-title");

        valueLabel.getStyleClass().add("stat-value");
        tagLabel.getStyleClass().addAll("tag-label", "tag-neutral");

        HBox topRow = new HBox(14, iconLabel, titleLabel);
        topRow.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12, topRow, valueLabel, tagLabel);
        content.setAlignment(Pos.TOP_LEFT);

        StackPane card = wrapCard(content);
        card.getStyleClass().add("stat-card");
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private StackPane buildGaugeCard() {
        Label title = new Label("Real-Time Moisture");
        title.getStyleClass().add("section-title");

        Arc baseArc = new Arc(0, 0, 120, 120, 180, 180);
        baseArc.setType(ArcType.OPEN);
        baseArc.setStroke(Color.web("#D8DFEA"));
        baseArc.setStrokeWidth(24);
        baseArc.setFill(Color.TRANSPARENT);
        baseArc.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);

        moistureArc = new Arc(0, 0, 120, 120, 180, 0);
        moistureArc.setType(ArcType.OPEN);
        moistureArc.setStroke(Color.web("#24B26B"));
        moistureArc.setStrokeWidth(24);
        moistureArc.setFill(Color.TRANSPARENT);
        moistureArc.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);

        moistureGaugeValueLabel = new Label("34%");
        moistureGaugeValueLabel.getStyleClass().add("gauge-value");

        Label moistureGaugeCaption = new Label("Soil Moisture");
        moistureGaugeCaption.getStyleClass().add("gauge-caption");

        StackPane gauge = new StackPane(
            baseArc,
            moistureArc,
            new VBox(4, moistureGaugeValueLabel, moistureGaugeCaption)
        );
        gauge.setMinHeight(205);
        gauge.setPrefHeight(205);

        thresholdLabel = metricPill("Threshold", "40%");
        lastUpdateLabel = metricPill("Last Update", "--");

        HBox footer = new HBox(14, metricCard(thresholdLabel), metricCard(lastUpdateLabel));

        VBox content = new VBox(14, title, gauge, footer);
        StackPane card = wrapCard(content);
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private StackPane buildOverviewCard() {
        Label title = new Label("Operations Snapshot");
        title.getStyleClass().add("section-title");

        statusHeadlineLabel = new Label("Waiting for controller updates");
        statusHeadlineLabel.getStyleClass().add("overview-headline");

        suggestionLabel = new Label("Use the control panel to begin live monitoring and irrigation checks.");
        suggestionLabel.getStyleClass().add("overview-subtext");
        suggestionLabel.setWrapText(true);

        VBox content = new VBox(8, title, statusHeadlineLabel, suggestionLabel);
        StackPane card = wrapCard(content);
        return card;
    }

    private StackPane buildChartCard() {
        Label title = new Label("Today's Activity");
        title.getStyleClass().add("section-title");

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        xAxis.setTickLabelRotation(0);
        xAxis.setAnimated(false);
        yAxis.setAnimated(false);

        LineChart<String, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setLegendVisible(false);
        chart.setCreateSymbols(true);
        chart.setAnimated(false);
        chart.setMinHeight(205);
        chart.setPrefHeight(205);
        chart.getData().add(moistureSeries);
        chart.getStyleClass().add("activity-chart");

        wateredMetricLabel = metricPill("Watered", "0 times");
        durationMetricLabel = metricPill("Duration", "0 min");
        savedMetricLabel = metricPill("Saved", "0 L");

        VBox wateredCard = metricCard(wateredMetricLabel);
        VBox durationCard = metricCard(durationMetricLabel);
        VBox savedCard = metricCard(savedMetricLabel);

        Button resetTrendButton = new Button("Reset Trend");
        resetTrendButton.getStyleClass().add("secondary-action");
        resetTrendButton.setOnAction(event -> resetTrend());

        Button seedTrendButton = new Button("Seed Demo Data");
        seedTrendButton.getStyleClass().add("secondary-action");
        seedTrendButton.setOnAction(event -> seedTrendData());

        HBox metrics = new HBox(14, wateredCard, durationCard, savedCard);
        metrics.setAlignment(Pos.CENTER_LEFT);

        HBox actions = new HBox(10, resetTrendButton, seedTrendButton);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(14, title, chart, metrics, actions);
        StackPane card = wrapCard(content);
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private StackPane buildLogsCard() {
        Label title = new Label("Irrigation Logs");
        title.getStyleClass().add("section-title");

        logsTable = new TableView<>(logEntries);
        logsTable.getStyleClass().add("log-table");
        logsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        logsTable.setFixedCellSize(36);
        logsTable.setPrefHeight(182);
        logsTable.setMaxHeight(182);

        TableColumn<LogEntry, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().time()));

        TableColumn<LogEntry, String> actionCol = new TableColumn<>("Duration");
        actionCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().action()));

        TableColumn<LogEntry, String> moistureCol = new TableColumn<>("Moisture Before");
        moistureCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().moisture()));

        TableColumn<LogEntry, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().status()));

        TableColumn<LogEntry, String> modeCol = new TableColumn<>("Mode");
        modeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().mode()));

        logsTable.getColumns().add(timeCol);
        logsTable.getColumns().add(actionCol);
        logsTable.getColumns().add(moistureCol);
        logsTable.getColumns().add(statusCol);
        logsTable.getColumns().add(modeCol);

        Button snapshotButton = new Button("View All");
        snapshotButton.getStyleClass().add("secondary-action");
        snapshotButton.setOnAction(event -> captureSnapshot());

        HBox actions = new HBox(10, snapshotButton);
        actions.setAlignment(Pos.CENTER_RIGHT);
        VBox content = new VBox(12, title, actions, logsTable);
        StackPane card = wrapCard(content);
        return card;
    }

    private StackPane buildManualControlCard() {
        Label title = new Label("Manual Control");
        title.getStyleClass().add("section-title");

        startButton = new Button("\u25B6  Start Irrigation");
        startButton.getStyleClass().addAll("action-button", "start-button");
        startButton.setMaxWidth(Double.MAX_VALUE);
        startButton.setOnAction(event -> startMonitoring());

        stopButton = new Button("\u25A0  Stop Irrigation");
        stopButton.getStyleClass().addAll("action-button", "stop-button");
        stopButton.setMaxWidth(Double.MAX_VALUE);
        stopButton.setDisable(true);
        stopButton.setOnAction(event -> stopMonitoring());

        autoModeToggle = new CheckBox("Auto Mode");
        autoModeToggle.setSelected(true);
        autoModeToggle.getStyleClass().add("auto-toggle");
        autoModeDetailLabel = new Label("Automatic decisions are currently enabled.");
        autoModeDetailLabel.getStyleClass().add("muted-text");
        autoModeToggle.selectedProperty().addListener((obs, oldValue, newValue) -> {
            autoModeDetailLabel.setText(newValue ? "Automatic decisions are currently enabled." : "Manual dashboard control is active.");
            autoModeStatusValueLabel.setText(newValue ? "ON" : "OFF");
        });

        VBox autoBox = new VBox(4, autoModeToggle, autoModeDetailLabel);
        autoBox.getStyleClass().add("mini-card");

        VBox content = new VBox(14, title, startButton, stopButton, autoBox);
        StackPane card = wrapCard(content);
        return card;
    }

    private StackPane buildQuickScheduleCard() {
        Label title = new Label("Quick Schedule");
        title.getStyleClass().add("section-title");

        VBox morning = scheduleRow("Morning", "06:00 AM", true);
        VBox evening = scheduleRow("Evening", "06:00 PM", true);
        VBox custom = scheduleRow("Custom", "08:30 PM", false);

        Button addSchedule = new Button("+ Add Schedule");
        addSchedule.getStyleClass().addAll("action-button", "secondary-button");
        addSchedule.setMaxWidth(Double.MAX_VALUE);
        addSchedule.setOnAction(event -> addCustomSchedule());

        VBox content = new VBox(12, title, morning, evening, custom, addSchedule);
        StackPane card = wrapCard(content);
        return card;
    }

    private StackPane buildSystemStatusCard() {
        Label title = new Label("System Status");
        title.getStyleClass().add("section-title");

        sensorStatusValueLabel = statusRow("Sensor Connected", "OK");
        pumpStatusValueLabel = statusRow("Pump Connected", "OK");
        schedulerStatusValueLabel = statusRow("Scheduler Active", "IDLE");
        autoModeStatusValueLabel = statusRow("Auto Mode", "ON");

        VBox content = new VBox(14, title,
            statusItem("Sensor Connected", sensorStatusValueLabel),
            statusItem("Pump Connected", pumpStatusValueLabel),
            statusItem("Scheduler Active", schedulerStatusValueLabel),
            statusItem("Auto Mode", autoModeStatusValueLabel)
        );
        StackPane card = wrapCard(content);
        return card;
    }

    private StackPane buildSidebarPlantArt() {
        AnchorPane art = new AnchorPane();
        art.getStyleClass().add("sidebar-art");
        art.setPrefSize(170, 220);
        art.setMinSize(170, 220);

        Ellipse glow = new Ellipse(86, 34);
        glow.setFill(Color.web("#A9E9CB", 0.55));
        glow.setLayoutX(86);
        glow.setLayoutY(185);

        Ellipse soil = new Ellipse(84, 18);
        soil.setFill(Color.web("#3E3A2B"));
        soil.setLayoutX(86);
        soil.setLayoutY(188);

        Rectangle stem = new Rectangle(7, 110);
        stem.setArcWidth(8);
        stem.setArcHeight(8);
        stem.setFill(Color.web("#318B57"));
        stem.setLayoutX(82);
        stem.setLayoutY(82);

        Ellipse leaf1 = leaf(58, 140, -34, "#5BC46B");
        Ellipse leaf2 = leaf(112, 138, 28, "#63D17A");
        Ellipse leaf3 = leaf(52, 104, -22, "#47AE5F");
        Ellipse leaf4 = leaf(116, 102, 35, "#5AC66E");
        Ellipse leaf5 = leaf(70, 72, -14, "#78DB8A");
        Ellipse leaf6 = leaf(104, 72, 18, "#8BE39C");

        Circle drop = new Circle(18, Color.web("#88D9F8", 0.92));
        drop.setLayoutX(126);
        drop.setLayoutY(42);

        animateLeaf(leaf1, -4, 4, 0);
        animateLeaf(leaf2, -5, 5, 200);
        animateLeaf(leaf3, -3, 3, 420);
        animateLeaf(leaf4, -4, 4, 620);
        animateLeaf(leaf5, -2, 2, 820);
        animateLeaf(leaf6, -2, 2, 1020);
        animateWaterOrb(drop);

        art.getChildren().addAll(glow, soil, stem, leaf1, leaf2, leaf3, leaf4, leaf5, leaf6, drop);
        return new StackPane(art);
    }

    private Ellipse leaf(double x, double y, double rotate, String color) {
        Ellipse leaf = new Ellipse(22, 46);
        leaf.setFill(Color.web(color));
        leaf.setRotate(rotate);
        leaf.setLayoutX(x);
        leaf.setLayoutY(y);
        return leaf;
    }

    private void animateLeaf(Ellipse leaf, double fromAngle, double toAngle, int delayMillis) {
        RotateTransition sway = new RotateTransition(Duration.seconds(3.2), leaf);
        sway.setFromAngle(leaf.getRotate() + fromAngle);
        sway.setToAngle(leaf.getRotate() + toAngle);
        sway.setAutoReverse(true);
        sway.setCycleCount(Animation.INDEFINITE);
        sway.setDelay(Duration.millis(delayMillis));
        sway.setInterpolator(Interpolator.EASE_BOTH);
        sway.play();
    }

    private void animateWaterOrb(Circle drop) {
        TranslateTransition floatAnim = new TranslateTransition(Duration.seconds(2.6), drop);
        floatAnim.setFromY(0);
        floatAnim.setToY(12);
        floatAnim.setAutoReverse(true);
        floatAnim.setCycleCount(Animation.INDEFINITE);
        floatAnim.setInterpolator(Interpolator.EASE_BOTH);
        floatAnim.play();

        FadeTransition fade = new FadeTransition(Duration.seconds(2.6), drop);
        fade.setFromValue(0.55);
        fade.setToValue(0.95);
        fade.setAutoReverse(true);
        fade.setCycleCount(Animation.INDEFINITE);
        fade.play();
    }

    private StackPane buildSettingsCard() {
        Label title = new Label("Settings");
        title.getStyleClass().add("section-title");

        moistureInput = styledField("Moisture %", "34");
        temperatureInput = styledField("Temperature C", "28.6");
        latitudeInput = styledField("Latitude", "23.0225");
        longitudeInput = styledField("Longitude", "72.5714");
        rainInput = new ComboBox<>();
        rainInput.getItems().addAll("false", "true");
        rainInput.setValue("false");
        rainInput.getStyleClass().add("modern-combo");
        rainInput.setMaxWidth(Double.MAX_VALUE);

        thresholdInput = styledField("Threshold %", String.format("%.0f", irrigationThreshold));
        defaultRainInput = new ComboBox<>();
        defaultRainInput.getItems().addAll("false", "true");
        defaultRainInput.setValue("false");
        defaultRainInput.getStyleClass().add("modern-combo");
        defaultRainInput.setMaxWidth(Double.MAX_VALUE);

        settingsStatusLabel = new Label("Save changes here to update the irrigation threshold and default forecast.");
        settingsStatusLabel.getStyleClass().add("overview-subtext");
        settingsStatusLabel.setWrapText(true);

        weatherApiStatusLabel = new Label("Live weather uses Open-Meteo with the latitude and longitude above.");
        weatherApiStatusLabel.getStyleClass().add("overview-subtext");
        weatherApiStatusLabel.setWrapText(true);

        Button fetchWeatherButton = new Button("Fetch Live Weather");
        fetchWeatherButton.getStyleClass().addAll("action-button", "secondary-button");
        fetchWeatherButton.setOnAction(event -> fetchLiveWeather(fetchWeatherButton));

        Button saveButton = new Button("Save Settings");
        saveButton.getStyleClass().addAll("action-button", "secondary-button");
        saveButton.setOnAction(event -> saveSettings());

        Button resetButton = new Button("Reset Defaults");
        resetButton.getStyleClass().add("secondary-action");
        resetButton.setOnAction(event -> resetSettings());

        VBox content = new VBox(
            14,
            title,
            fieldGroup("Initial Moisture", moistureInput),
            fieldGroup("Initial Temperature", temperatureInput),
            fieldGroup("Weather Latitude", latitudeInput),
            fieldGroup("Weather Longitude", longitudeInput),
            fieldGroup("Rain Expected", rainInput),
            new HBox(10, fetchWeatherButton),
            weatherApiStatusLabel,
            fieldGroup("Irrigation Threshold", thresholdInput),
            fieldGroup("Default Rain Expected", defaultRainInput),
            new HBox(10, saveButton, resetButton),
            settingsStatusLabel
        );
        StackPane card = wrapCard(content);
        card.setVisible(false);
        card.setManaged(false);
        return card;
    }

    private StackPane buildHelpCard() {
        Label title = new Label("Help");
        title.getStyleClass().add("section-title");

        helpStatusLabel = new Label("Use Dashboard to monitor live data, Scheduler to queue runs, Logs to inspect history, and Settings to tune the controller.");
        helpStatusLabel.getStyleClass().add("overview-subtext");
        helpStatusLabel.setWrapText(true);

        Button demoButton = new Button("Load Demo Values");
        demoButton.getStyleClass().add("secondary-action");
        demoButton.setOnAction(event -> {
            moistureInput.setText("26");
            temperatureInput.setText("33");
            rainInput.setValue("false");
            showSection("dashboard");
            activateNav(dashboardNavButton);
        });

        VBox content = new VBox(
            14,
            title,
            new Label("1. Enter moisture, temperature, and rain values."),
            new Label("2. Press Start Irrigation to begin monitoring."),
            new Label("3. Use schedules to queue repeated watering."),
            new Label("4. Save settings to update the controller threshold and forecast defaults."),
            helpStatusLabel,
            demoButton
        );
        for (javafx.scene.Node node : content.getChildren()) {
            if (node instanceof Label label && label != title) {
                label.getStyleClass().add("muted-text");
                label.setWrapText(true);
            }
        }

        StackPane card = wrapCard(content);
        card.setVisible(false);
        card.setManaged(false);
        return card;
    }

    private void seedDashboard() {
        controller.setThreshold(irrigationThreshold);
        SensorData initialData = new SensorData(34, 28.6, false);
        seedTrendData();
        updateDashboard(initialData, controller.getDecision(initialData));
        logEntries.addAll(
            new LogEntry("10:15 AM", "10 min", "34%", "Completed", "Auto"),
            new LogEntry("08:00 AM", "10 min", "41%", "Completed", "Scheduled"),
            new LogEntry("Yesterday", "10 min", "38%", "Completed", "Auto")
        );
        refreshMetrics();
    }

    private void startClock() {
        clockLabel.setText(LocalDateTime.now().format(CLOCK_FORMAT));
        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(1), event ->
            clockLabel.setText(LocalDateTime.now().format(CLOCK_FORMAT))
        ));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    private void startScheduleWatcher() {
        Timeline scheduleWatcher = new Timeline(new KeyFrame(Duration.seconds(15), event -> {
            String now = LocalDateTime.now().format(TIME_FORMAT);
            String today = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE);

            for (ScheduleItem item : scheduleItems) {
                String runKey = today + "|" + item.title() + "|" + item.time();
                if (item.toggle().isSelected() && item.time().equals(now) && executedScheduleKeys.add(runKey)) {
                    executeScheduledItem(item);
                }
            }
        }));
        scheduleWatcher.setCycleCount(Timeline.INDEFINITE);
        scheduleWatcher.play();
    }

    private void executeScheduledItem(ScheduleItem item) {
        SensorData snapshot = latestDataSnapshot();
        String result = controller.getDecision(snapshot);
        updateDashboard(snapshot, result);
        appendSystemLog("Scheduled Run", "Executed " + item.time(), item.title());
        statusHeadlineLabel.setText(item.title() + " schedule executed");
        suggestionLabel.setText("The scheduler matched " + item.time() + " and ran the irrigation decision automatically.");
        schedulerStatusValueLabel.setText("ACTIVE");
        DataLogger.log("Scheduled " + item.title() + " at " + item.time() + " -> " + result);
    }

    private void startMonitoring() {
        if (thread != null && thread.isAlive()) {
            return;
        }

        try {
            double moisture = Double.parseDouble(moistureInput.getText().trim());
            double temperature = Double.parseDouble(temperatureInput.getText().trim());
            boolean rainExpected = Boolean.parseBoolean(rainInput.getValue());

            validateInput(moisture, temperature);

            SensorData initialData = new SensorData(moisture, temperature, rainExpected);
            thread = new MonitorThread(initialData, controller, new MonitorThread.MonitorListener() {
                @Override
                public void onUpdate(SensorData data, String result) {
                    Platform.runLater(() -> updateDashboard(data, result));
                }

                @Override
                public void onStop() {
                    Platform.runLater(() -> {
                        startButton.setDisable(false);
                        stopButton.setDisable(true);
                        systemStateLabel.setText("System Offline");
                        schedulerStatusValueLabel.setText("IDLE");
                        pumpTagLabel.setText("Idle");
                        thread = null;
                    });
                }
            });

            startButton.setDisable(true);
            stopButton.setDisable(false);
            systemStateLabel.setText("System Online");
            schedulerStatusValueLabel.setText(autoModeToggle.isSelected() ? "ACTIVE" : "MANUAL");
            suggestionLabel.setText("Monitoring started with the values from the control panel.");
            thread.start();
        } catch (NumberFormatException ex) {
            showValidationState("Enter numeric values for moisture and temperature.");
        } catch (IllegalArgumentException ex) {
            showValidationState(ex.getMessage());
        }
    }

    private void stopMonitoring() {
        if (thread != null) {
            thread.stopThread();
            statusHeadlineLabel.setText("Stopped");
            suggestionLabel.setText("Monitoring paused from dashboard controls.");
        }
    }

    private void validateInput(double moisture, double temperature) {
        if (moisture < 0 || moisture > 100) {
            throw new IllegalArgumentException("Soil moisture must be between 0 and 100.");
        }
        if (temperature < -20 || temperature > 60) {
            throw new IllegalArgumentException("Temperature must be between -20 C and 60 C.");
        }
    }

    private void showValidationState(String message) {
        suggestionLabel.setText(message);
        suggestionLabel.getStyleClass().remove("warning-text");
        suggestionLabel.getStyleClass().add("warning-text");
    }

    private void updateDashboard(SensorData data, String result) {
        latestData = data;
        moistureValueLabel.setText(String.format("%.0f%%", data.getMoisture()));
        temperatureValueLabel.setText(String.format("%.1f C", data.getTemperature()));
        weatherValueLabel.setText(data.isRainExpected() ? "Rain Watch" : "Sunny");

        boolean pumpRunning = result.contains("Start irrigation") || result.contains("Increase watering");
        pumpValueLabel.setText(pumpRunning ? "ON" : "OFF");
        pumpTagLabel.setText(pumpRunning ? "Running" : "Idle");
        pumpTagLabel.getStyleClass().setAll("tag-label", pumpRunning ? "tag-good" : "tag-neutral");

        moistureTagLabel.setText(data.getMoisture() < irrigationThreshold ? "Dry" : "Healthy");
        moistureTagLabel.getStyleClass().setAll("tag-label", data.getMoisture() < irrigationThreshold ? "tag-warn" : "tag-good");

        temperatureTagLabel.setText(data.getTemperature() > 35 ? "Hot" : "Normal");
        temperatureTagLabel.getStyleClass().setAll("tag-label", data.getTemperature() > 35 ? "tag-warn" : "tag-good");

        weatherTagLabel.setText(data.isRainExpected() ? "Rain Expected" : "No Rain");
        weatherTagLabel.getStyleClass().setAll("tag-label", data.isRainExpected() ? "tag-neutral" : "tag-good");

        statusHeadlineLabel.setText(result);
        suggestionLabel.getStyleClass().remove("warning-text");
        if (data.getMoisture() < 20) {
            suggestionLabel.setText("Urgent watering needed before the next cycle.");
            suggestionLabel.getStyleClass().add("warning-text");
        } else if (data.isRainExpected()) {
            suggestionLabel.setText("Rain expected soon, so the system is conserving water.");
        } else {
            suggestionLabel.setText("Conditions are stable and irrigation is following the controller decision.");
        }

            updateGauge(data.getMoisture());
        lastUpdateLabel.setText("Last Update\n" + LocalDateTime.now().format(TIME_FORMAT));
        addChartPoint(LocalDateTime.now().format(TIME_FORMAT), data.getMoisture());
        appendLog(data, result);
        refreshMetrics();
        refreshHelpStatus();

        sensorStatusValueLabel.setText("OK");
        pumpStatusValueLabel.setText(pumpRunning ? "RUNNING" : "READY");
        autoModeStatusValueLabel.setText(autoModeToggle.isSelected() ? "ON" : "OFF");
    }

    private void updateGauge(double moisture) {
        moistureArc.setLength(-Math.max(0, Math.min(180, moisture * 1.8)));
        moistureGaugeValueLabel.setText(String.format("%.0f%%", moisture));
    }

    private void addChartPoint(String label, double value) {
        if (moistureSeries.getData().size() >= 8) {
            moistureSeries.getData().remove(0);
        }
        moistureSeries.getData().add(new XYChart.Data<>(label, value));
    }

    private void appendLog(SensorData data, String result) {
        String action = result.contains("Skip") ? "Hold" : "Irrigation Check";
        if (!result.contains("Skip") && !result.contains("No irrigation")) {
            action = "10 min";
        }
        String status = result.contains("No irrigation") || result.contains("Skip") ? "Standby" : "Active";
        String mode = autoModeToggle.isSelected() ? "Auto" : "Manual";
        logEntries.add(0, new LogEntry(
            LocalDateTime.now().format(TIME_FORMAT),
            action,
            String.format("%.0f%%", data.getMoisture()),
            status,
            mode
        ));
        if (logEntries.size() > 8) {
            logEntries.remove(logEntries.size() - 1);
        }
        DatabaseManager.saveIrrigationLog(data, result, status, mode);
    }

    private Button navButton(String text, boolean active) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add(active ? "nav-button-active" : "nav-button");
        return button;
    }

    private Label valueLabel(String text) {
        return new Label(text);
    }

    private Label tagLabel(String text) {
        return new Label(text);
    }

    private Label metricPill(String title, String value) {
        Label label = new Label(title + "\n" + value);
        label.getStyleClass().add("metric-pill");
        return label;
    }

    private VBox metricCard(Label content) {
        VBox box = new VBox(content);
        box.getStyleClass().add("mini-card");
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private TextField styledField(String prompt, String value) {
        TextField field = new TextField(value);
        field.setPromptText(prompt);
        field.getStyleClass().add("modern-field");
        return field;
    }

    private VBox fieldGroup(String labelText, javafx.scene.Node field) {
        Label label = new Label(labelText);
        label.getStyleClass().add("field-label");
        VBox box = new VBox(6, label, field);
        return box;
    }

    private VBox scheduleRow(String title, String time, boolean enabled) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("schedule-title");
        Label timeLabel = new Label(time);
        timeLabel.getStyleClass().add("muted-text");
        CheckBox toggle = new CheckBox();
        toggle.setSelected(enabled);
        toggle.getStyleClass().add("schedule-toggle");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(12, new VBox(2, titleLabel, timeLabel), spacer, toggle);
        VBox wrapper = new VBox(row);
        wrapper.getStyleClass().add("mini-card");

        ScheduleItem item = new ScheduleItem(title, time, toggle, wrapper);
        scheduleItems.add(item);
        toggle.selectedProperty().addListener((obs, oldValue, newValue) -> {
            wrapper.getStyleClass().remove("mini-card-active");
            if (newValue) {
                wrapper.getStyleClass().add("mini-card-active");
                statusHeadlineLabel.setText(title + " schedule enabled");
                suggestionLabel.setText("Irrigation is now prepared for " + time + ".");
                logEntries.add(0, new LogEntry(LocalDateTime.now().format(TIME_FORMAT), "Schedule Enabled", "--", "Queued", title));
            } else {
                statusHeadlineLabel.setText(title + " schedule disabled");
                suggestionLabel.setText("That schedule has been paused.");
                logEntries.add(0, new LogEntry(LocalDateTime.now().format(TIME_FORMAT), "Schedule Disabled", "--", "Paused", title));
            }
            if (newValue) {
                wrapper.getStyleClass().add("mini-card-active");
            }
            trimLogs();
            updateScheduleStatus();
            refreshMetrics();
        });
        if (enabled) {
            wrapper.getStyleClass().add("mini-card-active");
        }
        return wrapper;
    }

    private Label statusRow(String label, String value) {
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("status-value");
        return valueLabel;
    }

    private HBox statusItem(String text, Label valueLabel) {
        Label label = new Label(text);
        label.getStyleClass().add("status-label");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(8, label, spacer, valueLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("status-row");
        return row;
    }

    private StackPane wrapCard(javafx.scene.Node content) {
        StackPane card = new StackPane(content);
        card.getStyleClass().add("card");
        StackPane.setMargin(content, new Insets(20));
        return card;
    }

    private void activateNav(Button activeButton) {
        for (Button button : new Button[]{dashboardNavButton, schedulerNavButton, logsNavButton, settingsNavButton, analyticsNavButton, helpNavButton}) {
            button.getStyleClass().setAll(button == activeButton ? "nav-button-active" : "nav-button");
        }
    }

    private void scrollToCard(javafx.scene.Node target) {
        if (dashboardScrollPane == null || target == null) {
            return;
        }
        Platform.runLater(() -> {
            double contentHeight = dashboardScrollPane.getContent().getBoundsInLocal().getHeight();
            double viewportHeight = dashboardScrollPane.getViewportBounds().getHeight();
            if (contentHeight <= viewportHeight) {
                dashboardScrollPane.setVvalue(0);
                return;
            }
            double targetY = target.getBoundsInParent().getMinY();
            double vValue = targetY / (contentHeight - viewportHeight);
            dashboardScrollPane.setVvalue(Math.max(0, Math.min(1, vValue)));
        });
    }

    private void addCustomSchedule() {
        customScheduleCount++;
        String time = String.format("%02d:30 %s", (customScheduleCount % 12 == 0 ? 12 : customScheduleCount % 12), customScheduleCount < 12 ? "AM" : "PM");
        VBox extraRow = scheduleRow("Custom " + customScheduleCount, time, true);
        VBox content = (VBox) quickScheduleCard.getChildren().get(0);
        content.getChildren().add(content.getChildren().size() - 1, extraRow);
        statusHeadlineLabel.setText("New schedule added");
        suggestionLabel.setText("A custom irrigation schedule was added for " + time + ".");
        updateScheduleStatus();
        refreshMetrics();
    }

    private void updateScheduleStatus() {
        long enabledCount = scheduleItems.stream().filter(item -> item.toggle().isSelected()).count();
        if (enabledCount == 0) {
            schedulerStatusValueLabel.setText("IDLE");
        } else if (thread != null && thread.isAlive()) {
            schedulerStatusValueLabel.setText("ACTIVE");
        } else {
            schedulerStatusValueLabel.setText(enabledCount + " READY");
        }
    }

    private void refreshMetrics() {
        long activeWatering = logEntries.stream()
            .filter(entry -> entry.status().equals("Active") || entry.action().contains("cycle") || entry.action().contains("Scheduled"))
            .count();
        long queuedSchedules = scheduleItems.stream().filter(item -> item.toggle().isSelected()).count();
        wateredMetricLabel.setText("Watered\n" + activeWatering + " times");
        durationMetricLabel.setText("Duration\n" + (activeWatering * 3) + " min");
        savedMetricLabel.setText("Saved\n" + Math.max(0, queuedSchedules * 4) + " L");
    }

    private void trimLogs() {
        if (logEntries.size() > 8) {
            logEntries.remove(logEntries.size() - 1);
        }
    }

    private void showSection(String section) {
        boolean dashboard = "dashboard".equals(section);
        boolean scheduler = "scheduler".equals(section);
        boolean logs = "logs".equals(section);
        boolean analytics = "analytics".equals(section);
        boolean settings = "settings".equals(section);
        boolean help = "help".equals(section);

        setNodeVisible(statsRow, dashboard || analytics);
        setNodeVisible(overviewCard, scheduler || help);
        setNodeVisible(analyticsRow, dashboard || analytics);
        setNodeVisible(logsCard, dashboard || logs);
        setNodeVisible(settingsCard, settings);
        setNodeVisible(helpCard, help);
        setNodeVisible(manualControlCard, dashboard);
        setNodeVisible(quickScheduleCard, dashboard || scheduler);
        setNodeVisible(systemStatusCard, dashboard || scheduler || settings || help);

        scrollToCard(
            settings ? settingsCard :
            help ? helpCard :
            logs ? logsCard :
            scheduler ? quickScheduleCard :
            analytics ? analyticsRow :
            statsRow
        );
    }

    private void setNodeVisible(javafx.scene.Node node, boolean visible) {
        if (node == null) {
            return;
        }
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private void saveSettings() {
        try {
            double threshold = Double.parseDouble(thresholdInput.getText().trim());
            if (threshold < 0 || threshold > 100) {
                throw new IllegalArgumentException("Threshold must be between 0 and 100.");
            }
            irrigationThreshold = threshold;
            controller.setThreshold(threshold);
            thresholdLabel.setText("Threshold\n" + String.format("%.0f%%", irrigationThreshold));
            rainInput.setValue(defaultRainInput.getValue());
            settingsStatusLabel.getStyleClass().remove("warning-text");
            settingsStatusLabel.setText("Settings saved. New threshold: " + String.format("%.0f%%", irrigationThreshold));
            updateDashboard(latestDataSnapshot(), controller.getDecision(latestDataSnapshot()));
            appendSystemLog("Settings Saved", "Saved", "Settings");
        } catch (NumberFormatException ex) {
            settingsStatusLabel.getStyleClass().remove("warning-text");
            settingsStatusLabel.getStyleClass().add("warning-text");
            settingsStatusLabel.setText("Enter a numeric threshold value.");
        } catch (IllegalArgumentException ex) {
            settingsStatusLabel.getStyleClass().remove("warning-text");
            settingsStatusLabel.getStyleClass().add("warning-text");
            settingsStatusLabel.setText(ex.getMessage());
        }
    }

    private void resetSettings() {
        irrigationThreshold = 30;
        controller.setThreshold(irrigationThreshold);
        thresholdInput.setText("30");
        defaultRainInput.setValue("false");
        rainInput.setValue("false");
        thresholdLabel.setText("Threshold\n30%");
        settingsStatusLabel.getStyleClass().remove("warning-text");
        settingsStatusLabel.setText("Defaults restored.");
        updateDashboard(latestDataSnapshot(), controller.getDecision(latestDataSnapshot()));
        appendSystemLog("Settings Reset", "Default", "Settings");
    }

    private void fetchLiveWeather(Button fetchWeatherButton) {
        try {
            double latitude = Double.parseDouble(latitudeInput.getText().trim());
            double longitude = Double.parseDouble(longitudeInput.getText().trim());
            validateCoordinates(latitude, longitude);

            fetchWeatherButton.setDisable(true);
            weatherApiStatusLabel.getStyleClass().remove("warning-text");
            weatherApiStatusLabel.setText("Fetching live weather...");

            String url = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=" + latitude
                + "&longitude=" + longitude
                + "&current=temperature_2m,precipitation,rain,showers"
                + "&timezone=auto";

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

            HttpClient.newHttpClient()
                .sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(HttpResponse::body)
                .thenAccept(body -> Platform.runLater(() -> applyWeatherApiResponse(body, fetchWeatherButton)))
                .exceptionally(ex -> {
                    Platform.runLater(() -> showWeatherApiError("Unable to fetch weather. Check internet connection.", fetchWeatherButton));
                    return null;
                });
        } catch (NumberFormatException ex) {
            showWeatherApiError("Enter numeric latitude and longitude values.", fetchWeatherButton);
        } catch (IllegalArgumentException ex) {
            showWeatherApiError(ex.getMessage(), fetchWeatherButton);
        }
    }

    private void applyWeatherApiResponse(String body, Button fetchWeatherButton) {
        try {
            double temperature = extractJsonNumber(body, "temperature_2m");
            double precipitation = extractJsonNumber(body, "precipitation");
            double rain = extractJsonNumber(body, "rain");
            double showers = extractJsonNumber(body, "showers");
            boolean rainExpected = precipitation > 0 || rain > 0 || showers > 0;

            temperatureInput.setText(String.format("%.1f", temperature));
            rainInput.setValue(Boolean.toString(rainExpected));
            defaultRainInput.setValue(Boolean.toString(rainExpected));

            weatherApiStatusLabel.getStyleClass().remove("warning-text");
            weatherApiStatusLabel.setText(
                "Weather updated: " + String.format("%.1f C", temperature)
                    + ", rain expected: " + (rainExpected ? "yes" : "no")
            );

            SensorData snapshot = latestDataSnapshot();
            updateDashboard(snapshot, controller.getDecision(snapshot));
            appendSystemLog("Weather API Updated", rainExpected ? "Rain watch" : "Clear", "Weather");
        } catch (IllegalArgumentException ex) {
            showWeatherApiError("Weather response did not contain expected current data.", fetchWeatherButton);
            return;
        } finally {
            fetchWeatherButton.setDisable(false);
        }
    }

    private void showWeatherApiError(String message, Button fetchWeatherButton) {
        weatherApiStatusLabel.getStyleClass().remove("warning-text");
        weatherApiStatusLabel.getStyleClass().add("warning-text");
        weatherApiStatusLabel.setText(message);
        if (fetchWeatherButton != null) {
            fetchWeatherButton.setDisable(false);
        }
    }

    private void validateCoordinates(double latitude, double longitude) {
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90.");
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180.");
        }
    }

    private double extractJsonNumber(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Missing key: " + key);
        }
        return Double.parseDouble(matcher.group(1));
    }

    private void runEnabledSchedules() {
        long enabledCount = scheduleItems.stream().filter(item -> item.toggle().isSelected()).count();
        if (enabledCount == 0) {
            suggestionLabel.setText("No enabled schedules found. Turn on a schedule first.");
            suggestionLabel.getStyleClass().remove("warning-text");
            suggestionLabel.getStyleClass().add("warning-text");
            return;
        }
        SensorData snapshot = latestDataSnapshot();
        updateDashboard(snapshot, controller.getDecision(snapshot));
        appendSystemLog("Schedules Executed", enabledCount + " ready", "Scheduler");
    }

    private void toggleAllSchedules() {
        boolean enableAll = scheduleItems.stream().anyMatch(item -> !item.toggle().isSelected());
        for (ScheduleItem item : scheduleItems) {
            item.toggle().setSelected(enableAll);
        }
        appendSystemLog(enableAll ? "All Schedules Enabled" : "All Schedules Disabled", enableAll ? "Queued" : "Paused", "Scheduler");
    }

    private void captureSnapshot() {
        SensorData snapshot = latestDataSnapshot();
        appendSystemLog(
            "Snapshot " + String.format("%.0f%%", snapshot.getMoisture()),
            controller.getDecision(snapshot),
            "Logs"
        );
    }

    private void clearLogs() {
        logEntries.clear();
        appendSystemLog("Logs Cleared", "Completed", "Logs");
        refreshMetrics();
    }

    private void reloadLogsFromFile() {
        Path logPath = Path.of("irrigation_log.txt");
        if (!Files.exists(logPath)) {
            appendSystemLog("File Log Missing", "No file", "Logs");
            return;
        }
        try {
            List<String> lines = Files.readAllLines(logPath);
            int start = Math.max(0, lines.size() - 5);
            for (int i = lines.size() - 1; i >= start; i--) {
                appendSystemLog("File Log", lines.get(i), "Logs");
            }
        } catch (IOException ex) {
            appendSystemLog("File Read Error", ex.getMessage(), "Logs");
        }
    }

    private void seedTrendData() {
        moistureSeries.getData().clear();
        for (int i = 0; i < 6; i++) {
            double moisture = 32 + (i * 3 % 11);
            addChartPoint(LocalDateTime.now().minusHours(5 - i).format(DateTimeFormatter.ofPattern("ha")), moisture);
        }
    }

    private void resetTrend() {
        moistureSeries.getData().clear();
        SensorData snapshot = latestDataSnapshot();
        addChartPoint(LocalDateTime.now().format(TIME_FORMAT), snapshot.getMoisture());
        appendSystemLog("Trend Reset", "Current point kept", "Analytics");
    }

    private void appendSystemLog(String action, String status, String mode) {
        logEntries.add(0, new LogEntry(LocalDateTime.now().format(TIME_FORMAT), action, "--", status, mode));
        trimLogs();
        refreshMetrics();
        refreshHelpStatus();
    }

    private SensorData latestDataSnapshot() {
        double moisture = parseDoubleOrDefault(moistureInput != null ? moistureInput.getText() : null, latestData != null ? latestData.getMoisture() : 34);
        double temperature = parseDoubleOrDefault(temperatureInput != null ? temperatureInput.getText() : null, latestData != null ? latestData.getTemperature() : 28.6);
        boolean rainExpected = Boolean.parseBoolean(rainInput != null ? rainInput.getValue() : "false");
        return new SensorData(moisture, temperature, rainExpected);
    }

    private double parseDoubleOrDefault(String value, double fallback) {
        try {
            return value == null ? fallback : Double.parseDouble(value.trim());
        } catch (Exception ex) {
            return fallback;
        }
    }

    private void refreshHelpStatus() {
        if (helpStatusLabel != null) {
            helpStatusLabel.setText(
                "Threshold: " + String.format("%.0f%%", irrigationThreshold)
                    + " | Auto mode: " + (autoModeToggle != null && autoModeToggle.isSelected() ? "ON" : "OFF")
                    + " | Logs tracked: " + logEntries.size()
            );
        }
    }

    private void applyResponsiveLayout(double width, double height) {
        boolean compact = width < 1320;
        boolean wide = width >= 1600;
        boolean shortScreen = height < 860;

        rightPanel.setPrefWidth(compact ? 290 : (wide ? 360 : 320));
        mainContent.setPrefWidth(compact ? 700 : (wide ? 1060 : 840));
        double centerWidth = compact ? 700 : (wide ? 1060 : 840);
        double statWidth = (centerWidth - (14 * 3)) / 4.0;
        for (StackPane statCard : statCards) {
            statCard.setPrefWidth(statWidth);
        }
        if (overviewCard != null) {
            overviewCard.setMinHeight(compact ? 120 : 110);
        }
        if (gaugeCard != null) {
            gaugeCard.setPrefWidth((centerWidth - 14) * 0.5);
        }
        if (chartCard != null) {
            chartCard.setPrefWidth((centerWidth - 14) * 0.5);
        }
        if (logsTable != null) {
            double tableHeight = shortScreen ? 150 : 182;
            logsTable.setPrefHeight(tableHeight);
            logsTable.setMaxHeight(tableHeight);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    private record LogEntry(String time, String action, String moisture, String status, String mode) {
    }

    private record ScheduleItem(String title, String time, CheckBox toggle, VBox container) {
    }
}
