import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXParseException;
import org.xml.sax.ext.DefaultHandler2;

/**
 * Counts how many web-platform-tests tree construction tests each parser passes. Run it with run.sh.
 *
 * Each parser's tree is converted to the same Node type and printed in the tests' format, so only the trees are
 * compared. Parse errors aren't.
 */
public class ParserComparison {
    static final String HTML = "http://www.w3.org/1999/xhtml";
    static final String SVG = "http://www.w3.org/2000/svg";
    static final String MATHML = "http://www.w3.org/1998/Math/MathML";

    interface Parser {
        /** Parses a document, or a fragment when context is given, and returns the top-level nodes. */
        List<Node> parse(String html, String context, String contextNamespace) throws Exception;
    }

    public static void main(String[] args) throws Exception {
        // Tests that name a scripting setting are left out, since jsoup and Ksoup have no such setting. Tests in
        // scripted_* files need a JavaScript engine.
        List<Test> tests = new ArrayList<>();
        try (var files = Files.list(Path.of(args[0]))) {
            for (Path file : files.sorted().toList()) {
                String name = file.getFileName().toString();
                if (name.endsWith(".dat") && !name.startsWith("scripted_")) tests.addAll(Test.load(file));
            }
        }
        tests.removeIf(Test::namesScriptingSetting);

        Map<String, Parser> parsers = new LinkedHashMap<>();
        parsers.put("Helium", ParserComparison::parseWithHelium);
        parsers.put("jsoup", ParserComparison::parseWithJsoup);
        parsers.put("Validator.nu", ParserComparison::parseWithValidatorNu);
        parsers.put("Ksoup", ParserComparison::parseWithKsoup);

        // HTML got processing instructions in June 2026, after some of these parsers were released
        long older = tests.stream().filter(test -> !test.hasProcessingInstruction()).count();
        System.out.printf("%-14s%20s%40s%n", "", "All " + tests.size(),
            older + " without processing instructions");
        for (var parser : parsers.entrySet()) {
            int passed = 0;
            int passedOlder = 0;
            int threw = 0;
            for (Test test : tests) {
                try {
                    if (!test.passes(parser.getValue())) continue;
                    passed++;
                    if (!test.hasProcessingInstruction()) passedOlder++;
                } catch (Exception | StackOverflowError e) {
                    threw++;
                }
            }
            System.out.printf(Locale.ROOT, "%-14s%12d  %5.1f%%%32d  %5.1f%%%s%n", parser.getKey(),
                passed, 100.0 * passed / tests.size(), passedOlder, 100.0 * passedOlder / older,
                threw == 0 ? "" : "  (" + threw + " failed with an exception)");
        }
    }

    // Test files: https://github.com/html5lib/html5lib-tests/blob/master/tree-construction/README.md

    record Test(String file, String data, String context, boolean namesScriptingSetting, String document) {

        boolean hasProcessingInstruction() {
            return data.contains("<?");
        }

        boolean passes(Parser parser) throws Exception {
            String name = context;
            String namespace = HTML;
            if (context != null && context.startsWith("svg ")) {
                name = context.substring(4);
                namespace = SVG;
            } else if (context != null && context.startsWith("math ")) {
                name = context.substring(5);
                namespace = MATHML;
            }
            StringBuilder tree = new StringBuilder();
            for (Node node : parser.parse(data, name, namespace)) node.print(0, tree);
            return tree.toString().trim().equals(document);
        }

        static List<Test> load(Path file) throws IOException {
            // Split on LF only, since some tests contain a literal CR
            String[] lines = Files.readString(file).split("\n", -1);
            List<Test> tests = new ArrayList<>();
            int i = 0;
            while (i < lines.length) {
                if (!lines[i++].trim().equals("#data")) continue;

                StringBuilder data = new StringBuilder();
                while (!lines[i].startsWith("#")) {
                    if (data.length() > 0) data.append('\n');
                    data.append(lines[i++]);
                }

                String context = null;
                boolean namesScriptingSetting = false;
                for (; !lines[i].trim().equals("#document"); i++) {
                    if (lines[i].trim().equals("#document-fragment")) context = lines[++i].trim();
                    else if (lines[i].startsWith("#script-")) namesScriptingSetting = true;
                }

                StringBuilder document = new StringBuilder();
                for (i++; !isEndOfTest(lines, i); i++) {
                    if (document.length() > 0) document.append('\n');
                    document.append(lines[i]);
                }
                tests.add(new Test(file.getFileName().toString(), data.toString(), context, namesScriptingSetting,
                    document.toString().trim()));
            }
            return tests;
        }

