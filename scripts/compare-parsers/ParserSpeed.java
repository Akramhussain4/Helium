import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.xml.sax.InputSource;

/**
 * Measures how fast one parser turns HTML pages into trees. Run it with run.sh.
 *
 * The first argument is the parser and the others are the pages. Prints how many million characters it parses in a
 * second, which is MB/s for pages that are mostly ASCII.
 */
public class ParserSpeed {
    static final long WARM_UP_NANOS = 3_000_000_000L;
    static final long RUN_NANOS = 200_000_000L;
    static final int RUNS = 7;

    // Keeps the JVM from skipping work whose result isn't used
    static volatile Object lastTree;

    interface Parser {
        Object parse(String html) throws Exception;
    }

    public static void main(String[] args) throws Exception {
        Parser parser = parser(args[0]);
        List<String> pages = new ArrayList<>();
        for (int i = 1; i < args.length; i++) pages.add(Files.readString(Path.of(args[i])));

        measure(parser, pages, WARM_UP_NANOS);
        double[] speeds = new double[RUNS];
        for (int i = 0; i < RUNS; i++) speeds[i] = measure(parser, pages, RUN_NANOS);
        Arrays.sort(speeds);
        System.out.printf(Locale.ROOT, "%s %.1f%n", args[0], speeds[RUNS / 2]);
    }

    /** Parses all pages again and again for at least this long, and returns the million characters per second. */
    static double measure(Parser parser, List<String> pages, long nanos) throws Exception {
        long characters = 0;
        long start = System.nanoTime();
        long elapsed;
        do {
            for (String page : pages) {
                lastTree = parser.parse(page);
                characters += page.length();
            }
            elapsed = System.nanoTime() - start;
        } while (elapsed < nanos);
        return characters * 1e3 / elapsed;
    }

    static Parser parser(String name) {
        return switch (name) {
            case "Helium" -> html -> new com.theakram.helium.HTMLParser(true).parse(html);
            case "jsoup" -> org.jsoup.Jsoup::parse;
            case "Validator.nu" -> html -> new nu.validator.htmlparser.dom.HtmlDocumentBuilder(
                nu.validator.htmlparser.common.XmlViolationPolicy.ALLOW).parse(new InputSource(new StringReader(html)));
            case "Ksoup" -> html -> com.fleeksoft.ksoup.Ksoup.INSTANCE.parse(html, "");
            default -> throw new IllegalArgumentException("Unknown parser: " + name);
        };
    }
}
