import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        boolean forceCli = Arrays.asList(args).contains("--cli");

        if (forceCli || GraphicsEnvironment.isHeadless()) {
            CliRunner.run();
            return;
        }

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

            SwingUtilities.invokeLater(() -> {
                try {
                    new CrackerUI().setVisible(true);
                } catch (Throwable uiError) {
                    System.err.println("UI failed to initialize (" + uiError.getMessage() + "). Falling back to CLI...");
                    new Thread(CliRunner::run).start();
                }
            });
        } catch (Throwable t) {
            System.err.println("Graphics environment unavailable (" + t.getMessage() + "). Falling back to CLI...");
            CliRunner.run();
        }
    }
}