        // Text in the tree can contain blank lines, so a test ends at the blank line before the next one
        static boolean isEndOfTest(String[] lines, int i) {
            if (i < lines.length && !lines[i].isBlank()) return false;
            while (i < lines.length && lines[i].isBlank()) i++;
            return i >= lines.length || lines[i].trim().equals("#data") || lines[i].trim().equals("#description");
        }
    }

    // The common tree

    enum Kind { ELEMENT, TEXT, COMMENT, PROCESSING_INSTRUCTION, DOCTYPE }

    static class Node {
        // The tests write these attributes of SVG and MathML elements with a space instead of a colon
        static final Set<String> NAMESPACED_ATTRIBUTES = Set.of("xlink:actuate", "xlink:arcrole", "xlink:href",
            "xlink:role", "xlink:show", "xlink:title", "xlink:type", "xml:lang", "xml:space", "xmlns:xlink");

        final Kind kind;
        String value;
        String prefix = "";
        final Map<String, String> attributes = new TreeMap<>();
        final List<Node> children = new ArrayList<>();
        // Only set by parsers that keep a template's contents apart from its children
        List<Node> templateContents;

        Node(Kind kind, String value) {
            this.kind = kind;
            this.value = value;
        }

        static Node element(String namespace, String name) {
            Node node = new Node(Kind.ELEMENT, name);
            node.prefix = SVG.equals(namespace) ? "svg " : MATHML.equals(namespace) ? "math " : "";
            return node;
        }

        static Node doctype(String name, String publicId, String systemId) {
            String p = publicId == null ? "" : publicId;
            String s = systemId == null ? "" : systemId;
            return new Node(Kind.DOCTYPE, name + (p.isEmpty() && s.isEmpty() ? "" : " \"" + p + "\" \"" + s + "\""));
        }

        Node add(Node child) {
            children.add(child);
            return child;
        }

        // Some parsers split text into several nodes, which the DOM wouldn't
        void addText(String text) {
            if (text.isEmpty()) return;
            Node last = children.isEmpty() ? null : children.get(children.size() - 1);
            if (last != null && last.kind == Kind.TEXT) last.value += text;
            else add(new Node(Kind.TEXT, text));
        }

        void addAttribute(String name, String value) {
            boolean namespaced = !prefix.isEmpty() && NAMESPACED_ATTRIBUTES.contains(name);
            attributes.put(namespaced ? name.replace(':', ' ') : name, value);
        }

        void print(int depth, StringBuilder out) {
            String indent = "| " + "  ".repeat(depth);
            switch (kind) {
                case TEXT -> out.append(indent).append('"').append(value).append("\"\n");
                case COMMENT -> out.append(indent).append("<!-- ").append(value).append(" -->\n");
                case PROCESSING_INSTRUCTION -> out.append(indent).append("<?").append(value).append("?>\n");
                case DOCTYPE -> out.append(indent).append("<!DOCTYPE ").append(value).append(">\n");
                case ELEMENT -> {
                    out.append(indent).append('<').append(prefix).append(value).append(">\n");
                    attributes.forEach((name, v) ->
                        out.append(indent).append("  ").append(name).append("=\"").append(v).append("\"\n"));
                    List<Node> ordinaryChildren = children;
                    if (prefix.isEmpty() && value.equals("template")) {
                        out.append(indent).append("  content\n");
                        for (Node node : templateContents != null ? templateContents : children) {
                            node.print(depth + 2, out);
                        }
                        if (templateContents == null) ordinaryChildren = List.of();
                    }
                    for (Node node : ordinaryChildren) node.print(depth + 1, out);
                }
            }
        }
    }

