# openapi-generation

Generates Java code for Spring Boot from OpenAPI documents: interfaces for the APIs that a project offers, and clients
for the APIs that it calls.

- **Plugin ID:** `dev.gradle.toolkit.openapi-generation` (the prefix is `toolkitGroup` in `gradle.properties`)
- **Module type:** Wrapper/convention plugin
- **Builds on:** OpenAPI Generator 7.28.0, generator `spring`
- **Status:** implemented; not yet validated against a compatibility matrix or released
- **Supported versions:** Spring Boot 4 with Jackson 3; else see
  [compatibility](../../../docs/java-and-gradle-compatibility.md)

## Usage

```groovy
plugins {
    id 'dev.gradle.toolkit.spring-boot-service-application'
    id 'dev.gradle.toolkit.openapi-generation'
}

openapiGeneration {
    servers {
        orders { basePackage = 'com.example.orders' }       // reads src/main/openapi/orders.yaml
    }
    clients {
        payments { basePackage = 'com.example.payments' }   // reads src/main/openapi/payments.yaml
    }
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-webmvc'       // for servers
    implementation 'org.springframework.boot:spring-boot-starter-validation'   // for servers
    implementation 'org.springframework.boot:spring-boot-starter-restclient'   // for clients
}
```

`./gradlew compileJava` generates the code into `build/generated/openapi` and compiles it with the project. Do not
commit it.

### Server

There is one interface for each tag of the document. Implement it in a controller:

```java
package com.example;

import com.example.orders.api.OrdersApi;
import com.example.orders.model.NewOrder;
import com.example.orders.model.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrdersController implements OrdersApi {
    @Override
    public ResponseEntity<Order> createOrder(NewOrder newOrder) {
        return ResponseEntity.status(201).body(new Order("7", newOrder.item()));
    }
}
```

Paths, JSON and validation come from the interface. If the document gets another operation, the controller no longer
compiles until it implements it.

### Client

Extend the generated configuration to set the address, and authentication if needed:

```java
package com.example;

import com.example.payments.config.HttpInterfacesAbstractConfigurator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class PaymentsClient extends HttpInterfacesAbstractConfigurator {
    PaymentsClient(RestClient.Builder builder, @Value("${payments.url}") String url) {
        super(builder.baseUrl(url).build());
    }
}
```

Then inject the interface, such as `com.example.payments.api.PaymentsApi`, and call its methods.

## Configuration

Each entry in `servers` and `clients` has:

| Property      | Type          | Default                        | Meaning                                                                  |
|---------------|---------------|--------------------------------|--------------------------------------------------------------------------|
| `basePackage` | String        | none, required                 | The code goes into its packages `api`, `model` and `config`. Use each only once |
| `document`    | File          | `src/main/openapi/<name>.yaml` | The OpenAPI document, YAML or JSON                                       |
| `options`     | Map of String | empty                          | More [options](https://openapi-generator.tech/docs/generators/spring) of the generator |

By default, models are records, there are no Swagger annotations, and no library besides Spring is needed.

## Tasks

| Task                   | What it does                                                             |
|------------------------|--------------------------------------------------------------------------|
| `generate<Name>Server` | Generates a server into `build/generated/openapi/<name>-server`          |
| `generate<Name>Client` | Generates a client into `build/generated/openapi/<name>-client`          |

They run again if the document, or a YAML or JSON file in or below its directory, changes.

## With OpenSpec

The plugin reads OpenAPI documents, not the Markdown of OpenSpec: prose does not define paths, types and status codes
exactly enough. Use both like this:

1. Describe the behaviour in an OpenSpec change.
2. Write or change the OpenAPI document as one of its tasks, by hand or with an AI agent, and review it.
3. Build. The compiler shows which controllers have to follow.

Keep the document in `src/main/openapi`, not in the OpenSpec change, because changes are archived.

## Limits and prerequisites

- It needs a Java plugin. Without one, or without a server or client, the build shows a warning.
- It does not add dependencies; see the example for what the code needs.
- `code-quality`, `static-analysis`, `test-coverage` and `license-header` leave the generated code out. SpotBugs and
  JaCoCo do so by package, so keep your own classes out of the packages `api`, `model` and `config` in a `basePackage`.
- Javadoc includes the generated code, so `apiDocumentation { failOnWarning = true }` fails for its missing comments.
- A change behind a `$ref` to a URL is not noticed. Keep a copy in the repository.
- A field that is `null` and one that is absent look the same. If a PATCH needs the difference, set
  `options = [openApiNullable: 'true']` and add `org.openapitools:jackson-databind-nullable`.
- Spring Boot 3, WebFlux servers and Kotlin are not covered.
