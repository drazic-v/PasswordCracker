import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class CrackerUI extends JFrame {

    // Alphabet Checkboxes
    private final JCheckBox azSmallBox = new JCheckBox("AZSMALL (a-z)", true);
    private final JCheckBox azLargeBox = new JCheckBox("AZLARGE (A-Z)");
    private final JCheckBox numbersBox = new JCheckBox("NUMBERS (0-9)");
    private final JCheckBox specialBox = new JCheckBox("SPECIAL (!@#...)");

    // Hash & Algorithm
    private final JComboBox<HashAlgorithm> algoCombo = new JComboBox<>(HashAlgorithm.values());
    private final JTextField hashField = new JTextField(36);

    // Attack Mode: Brute-Force/Dictionary vs Mask
    private final JRadioButton bruteForceRadio = new JRadioButton("Brute-Force / Dictionary", true);
    private final JRadioButton maskRadio = new JRadioButton("Mask Attack");

    // Mask Controls
    private final JTextField maskField = new JTextField(20);

    // Brute-Force & Dictionary Controls
    private final JSpinner maxLengthSpinner = new JSpinner(new SpinnerNumberModel(4, 1, 32, 1));
    private final JComboBox<String> dictModeCombo = new JComboBox<>(new String[]{
            "Default Bundled Dictionary (2M)",
            "No Dictionary (Pure Brute-Force)",
            "Custom Dictionary File..."
    });
    private final JTextField dictPathField = new JTextField(20);
    private final JButton browseDictButton = new JButton("Browse...");

    // Execution Engine Controls
    private final JComboBox<String> modeCombo = new JComboBox<>(new String[]{
            "SEQUENTIAL",
            "PARALLEL",
            "CUDA"
    });
    private final JSpinner coresSpinner = new JSpinner(
            new SpinnerNumberModel(
                    Runtime.getRuntime().availableProcessors(),
                    1,
                    Math.max(1, Runtime.getRuntime().availableProcessors()),
                    1
            )
    );

    // Progress & Action Controls
    private final JProgressBar progressBar = new JProgressBar();
    private final JLabel attemptsLabel = new JLabel("Attempts: 0");
    private final JTextArea outputArea = new JTextArea(5, 36);
    private final JButton startButton = new JButton("Start");
    private final JButton cancelButton = new JButton("Cancel");

    private volatile Engine activeEngine;
    private final AtomicBoolean cancelledByUser = new AtomicBoolean(false);

    public CrackerUI() {
        super("Password Hash Cracker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        setResizable(false);

        JPanel mainContent = new JPanel();
        mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
        mainContent.setBorder(new EmptyBorder(12, 12, 6, 12));

        // --- Section 1: Alphabets ---
        JPanel alphabetPanel = new JPanel(new GridLayout(2, 2, 8, 4));
        alphabetPanel.setBorder(new TitledBorder("1. Character Alphabets"));
        alphabetPanel.add(azSmallBox);
        alphabetPanel.add(azLargeBox);
        alphabetPanel.add(numbersBox);
        alphabetPanel.add(specialBox);
        mainContent.add(alphabetPanel);
        mainContent.add(Box.createVerticalStrut(8));

        // --- Section 2: Target Hash ---
        JPanel hashPanel = new JPanel(new GridBagLayout());
        hashPanel.setBorder(new TitledBorder("2. Target Hash"));
        GridBagConstraints gbc = createGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        hashPanel.add(new JLabel("Algorithm:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        hashPanel.add(algoCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        hashPanel.add(new JLabel("Hash:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        hashPanel.add(hashField, gbc);

        mainContent.add(hashPanel);
        mainContent.add(Box.createVerticalStrut(8));

        // --- Section 3: Search Strategy (Mask vs Dictionary + Max Length) ---
        JPanel strategyPanel = new JPanel(new GridBagLayout());
        strategyPanel.setBorder(new TitledBorder("3. Search Strategy"));
        gbc = createGbc();

        ButtonGroup strategyGroup = new ButtonGroup();
        strategyGroup.add(bruteForceRadio);
        strategyGroup.add(maskRadio);

        JPanel radioRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        radioRow.add(bruteForceRadio);
        radioRow.add(maskRadio);

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2; gbc.weightx = 1;
        strategyPanel.add(radioRow, gbc);

        // Mask row
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        strategyPanel.add(new JLabel("Mask ('*' = wildcard):"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        strategyPanel.add(maskField, gbc);

        // Max length row
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        strategyPanel.add(new JLabel("Max Length:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        strategyPanel.add(maxLengthSpinner, gbc);

        // Dictionary mode row
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        strategyPanel.add(new JLabel("Dictionary:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        strategyPanel.add(dictModeCombo, gbc);

        // Custom dictionary path row
        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0;
        strategyPanel.add(new JLabel("Custom Dict Path:"), gbc);
        JPanel fileRow = new JPanel(new BorderLayout(6, 0));
        fileRow.add(dictPathField, BorderLayout.CENTER);
        fileRow.add(browseDictButton, BorderLayout.EAST);
        gbc.gridx = 1; gbc.weightx = 1;
        strategyPanel.add(fileRow, gbc);

        mainContent.add(strategyPanel);
        mainContent.add(Box.createVerticalStrut(8));

        // --- Section 4: Engine Mode & Hardware ---
        JPanel enginePanel = new JPanel(new GridBagLayout());
        enginePanel.setBorder(new TitledBorder("4. Engine Mode"));
        gbc = createGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        enginePanel.add(new JLabel("Mode:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        enginePanel.add(modeCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        enginePanel.add(new JLabel("CPU Cores:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        enginePanel.add(coresSpinner, gbc);

        mainContent.add(enginePanel);

        // --- Section 5: Status & Controls ---
        JPanel bottomPanel = new JPanel(new BorderLayout(8, 8));
        bottomPanel.setBorder(new EmptyBorder(4, 12, 12, 12));

        JPanel progressRow = new JPanel(new BorderLayout(10, 0));
        progressRow.add(progressBar, BorderLayout.CENTER);
        progressRow.add(attemptsLabel, BorderLayout.EAST);

        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        outputArea.setText("Ready.");

        JPanel buttonRow = new JPanel(new GridLayout(1, 2, 10, 0));
        cancelButton.setEnabled(false);
        buttonRow.add(startButton);
        buttonRow.add(cancelButton);

        bottomPanel.add(progressRow, BorderLayout.NORTH);
        bottomPanel.add(new JScrollPane(outputArea), BorderLayout.CENTER);
        bottomPanel.add(buttonRow, BorderLayout.SOUTH);

        add(mainContent, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        wireDynamicListeners();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private GridBagConstraints createGbc() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        return gbc;
    }

    private void wireDynamicListeners() {
        Runnable updateStrategyFields = () -> {
            boolean isMask = maskRadio.isSelected();
            maskField.setEnabled(isMask);
            maxLengthSpinner.setEnabled(!isMask);
            dictModeCombo.setEnabled(!isMask);

            boolean isCustomDict = !isMask && dictModeCombo.getSelectedIndex() == 2;
            dictPathField.setEnabled(isCustomDict);
            browseDictButton.setEnabled(isCustomDict);
        };

        bruteForceRadio.addActionListener(e -> updateStrategyFields.run());
        maskRadio.addActionListener(e -> updateStrategyFields.run());
        dictModeCombo.addActionListener(e -> updateStrategyFields.run());
        updateStrategyFields.run();

        Runnable updateEngineFields = () -> {
            String selectedMode = (String) modeCombo.getSelectedItem();
            // Cores apply only to PARALLEL; SEQUENTIAL and CUDA disable core selection
            coresSpinner.setEnabled("PARALLEL".equals(selectedMode));
        };
        modeCombo.addActionListener(e -> updateEngineFields.run());
        updateEngineFields.run();

        browseDictButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                dictPathField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        startButton.addActionListener(e -> startCracking());
        cancelButton.addActionListener(e -> {
            if (activeEngine != null) {
                cancelledByUser.set(true);
                activeEngine.cancelCompute();
                cancelButton.setEnabled(false);
                outputArea.append("\nCancelling computation...");
            }
        });
    }

    private void startCracking() {
        try {
            // 1. Validate Alphabets via InputValidator
            List<String> selectedTokens = new ArrayList<>();
            if (azSmallBox.isSelected()) selectedTokens.add("AZSMALL");
            if (azLargeBox.isSelected()) selectedTokens.add("AZLARGE");
            if (numbersBox.isSelected()) selectedTokens.add("NUMBERS");
            if (specialBox.isSelected()) selectedTokens.add("SPECIAL");

            String alphabet = InputValidator.ConfirmValidAlphabets(selectedTokens.toArray(new String[0]));

            // 2. Validate Algorithm & Hash
            HashAlgorithm algorithm = (HashAlgorithm) algoCombo.getSelectedItem();
            String targetHash = hashField.getText().trim();
            InputValidator.ConfirmValidHash(targetHash, algorithm);

            // 3. Validate Engine Mode & Cores
            String selectedModeStr = (String) modeCombo.getSelectedItem();
            EngineMode mode;
            try {
                mode = InputValidator.ConfirmValidMode(selectedModeStr);
            } catch (ValidationException | IllegalArgumentException ex) {
                showError("Error caught when validating Engine mode: " + ex.getMessage());
                throw ex;
            }

            int cores = 1;
            if (mode == EngineMode.PARALLEL) {
                cores = InputValidator.ConfirmValidCores(String.valueOf(coresSpinner.getValue()));
            }

            // 4. Validate Strategy & Build Engine
            Engine engine;
            StringBuilder statusLog = new StringBuilder();

            if (maskRadio.isSelected()) {
                String mask = maskField.getText();
                InputValidator.ConfirmValidMask(mask, alphabet);
                engine = new Engine(mode, alphabet, algorithm, targetHash, cores, mask);
            } else {
                int maxLength = InputValidator.ConfirmValidMaxLength(String.valueOf(maxLengthSpinner.getValue()));
                InputValidator.ConfirmNoOverflow(maxLength, alphabet);

                if(mode==EngineMode.CUDA){
                    engine=new Engine(mode, alphabet, algorithm, targetHash, cores, maxLength);//skip building of the dictionary
                    launchEngine(engine, statusLog.toString());
                    return;
                }

                WordlistCandidateGenerator dict;
                int dictChoice = dictModeCombo.getSelectedIndex();
                try {
                    if (dictChoice == 1) {
                        dict = new WordlistCandidateGenerator(false); // None
                    } else if (dictChoice == 0) {
                        dict = new WordlistCandidateGenerator(true);  // Bundled 2M
                    } else {
                        Path customPath = InputValidator.ConfirmValidPath(dictPathField.getText().trim());
                        dict = new WordlistCandidateGenerator(customPath);
                    }
                } catch (ValidationException dictEx) {
                    statusLog.append("Warning: Dictionary failed to load (")
                            .append(dictEx.getMessage())
                            .append("). Continuing without dictionary.\n");
                    dict = new WordlistCandidateGenerator(false);
                }

                engine = new Engine(mode, alphabet, algorithm, targetHash, cores, maxLength, dict);
            }

            launchEngine(engine, statusLog.toString());

        } catch (ValidationException ve) {
            showError(ve.getMessage());
        } catch (Exception ex) {
            showError("Unexpected error: " + ex.getMessage());
        }
    }

    private void launchEngine(Engine engine, String initialWarning) {
        activeEngine = engine;
        cancelledByUser.set(false);

        setControlsLocked(true);
        progressBar.setIndeterminate(false);
        progressBar.setMaximum(100);
        attemptsLabel.setText("Attempts: 0");
        outputArea.setText(initialWarning + "Running (" + modeCombo.getSelectedItem() + ")...");

        Thread computation = new Thread(engine::start, "Cracker-Worker");
        computation.start();
        long totalSpace = activeEngine.getTotalSpace();

        Timer pollTimer = new Timer(250, null);
        pollTimer.addActionListener(e -> {
            attemptsLabel.setText("Attempts: " + engine.getCurrentAttempts());
            int pct = totalSpace == 0 ? 0 : (int)(100.0 * Math.min(activeEngine.getCurrentAttempts(), totalSpace) / totalSpace);
            progressBar.setValue(pct);

            if (engine.isDone()) {
                pollTimer.stop();
                progressBar.setIndeterminate(false);
                progressBar.setValue(cancelledByUser.get() ? 0 : 100);
                setControlsLocked(false);
                if(activeEngine.getFailure()!=null){
                    showError("Throwable caught, engine couldn't finish computation properly.");
                    activeEngine=null;
                    return;
                }

                activeEngine = null;

                StringBuilder result = new StringBuilder();
                if (!initialWarning.isEmpty()) {
                    result.append(initialWarning);
                }
                if (cancelledByUser.get()) {
                    result.append("Computation was cancelled.\n");
                }
                result.append("The computation is done!\n");

                String cracked = engine.getCrackedPassword();
                if (cracked == null) {
                    result.append("Password couldn't be found within the given space!\n");
                } else {
                    result.append("Cracked password is: ").append(cracked).append("\n");
                }
                result.append("Total attempts: ").append(engine.getCurrentAttempts()).append("\n");
                result.append("Total computation time: ").append(engine.getTotalTime()).append(" ms");

                outputArea.setText(result.toString());
            }
        });
        pollTimer.start();
    }

    private void setControlsLocked(boolean running) {
        startButton.setEnabled(!running);
        cancelButton.setEnabled(running);
        azSmallBox.setEnabled(!running);
        azLargeBox.setEnabled(!running);
        numbersBox.setEnabled(!running);
        specialBox.setEnabled(!running);
        algoCombo.setEnabled(!running);
        hashField.setEnabled(!running);
        bruteForceRadio.setEnabled(!running);
        maskRadio.setEnabled(!running);
        modeCombo.setEnabled(!running);

        if (running) {
            maskField.setEnabled(false);
            maxLengthSpinner.setEnabled(false);
            dictModeCombo.setEnabled(false);
            dictPathField.setEnabled(false);
            browseDictButton.setEnabled(false);
            coresSpinner.setEnabled(false);
        } else {
            // Restore dynamic state based on selections
            boolean isMask = maskRadio.isSelected();
            maskField.setEnabled(isMask);
            maxLengthSpinner.setEnabled(!isMask);
            dictModeCombo.setEnabled(!isMask);
            boolean isCustomDict = !isMask && dictModeCombo.getSelectedIndex() == 2;
            dictPathField.setEnabled(isCustomDict);
            browseDictButton.setEnabled(isCustomDict);
            coresSpinner.setEnabled("PARALLEL".equals(modeCombo.getSelectedItem()));
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Validation Error", JOptionPane.ERROR_MESSAGE);
    }
}