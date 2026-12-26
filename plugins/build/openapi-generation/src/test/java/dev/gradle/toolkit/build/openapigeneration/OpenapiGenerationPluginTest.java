package dev.gradle.toolkit.build.openapigeneration;

import dev.gradle.toolkit.testsupport.TestBuild;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenapiGenerationPluginTest {
    private static final String DEPENDENCIES = """
            java { toolchain { languageVersion = JavaLanguageVersion.of(21) } }
            dependencies {
                implementation platform('org.springframework.boot:spring-boot-dependencies:4.2.1')
                implementation 'org.springframework.boot:spring-boot-starter-webmvc'
                implementation 'org.springframework.boot:spring-boot-starter-validation'
                implementation 'org.springframework.boot:spring-boot-starter-restclient'
            }
            """;
    private static final String SERVER = """
            openapiGeneration {
                servers { orders { basePackage = 'demo.orders' } }
            }
            """;
    private static final String DOCUMENT = """
            openapi: 3.0.3
            info: { title: Orders, version: 1.0.0 }
            paths:
              /orders:
                post:
                  tags: [Orders]
                  operationId: createOrder
                  requestBody:
                    required: true
                    content: { application/json: { schema: { $ref: '#/components/schemas/NewOrder' } } }
                  responses:
                    '201':
                      description: Created
                      content: { application/json: { schema: { $ref: 'types.yaml#/Order' } } }
            components:
              schemas:
                NewOrder:
                  type: object
                  required: [item]
                  properties:
                    item: { type: string, minLength: 2 }
                    price: { type: number }
            """;
    private static final String TYPES = """
            Order:
              type: object
              required: [id]
              properties:
                id: { type: string }
                item: { type: string }
                createdAt: { type: string, format: date-time }
            """;
    private static final String CONTROLLER = """
            package demo;

            import demo.orders.api.OrdersApi;
            import demo.orders.model.NewOrder;
            import demo.orders.model.Order;
            import java.time.OffsetDateTime;
            import org.springframework.http.ResponseEntity;
            import org.springframework.web.bind.annotation.RestController;

            /** Offers the orders API. */
            @RestController
            public class OrdersController implements OrdersApi {
                @Override
                public ResponseEntity<Order> createOrder(NewOrder newOrder) {
                    return ResponseEntity.status(201).body(
                        new Order("7", newOrder.item(), OffsetDateTime.parse("2026-12-27T10:00:00Z")));
                }
            }
            """;

    @TempDir
    Path dir;

    private TestBuild project(String plugins, String script) {
        return TestBuild.in(dir).apply(plugins, script)
                .file("src/main/openapi/orders.yaml", DOCUMENT).file("src/main/openapi/types.yaml", TYPES);
    }

    @Test
    void clientCallsServer() {
        TestBuild build = project("openapi-generation,core:application", DEPENDENCIES + """
                openapiGeneration {
                    servers { orders { basePackage = 'demo.orders' } }
                    clients {
                        shop {
                            document = file('src/main/openapi/orders.yaml')
                            basePackage = 'demo.shop'
                        }
                    }
                }
                application { mainClass = 'demo.App' }
                """).file("src/main/java/demo/OrdersController.java", CONTROLLER)
                .file("src/main/java/demo/ShopClient.java", """
                        package demo;

                        import demo.shop.config.HttpInterfacesAbstractConfigurator;
                        import org.springframework.beans.factory.annotation.Value;
                        import org.springframework.context.annotation.Configuration;
                        import org.springframework.context.annotation.Lazy;
                        import org.springframework.web.client.RestClient;

                        @Lazy
                        @Configuration
                        public class ShopClient extends HttpInterfacesAbstractConfigurator {
                            ShopClient(RestClient.Builder builder, @Value("${local.server.port}") int port) {
                                super(builder.baseUrl("http://localhost:" + port).build());
                            }
                        }
                        """)
                .file("src/main/java/demo/App.java", """
                        package demo;

                        import demo.shop.model.NewOrder;
                        import java.math.BigDecimal;
                        import org.springframework.boot.SpringApplication;
                        import org.springframework.boot.autoconfigure.SpringBootApplication;
                        import org.springframework.web.client.HttpClientErrorException;

                        @SpringBootApplication
                        public class App {
                            public static void main(String[] args) {
                                try (var context = SpringApplication.run(App.class, "--server.port=0")) {
                                    var shop = context.getBean(demo.shop.api.OrdersApi.class);
                                    var reply = shop.createOrder(new NewOrder("tea", BigDecimal.TEN));
                                    System.out.println("reply=" + reply.getStatusCode().value() + " " + reply.getBody());
                                    try {
                                        shop.createOrder(new NewOrder("x", null));
                                    } catch (HttpClientErrorException e) {
                                        System.out.println("refused=" + e.getStatusCode().value());
                                    }
                                }
                            }
                        }
                        """);
        String output = build.run("run").getOutput();
        assertTrue(output.contains("reply=201 Order[id=7, item=tea, createdAt=2026-12-27T10:00Z]"), output);
        assertTrue(output.contains("refused=400"), output);
        var again = build.runReusingCache("compileJava");
        assertEquals(TaskOutcome.UP_TO_DATE, again.task(":generateOrdersServer").getOutcome());
        assertEquals(TaskOutcome.UP_TO_DATE, again.task(":generateShopClient").getOutcome());
        assertFalse(Files.exists(dir.resolve("src/main/java/demo/orders")));
    }

    @Test
    void followsTheDocument() {
        TestBuild build = project("openapi-generation,core:java", DEPENDENCIES + SERVER)
                .file("src/main/java/demo/OrdersController.java", CONTROLLER);
        build.run("compileJava");
        Path newOrder = dir.resolve("build/classes/java/main/demo/orders/model/NewOrder.class");
        assertTrue(Files.exists(newOrder));

        // A referenced file
        build.file("src/main/openapi/types.yaml", TYPES + "    note: { type: string }\n");
        String output = build.fail("compileJava").getOutput();
        assertTrue(output.contains("OrdersController.java"), output);
        build.file("src/main/openapi/types.yaml", TYPES);

        // One more operation
        build.file("src/main/openapi/orders.yaml", DOCUMENT.replace("components:", """
                  /orders/{id}:
                    delete:
                      tags: [Orders]
                      operationId: deleteOrder
                      parameters: [{ name: id, in: path, required: true, schema: { type: string } }]
                      responses: { '204': { description: Deleted } }
                components:"""));
        output = build.fail("compileJava").getOutput();
        assertTrue(output.contains("deleteOrder"), output);

        // One model less
        build.file("src/main/openapi/orders.yaml", DOCUMENT.replace("NewOrder", "Purchase"))
                .file("src/main/java/demo/OrdersController.java", CONTROLLER.replace("NewOrder", "Purchase"));
        build.run("compileJava");
        assertFalse(Files.exists(newOrder));
        assertTrue(Files.exists(newOrder.resolveSibling("Purchase.class")));
    }

    @Test
    void namesTheProblem() {
        TestBuild build = project("openapi-generation,core:java", DEPENDENCIES + SERVER);
        build.file("src/main/openapi/orders.yaml", "openapi: 3.0.3\ninfo: { title: Orders }\npaths: {}\n");
        String output = build.fail("compileJava").getOutput();
        assertTrue(output.contains("generateOrdersServer") && output.contains("info.version is missing"), output);

        build.apply("openapi-generation,core:java", SERVER.replace("orders {", "missing {"));
        output = build.fail("compileJava").getOutput();
        assertTrue(output.contains("generateMissingServer") && output.contains("src/main/openapi/missing.yaml"), output);

        build.apply("openapi-generation,core:java", "openapiGeneration { clients { orders { } } }");
        output = build.fail("help").getOutput();
        assertTrue(output.contains("openapiGeneration.clients.orders.basePackage is not set"), output);

        build.apply("openapi-generation,core:java", SERVER.replace("demo.orders", "demo-orders"));
        output = build.fail("help").getOutput();
        assertTrue(output.contains("'demo-orders', which is not a Java package"), output);

        build.apply("openapi-generation,core:java", SERVER + SERVER.replace("servers", "clients"));
        output = build.fail("help").getOutput();
        assertTrue(output.contains("openapiGeneration.servers.orders and openapiGeneration.clients.orders "
                + "have the same basePackage 'demo.orders'"), output);

        build.apply("openapi-generation,core:java", SERVER.replace("'demo.orders'",
                "'demo.orders'; options = [apiPackage: 'demo']"));
        output = build.fail("help").getOutput();
        assertTrue(output.contains("options must not contain 'apiPackage'"), output);
    }

    @Test
    void warnsWithoutEffect() {
        String output = TestBuild.in(dir).apply("openapi-generation,core:java", "").run("help").getOutput();
        assertTrue(output.contains("openapi-generation has no effect in root project 'consumer', "
                + "because it has no server or client."), output);
        output = TestBuild.in(dir).apply("openapi-generation", SERVER).run("help").getOutput();
        assertTrue(output.contains("because it has no Java plugin."), output);
        output = TestBuild.in(dir).apply("openapi-generation,core:java", SERVER).run("help").getOutput();
        assertFalse(output.contains("has no effect"), output);
    }

    @Test
    void checksOnlyTheProjectsOwnCode() {
        TestBuild build = project("spring-boot-service-application,openapi-generation,license-header", DEPENDENCIES + """
                dependencies { testImplementation 'org.springframework.boot:spring-boot-starter-test' }
                testCoverage { minimumLineCoverage = 1.0 }
                licenseHeader { header = '/* Mine */' }
                """ + SERVER).file("src/main/java/demo/OrdersController.java", "/* Mine */\n" + CONTROLLER)
                .file("src/test/java/demo/OrdersControllerTest.java", """
                        /* Mine */
                        package demo;

                        import static org.junit.jupiter.api.Assertions.assertEquals;

                        import demo.orders.model.NewOrder;
                        import org.junit.jupiter.api.Test;

                        class OrdersControllerTest {
                            @Test
                            void createsOrder() {
                                var reply = new OrdersController().createOrder(new NewOrder("tea", null));
                                assertEquals("tea", reply.getBody().item());
                            }
                        }
                        """);
        String output = build.runReusingCache("check").getOutput();
        assertFalse(output.contains("needed for analysis were missing"), output);
        String coverage = build.read("build/reports/jacoco/test/jacocoTestReport.xml");
        assertTrue(coverage.contains("demo/OrdersController") && !coverage.contains("class name=\"demo/orders/"), coverage);

        build.file("src/main/java/demo/Bad.java", """
                package demo;

                import java.util.List;

                /** Breaks a rule of every tool. */
                public class Bad {
                    /** Compares wrongly. */
                    public boolean isTea(String item) {
                        try {
                            return item == "tea";
                        } catch (IllegalStateException e) {
                        }
                        return false;
                    }
                }
                """);
        output = build.fail("check", "--continue").getOutput();
        for (String task : new String[]{"checkstyleMain", "pmdMain", "spotbugsMain", "spotlessJavaCheck",
            "jacocoTestCoverageVerification"}) {
            assertTrue(output.contains("Execution failed for task ':" + task + "'"), task + output);
        }
    }

    @Test
    void buildsLibraryWithOnlyGeneratedCode() {
        TestBuild build = project("spring-boot-service-library,openapi-generation", DEPENDENCIES
                + SERVER.replace("servers", "clients"));
        assertEquals(TaskOutcome.SKIPPED, build.runReusingCache("build").task(":spotbugsMain").getOutcome());
        assertTrue(Files.exists(dir.resolve("build/libs/consumer.jar")));
    }

    @Test
    void readmeExamplesCompile() throws IOException {
        TestBuild build = TestBuild.in(dir);
        Matcher blocks = Pattern.compile("```(groovy|java)\n(.*?)```", Pattern.DOTALL)
                .matcher(Files.readString(Path.of("README.md")));
        while (blocks.find()) {
            Matcher type = Pattern.compile("public class (\\w+)").matcher(blocks.group(2));
            build.file(type.find() ? "src/main/java/com/example/" + type.group(1) + ".java" : "build.gradle",
                    blocks.group(2));
        }
        String document = DOCUMENT.replace("types.yaml#/Order", "#/components/schemas/Order") + """
                    Order:
                      type: object
                      properties: { id: { type: string }, item: { type: string } }
                """;
        build.file("src/main/openapi/orders.yaml", document)
                .file("src/main/openapi/payments.yaml", document.replace("tags: [Orders]", "tags: [Payments]"));
        build.run("compileJava");
        for (String name : new String[]{"OrdersController", "PaymentsClient", "payments/api/PaymentsApi"}) {
            assertTrue(Files.exists(dir.resolve("build/classes/java/main/com/example/" + name + ".class")), name);
        }
    }
}
