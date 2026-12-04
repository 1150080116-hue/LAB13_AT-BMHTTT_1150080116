package week_04;

import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.SwingWorker;
import javax.swing.UIManager;

public final class Gui {

    private Gui() {
    }

    public static void configure() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ex) {
            System.err.println(ex.getMessage());
        }
    }

    public static <T> void background(Component parent, Callable<T> work,
            Consumer<T> success, Consumer<Exception> failure) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                try {
                    if (parent.isDisplayable()) {
                        success.accept(get());
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause();
                    failure.accept(cause instanceof Exception ? (Exception) cause : ex);
                }
            }
        }.execute();
    }
}