    // Helium

    static List<Node> parseWithHelium(String html, String context, String namespace) {
        var parser = new com.theakram.helium.HTMLParser(true);
        var root = context == null
            ? parser.parse(html)
            : parser.parseFragment(html,
                com.theakram.helium.tree.TreeNode.Companion.createElement(context, namespace, null, List.of()));
        return convertHelium(root);
    }

    static List<Node> convertHelium(com.theakram.helium.tree.TreeNode parent) {
        Node result = new Node(Kind.ELEMENT, "");
        for (var child : parent.getChildren()) {
            switch (child.getType()) {
                case TEXT, CDATA_SECTION -> result.addText(child.getData());
                case COMMENT -> result.add(new Node(Kind.COMMENT, child.getData()));
                case PROCESSING_INSTRUCTION ->
                    result.add(new Node(Kind.PROCESSING_INSTRUCTION, child.getName() + " " + child.getData()));
                case DOCUMENT_TYPE ->
                    result.add(Node.doctype(child.getName(), child.getPublicId(), child.getSystemId()));
                default -> {
                    Node element = result.add(Node.element(child.getNamespace(), child.getName()));
                    for (var attribute : child.getAttributes()) {
                        String prefix = attribute.getPrefix() == null ? "" : attribute.getPrefix() + ":";
                        element.addAttribute(prefix + attribute.getLocalName(), attribute.getValue());
                    }
                    element.children.addAll(convertHelium(child));
                    if (child.getTemplateContent() != null) {
                        element.templateContents = convertHelium(child.getTemplateContent());
                    }
                }
            }
        }
        return result.children;
    }

    // jsoup

    static List<Node> parseWithJsoup(String html, String context, String namespace) {
        if (context == null) return convertJsoup(org.jsoup.Jsoup.parse(html).childNodes());
        // Tag.valueOf knows which built-in elements contain only text, unlike the Tag constructor
        var tag = org.jsoup.parser.Tag.valueOf(context, namespace, org.jsoup.parser.ParseSettings.preserveCase);
        return convertJsoup(
            org.jsoup.parser.Parser.parseFragment(html, new org.jsoup.nodes.Element(tag, ""), ""));
    }

    static List<Node> convertJsoup(List<org.jsoup.nodes.Node> nodes) {
        Node result = new Node(Kind.ELEMENT, "");
        for (var node : nodes) {
            if (node instanceof org.jsoup.nodes.TextNode text) {
                result.addText(text.getWholeText());
            } else if (node instanceof org.jsoup.nodes.DataNode data) {
                result.addText(data.getWholeData());
            } else if (node instanceof org.jsoup.nodes.Comment comment) {
                result.add(new Node(Kind.COMMENT, comment.getData()));
            } else if (node instanceof org.jsoup.nodes.ProcessingInstruction pi) {
                result.add(new Node(Kind.PROCESSING_INSTRUCTION, pi.target() + " " + pi.data()));
            } else if (node instanceof org.jsoup.nodes.DocumentType doctype) {
                result.add(Node.doctype(doctype.name(), doctype.publicId(), doctype.systemId()));
            } else if (node instanceof org.jsoup.nodes.Element source) {
                Node element = result.add(Node.element(source.tag().namespace(), source.tag().name()));
                for (var attribute : source.attributes()) {
                    element.addAttribute(attribute.getKey(), attribute.getValue());
                }
                element.children.addAll(convertJsoup(source.childNodes()));
            } else {
                throw new IllegalStateException("Unexpected node: " + node.getClass());
            }
        }
        return result.children;
    }

    // Ksoup

