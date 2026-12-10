package studybuddy.web;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import studybuddy.StudyService;

/**
 * Starts the web version of StudywithEaster on http://localhost and opens the
 * default browser.
 */
public final class WebApp {

    private static final int DEFAULT_PORT = 8080;

    private WebApp() {
    }

    /**
     * @param service     the shared backend
     * @param openBrowser true to open the page in the default browser
     */
    public static void launch(StudyService service, boolean openBrowser) {
        File webRoot = new File("web");
        if (!new File(webRoot, "index.html").isFile()) {
            System.out.println("Cannot find web/index.html. Run the program from the StudywithEaster project folder.");
            return;
        }
        WebServer server = new WebServer(service, webRoot);
        try {
            String url = server.start(DEFAULT_PORT);
            System.out.println("StudywithEaster is running at " + url);
            System.out.println("Stop the program (red Stop button / Ctrl+C) to shut it down.");
            if (openBrowser && !GraphicsEnvironment.isHeadless() && Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (IOException e) {
            System.out.println("Could not start the web server: " + e.getMessage());
        }
    }
}
