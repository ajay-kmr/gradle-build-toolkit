# Design

## Context

See proposal.md for the motivation. The toolkit prefers wrapping mature tools, needs the configuration cache, and keeps
upstream types out of its API.

A throwaway build with Gradle 9.9.4, Java 21, Spring Boot 4.2.1 and OpenAPI Generator 7.28.0 showed:

- Server interfaces and an HTTP interface client, both with records, generate and compile together.
- The configuration cache is reused, and an unchanged generation is up to date.
- After a schema and a tag were renamed, their old classes stayed, unless `cleanupOutput` was set.

It did not start an application, and did not run Checkstyle, PMD, SpotBugs or JaCoCo.

## Goals / Non-Goals

**Goals:** a typed configuration with few settings; defaults that fit the toolkit's Spring Boot version.

**Non-Goals:**

- Reading OpenSpec Markdown, or calling an AI.
- Writing an OpenAPI document from existing controllers.
- Spring Boot 3, WebFlux servers, Kotlin, and publishing client JARs.

## Decisions

### Wrap the OpenAPI Generator Gradle plugin

Strategy `EXISTING_PLUGIN_WRAPPER`, category `build`. We register its `GenerateTask` ourselves and do not apply the
upstream plugin, because it adds tasks for a single document. *Alternatives:* running the CLI in a process needs its own
download and inputs; an own generator would repeat a mature tool.

The version is 7.28.0, the newest Gradle plugin on the plugin portal. 7.29.0 exists only as a library so far.

### Configuration

```groovy
openapiGeneration {
    servers {
        orders { basePackage = 'com.example.orders' }
    }
    clients {
        payments {
            document = file('contracts/payments.yaml')
            basePackage = 'com.example.payments'
        }
    }
}
```

| Property      | Default                        | Meaning                                                 |
|---------------|--------------------------------|---------------------------------------------------------|
| `document`    | `src/main/openapi/<name>.yaml` | The OpenAPI document, YAML or JSON                      |
| `basePackage` | none, required                 | Code goes into its packages `api`, `model` and `config` |
| `options`     | empty                          | More options of the upstream `spring` generator         |

`document` can point into `openspec/`, but the default is next to the sources: the contract is an input of the build and
must stay when an OpenSpec change is archived. `options` is the way out for rare needs, not the main configuration.

Tasks are `generate<Name>Server` and `generate<Name>Client`. They write to `build/generated/openapi/<name>-server` and
`-client`.

### What is generated

| Choice                                                 | Reason                                                         |
|--------------------------------------------------------|----------------------------------------------------------------|
| Server: `interfaceOnly`, no default methods            | A missing operation fails compilation instead of returning 501 |
| Client: `spring-http-interface`                        | Part of Spring, so no Feign or other client library            |
| Models: records                                        | Unchangeable, and no Lombok                                    |
| Spring Boot 4 and Jackson 3                            | What the toolkit's conventions use                             |
| No Swagger annotations, no `jackson-databind-nullable` | No extra dependencies                                          |
| One interface for each tag                             | Predictable names                                              |
| No timestamps; output is cleaned first                 | Reproducible; no classes of removed operations                 |

Without `jackson-databind-nullable`, a field that is `null` and one that is absent look the same. A PATCH that needs the
difference can set `openApiNullable` in `options` and add the library.

### Dependencies stay with the consumer

A server needs `spring-boot-starter-webmvc` and `spring-boot-starter-validation`; a client needs
`spring-boot-starter-restclient`. The README lists them. The plugin does not add them, so it does not decide versions.

### Generated code joins the main source set

Checkstyle and PMD exclude the generated directory. SpotBugs and JaCoCo see only classes, so they exclude the generated
packages `api`, `model` and `config` below each `basePackage`. SpotBugs is skipped if no other class is left, because it
fails without classes. `license-header` itself leaves out `build/generated`: Spotless chooses its files too late for
another plugin to change them reliably, and no generated source needs a header. A controller must therefore not be in
one of these
packages; the README says so. *Alternative:* a source set of its own. The checks would then skip it by themselves, but
JARs, source JARs and dependent projects would each need extra wiring.

### Referenced files are inputs

The upstream task tracks only the main document. We add the YAML and JSON files in and below its directory as inputs, so
that a change in a file behind a `$ref` generates again. References to URLs are not tracked; the README advises against
them.

## Risks / Trade-offs

- [Excluding packages hides own code placed there] → Documented, and only these three packages.
- [An upgrade of the generator changes the code] → The version is fixed in the version catalog, and tests compile and
  run
  the result.
- [The generator adds a large set of libraries to the build classpath] → Only for projects that apply the plugin.
- [The pending change `spring-boot-service-library` sets the catalog to 58 modules] → Archive it before this one.