    static List<Node> parseWithKsoup(String html, String context, String namespace) {
        if (context == null) return convertKsoup(com.fleeksoft.ksoup.Ksoup.INSTANCE.parse(html, "").childNodes());
        var tag = com.fleeksoft.ksoup.parser.Tag.Companion.valueOf(context, namespace,
            com.fleeksoft.ksoup.parser.ParseSettings.Companion.getPreserveCase());
        return convertKsoup(com.fleeksoft.ksoup.parser.Parser.Companion.htmlParser()
            .parseFragmentInput(html, new com.fleeksoft.ksoup.nodes.Element(tag, ""), ""));
    }

    static List<Node> convertKsoup(List<com.fleeksoft.ksoup.nodes.Node> nodes) {
        Node result = new Node(Kind.ELEMENT, "");
        for (var node : nodes) {
            if (node instanceof com.fleeksoft.ksoup.nodes.TextNode text) {
                result.addText(text.getWholeText());
            } else if (node instanceof com.fleeksoft.ksoup.nodes.DataNode data) {
                result.addText(data.getWholeData());
            } else if (node instanceof com.fleeksoft.ksoup.nodes.Comment comment) {
                result.add(new Node(Kind.COMMENT, comment.getData()));
            } else if (node instanceof com.fleeksoft.ksoup.nodes.XmlDeclaration declaration) {
                result.add(new Node(Kind.PROCESSING_INSTRUCTION, declaration.getWholeDeclaration()));
            } else if (node instanceof com.fleeksoft.ksoup.nodes.DocumentType doctype) {
                result.add(Node.doctype(doctype.name(), doctype.publicId(), doctype.systemId()));
            } else if (node instanceof com.fleeksoft.ksoup.nodes.Element source) {
                Node element = result.add(Node.element(source.tag().namespace(), source.tag().name()));
                for (var attribute : source.attributes()) {
                    element.addAttribute(attribute.getKey(), attribute.getValue());
                }
                element.children.addAll(convertKsoup(source.childNodes()));
            } else {
                throw new IllegalStateException("Unexpected node: " + node.getClass());
            }
        }
        return result.children;
    }

    // Validator.nu, through SAX: its DOM output can't hold every name and leaves out doctypes

    static List<Node> parseWithValidatorNu(String html, String context, String namespace) throws Exception {
        var allow = nu.validator.htmlparser.common.XmlViolationPolicy.ALLOW;
        var parser = new nu.validator.htmlparser.sax.HtmlParser(allow);
        parser.setScriptingEnabled(true);

        SaxTreeBuilder builder = new SaxTreeBuilder();
        parser.setContentHandler(builder);
        parser.setLexicalHandler(builder);
        parser.setErrorHandler(builder);
        InputSource input = new InputSource(new StringReader(html));
        if (context == null) parser.parse(input);
        else parser.parseFragment(input, context, namespace);
        return builder.root.children;
    }

    static class SaxTreeBuilder extends DefaultHandler2 {
        final Node root = new Node(Kind.ELEMENT, "");
        private final Deque<Node> open = new ArrayDeque<>(List.of(root));

        @Override
        public void startElement(String namespace, String name, String qualifiedName, Attributes attributes) {
            Node element = open.element().add(Node.element(namespace, name));
            for (int i = 0; i < attributes.getLength(); i++) {
                String attribute = attributes.getQName(i);
                element.addAttribute(attribute.isEmpty() ? attributes.getLocalName(i) : attribute,
                    attributes.getValue(i));
            }
            open.push(element);
        }

        @Override
        public void endElement(String namespace, String name, String qualifiedName) {
            open.pop();
        }

        @Override
        public void characters(char[] text, int start, int length) {
            open.element().addText(new String(text, start, length));
        }

        @Override
        public void ignorableWhitespace(char[] text, int start, int length) {
            characters(text, start, length);
        }

        @Override
        public void comment(char[] text, int start, int length) {
            open.element().add(new Node(Kind.COMMENT, new String(text, start, length)));
        }

        @Override
        public void startDTD(String name, String publicId, String systemId) {
            open.element().add(Node.doctype(name, publicId, systemId));
        }

        // Parse errors aren't compared
        @Override
        public void error(SAXParseException e) {
        }

        @Override
        public void fatalError(SAXParseException e) {
        }
    }
}
