package dev.gradle.toolkit.testing.testreporting;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Totals over JUnit XML files.
 */
record TestSummary(int tests, int failed, int skipped, List<String> failures) {
    static TestSummary read(List<Path> files) throws IOException {
        int tests = 0;
        int skipped = 0;
        List<String> failures = new ArrayList<>();
        for (Path file : files) {
            NodeList cases = parse(file).getElementsByTagName("testcase");
            for (int i = 0; i < cases.getLength(); i++) {
                Element test = (Element) cases.item(i);
                tests++;
                if (test.getElementsByTagName("skipped").getLength() > 0) {
                    skipped++;
                } else if (test.getElementsByTagName("failure").getLength() > 0
                        || test.getElementsByTagName("error").getLength() > 0) {
                    failures.add(test.getAttribute("classname") + "." + test.getAttribute("name"));
                }
            }
        }
        return new TestSummary(tests, failures.size(), skipped, failures);
    }

    Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("tests", tests);
        map.put("passed", tests - failed - skipped);
        map.put("failed", failed);
        map.put("skipped", skipped);
        map.put("failures", failures);
        return map;
    }

    private static Element parse(Path file) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(file.toFile()).getDocumentElement();
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Cannot read test results " + file + ": " + e.getMessage(), e);
        }
    }
}
