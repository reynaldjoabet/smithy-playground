# The Smithy ecosystem

The earlier pages followed one model through Go and Java. This page covers the rest of the [smithy-lang](https://github.com/smithy-lang) organization: the core project every generator builds on, the build tooling, and generators for Rust, Kotlin, Swift, TypeScript, Python, Ruby and PHP. The next page, [the protocol stack](protocol-stack.md), explains how protocols, codecs, auth and transports fit together inside any of those runtimes.

The repositories were read on 2026-11-26.

## How the pieces connect

```text
┌──────────────────────────────────────────────────────────────────────────────────────────────────┐
│ smithy: the IDL and its Java libraries: smithy-model (parse, validate), smithy-build             │
│ (projections, plugins), smithy-cli, smithy-codegen-core, trait packages (smithy-aws-traits,      │
│ smithy-protocol-traits, smithy-rules-engine, smithy-waiters), and the shared protocol test       │
│ suites                                                                                           │
└──────────────────────────────────────────────────────────────────────────────────────────────────┘
                        │                                                  │
                        ▼                                                  ▼
┌───────────────────────────────────────────────┐  ┌───────────────────────────────────────────────┐
│ Smithy CLI: smithy build, smithy validate,    │  │ smithy-gradle-plugin: smithy-base, smithy-jar │
│ smithy init. setup-smithy-cli installs it on  │  │ and smithy-trait-package plugins; a           │
│ GitHub Actions runners                        │  │ smithyBuild task inside Gradle builds         │
└───────────────────────────────────────────────┘  └───────────────────────────────────────────────┘
                        ▼                                                  ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────────┐
│ smithy-build: assemble and validate the model, apply each projection's transforms, then run the  │
│ projection's plugins                                                                             │
└──────────────────────────────────────────────────────────────────────────────────────────────────┘
                │                                 │                                 │
                ▼                                 ▼                                 ▼
┌──────────────────────────────┐  ┌──────────────────────────────┐  ┌──────────────────────────────┐
│ JVM plugin in the same       │  │ run:: plugin, a separate     │  │ Native generator reading the │
│ process: go-codegen,         │  │ process that gets the model  │  │ JSON AST (a file or stdin):  │
│ java-codegen,                │  │ on stdin: smithy-ruby        │  │ smithy-php-codegen, the      │
│ rust-client-codegen,         │  │ (smithy-ruby smith client)   │  │ smithy-python CLI,           │
│ kotlin-codegen,              │  │                              │  │ smithy-swift's               │
│ swift-codegen,               │  │                              │  │ SmithyCodegenCLI             │
│ typescript-client-codegen,   │  │                              │  │                              │
│ python-client-codegen        │  │                              │  │                              │
└──────────────────────────────┘  └──────────────────────────────┘  └──────────────────────────────┘
                ▼                                 ▼                                 ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────────┐
│ Generated code (types, schemas, clients, servers) depending on that language's runtime:          │
│ smithy-go, smithy-java, smithy-rs crates, smithy-kotlin, smithy-swift, @smithy/* npm packages,   │
│ smithy-python packages, smithy/* Composer packages (smithy-php-*), smithy-ruby gems              │
└──────────────────────────────────────────────────────────────────────────────────────────────────┘
```

There are three kinds of repository:

1. **The foundation**: [smithy](#smithy), which defines the language and the shared Java libraries.
2. **Build tooling** that runs those libraries: the Smithy CLI, [smithy-gradle-plugin](#smithy-gradle-plugin) and [setup-smithy-cli](#setup-smithy-cli).
3. **One generator and one runtime per language.** The generator turns a model into source code; the runtime is the library that source code calls at run time. For PHP, the runtime is also published as [nine separate packages](#smithy-php-and-its-nine-packages).

## smithy

[smithy-lang/smithy](https://github.com/smithy-lang/smithy) (version 1.75.1) is the Smithy project itself: the IDL specification, the documentation at smithy.io, and the Java libraries everyone else depends on. Its modules fall into groups:

| Group | Modules | What they do |
|---|---|---|
| The model | `smithy-model`, `smithy-syntax`, `smithy-utils` | Parse IDL and JSON AST into a `Model`, run validators, query with selectors; `smithy-syntax` is the parse tree and formatter. |
| Building | `smithy-build`, `smithy-cli`, `smithy-bom` | `smithy-build` reads `smithy-build.json`, applies projections and runs plugins; `smithy-cli` is the `smithy` command (`build`, `validate`, `select`, `diff`, `format`, `init`, `ast`, `lock`, `migrate`, `clean`, `warmup`). |
| Writing generators | `smithy-codegen-core`, `smithy-trait-codegen` | `SymbolProvider`, writers, `CodegenDirector` and the directed-codegen interfaces that smithy-java, smithy-rs, smithy-kotlin and others build on; `smithy-trait-codegen` generates Java classes for custom traits. |
| Traits | `smithy-aws-traits`, `smithy-protocol-traits`, `smithy-aws-iam-traits`, `smithy-waiters`, `smithy-rules-engine`, `smithy-aws-endpoints`, `smithy-smoke-test-traits`, `smithy-contract-traits`, `smithy-mqtt-traits`, `smithy-aws-cloudformation-traits`, `smithy-aws-apigateway-traits`, `smithy-openapi-traits`, `smithy-validation-model` | Trait definitions and their Java classes. `aws.protocols#awsJson1_0`, `restJson1`, `restXml`, `awsQuery` and `ec2Query` are in `smithy-aws-traits`. `smithy.protocols#rpcv2Cbor` and `rpcv2Json` are in `smithy-protocol-traits`. Endpoint rule sets and the BDD form are in `smithy-rules-engine`. |
| Testing | `smithy-protocol-test-traits`, `smithy-protocol-tests`, `smithy-aws-protocol-tests`, `smithy-rules-engine-tests`, `smithy-jmespath-tests` | `@httpRequestTests` and `@httpResponseTests`, and the shared test models every generator runs (see [the protocol stack](protocol-stack.md#one-test-suite-for-every-language)). |
| Conversions | `smithy-openapi`, `smithy-jsonschema`, `smithy-aws-apigateway-openapi`, `smithy-aws-cloudformation`, `smithy-docgen` | Smithy to OpenAPI, JSON Schema, API Gateway, CloudFormation resource schemas, and documentation sites. |
| Analysis | `smithy-diff`, `smithy-linters`, `smithy-jmespath`, `smithy-model-jmespath` | Backward-compatibility checks between model versions, extra validators, and JMESPath (used by waiters and paginators). |

Each module is a separate library on Maven Central, under the group `software.amazon.smithy`. They all come from the one repository and are released together at the same version, so a project depends only on the modules it needs ([build.sbt](../../build.sbt) lists them one by one). Each module depends only on the modules below it. Dependencies for the core modules, from each module's published `.pom` at 1.75.1:

| Library | What it does | Depends on |
|---|---|---|
| `smithy-utils` | shared helpers | — |
| `smithy-jmespath` | JMESPath parser | utils |
| `smithy-model` | parses IDL and JSON into a `Model`, validates it, holds the shape and trait types | utils, jmespath |
| `smithy-build` | reads `smithy-build.json` and runs projections (filter or transform the model) and plugins | model, utils |
| `smithy-codegen-core` | base for code generators: `SymbolProvider`, `CodegenDirector`, writers | model, build, utils |
| `smithy-cli` | the `smithy` command (`build`, `validate`, `diff`, `format`) | model, build, diff, syntax |

So `smithy-model` works on its own: load a model, validate it and walk its shapes. `smithy-build` adds projections and plugins on top of it. Each trait package adds trait definitions and their validators to `smithy-model`. Putting one on the classpath is enough for its traits to be recognised when a model is loaded.

### The trait packages

Every trait package reaches `smithy-model`, most of them directly. These are the dependencies each one's published `.pom` lists at 1.75.1:

| Trait package | Depends on |
|---|---|
| `smithy-protocol-traits` | model, utils |
| `smithy-mqtt-traits` | model, utils |
| `smithy-protocol-test-traits` | model |
| `smithy-aws-cloudformation-traits` | model |
| `smithy-smoke-test-traits` | model |
| `smithy-aws-traits` | model, diff, protocol-traits |
| `smithy-waiters` | model, jmespath, model-jmespath |
| `smithy-rules-engine` | model, build, utils, jmespath, model-jmespath |
| `smithy-aws-endpoints` | model, utils, aws-traits, diff, rules-engine |
| `smithy-aws-iam-traits` | aws-traits only, so it gets model through it |
| `smithy-contract-traits` | model-jmespath only, which depends on model |
| `smithy-validation-model` | smithy-cli, which depends on model |

They need `smithy-model` because each plugs into it, and `smithy-model` never refers to them. Taking the `smithy-waiters` jar as an example, it contains three things:

- `META-INF/smithy/waiters.smithy` and `META-INF/smithy/manifest`: the trait definitions, written in Smithy. The model assembler finds them through the manifest and loads them with your model.
- `META-INF/services/software.amazon.smithy.model.traits.TraitService`: registers the Java classes for the traits, such as `WaitableTrait`. `smithy-model` finds them with `ServiceLoader`.
- `META-INF/services/software.amazon.smithy.model.validation.Validator`: registers the extra validators that check the traits are used correctly.

All three hook into interfaces defined in `smithy-model`.

Each package has two kinds of name: the Smithy namespace its traits live in, and the Java packages of its classes. A model refers to a trait through its namespace (`use smithy.waiters#waitable`), and Java code through its class (`software.amazon.smithy.waiters.WaitableTrait`). These names are from the 1.75.1 jars: the class files, and the `namespace` line of each `.smithy` file under `META-INF/smithy/`.

| Library | Smithy namespace | Java packages (`software.amazon.smithy.` omitted) |
|---|---|---|
| `smithy-protocol-traits` | `smithy.protocols` | `protocol.traits` |
| `smithy-mqtt-traits` | `smithy.mqtt` | `mqtt.traits`, `mqtt.traits.validators` |
| `smithy-protocol-test-traits` | `smithy.test` | `protocoltests.traits`, `protocoltests.traits.eventstream` |
| `smithy-smoke-test-traits` | `smithy.test` | `smoketests.traits` |
| `smithy-aws-cloudformation-traits` | `aws.cloudformation` | `aws.cloudformation.traits` |
| `smithy-aws-traits` | `aws.api`, `aws.auth`, `aws.customizations`, `aws.protocols` | `aws.traits`, plus `.auth`, `.auth.diff`, `.clientendpointdiscovery`, `.customizations`, `.protocols`, `.tagging` |
| `smithy-aws-iam-traits` | `aws.iam` | `aws.iam.traits` |
| `smithy-waiters` | `smithy.waiters` | `waiters` |
| `smithy-rules-engine` | `smithy.rules` | `rulesengine`, plus `.traits`, `.validators`, `.transforms`, `.analysis`, `.logic` (`.bdd`, `.cfg`), and `.language` (with `.syntax`, `.evaluation` and `.error` beneath it): 19 packages in all |
| `smithy-aws-endpoints` | `aws.endpoints` | `rulesengine.aws`, plus `.traits`, `.validators`, `.transforms`, `.diff`, `.s3`, `.language.functions`, `.language.functions.partition` |
| `smithy-contract-traits` | `smithy.contracts` | `contracts` |
| `smithy-validation-model` | `smithy.framework` | none |

- **Two jars share `smithy.test`.** The protocol test traits (`@httpRequestTests` and the like) and the smoke-test trait (`@smokeTests`) are in different jars but the same Smithy namespace.
- **`smithy-validation-model` contains no Java code.** It only holds Smithy shapes: the `smithy.framework#ValidationException` error used by server generators.
- **`smithy-aws-endpoints` reuses the rules-engine package name.** Its classes live under `rulesengine.aws`, extending `smithy-rules-engine` with AWS functions (`aws.partition`, `aws.parseArn`) and S3-specific rules.
- **The AWS protocol traits are in `smithy-aws-traits`.** `awsJson1_0`, `restJson1` and the other AWS protocols are under `aws.protocols`. The protocol-neutral `rpcv2Cbor` and `rpcv2Json` are in `smithy-protocol-traits` instead.

### Every library on Maven Central

All 38 libraries the repository publishes, as `software.amazon.smithy:<artifact>:1.75.1`. The descriptions are shortened from each `.pom`'s `<description>`, and the dependencies are the `.pom`'s compile-scope ones. To keep the versions in step, import `smithy-bom` instead of repeating the version.

| Group | Artifact | What it does | Depends on (`smithy-` omitted) |
|---|---|---|---|
| The model | `smithy-utils` | Utility classes and interfaces shared by the other modules | — |
| The model | `smithy-jmespath` | A standalone JMESPath parser | utils |
| The model | `smithy-model` | Loads, validates, traverses, changes and serializes a Smithy model | utils, jmespath |
| The model | `smithy-model-jmespath` | Applies JMESPath to the core Smithy model | model, jmespath |
| The model | `smithy-syntax` | Parse tree and formatter for Smithy models | model, utils |
| Building | `smithy-build` | Validates models, creates filtered projections and generates build artifacts | utils, model |
| Building | `smithy-cli` | The `smithy` command line interface | model, build, diff, syntax |
| Building | `smithy-bom` | Bill of materials (packaging `pom`): pins every module below to one version | all the modules in this table |
| Writing generators | `smithy-codegen-core` | Framework for generating clients, servers, documentation and other artifacts | utils, model, build |
| Writing generators | `smithy-trait-codegen` | Plugin that generates Java trait classes from Smithy models | codegen-core |
| Traits | `smithy-protocol-traits` | Smithy protocol traits (`rpcv2Cbor`, `rpcv2Json`) | utils, model |
| Traits | `smithy-aws-traits` | Traits and validators used by most AWS services, including the AWS protocols | diff, model, protocol-traits |
| Traits | `smithy-aws-iam-traits` | Traits and validators for IAM | aws-traits |
| Traits | `smithy-aws-cloudformation-traits` | Traits and validators for CloudFormation | model |
| Traits | `smithy-aws-apigateway-traits` | Traits and validators for API Gateway | aws-traits |
| Traits | `smithy-aws-endpoints` | AWS-specific endpoint rules functions and traits | aws-traits, diff, rules-engine, model, utils |
| Traits | `smithy-rules-engine` | The endpoint rules language and its traits | model, build, utils, jmespath, model-jmespath |
| Traits | `smithy-waiters` | Waiter traits | model, jmespath, model-jmespath |
| Traits | `smithy-mqtt-traits` | MQTT binding traits | utils, model |
| Traits | `smithy-contract-traits` | Traits for declaring contracts on models | model-jmespath |
| Traits | `smithy-openapi-traits` | Traits used when converting a model to OpenAPI | model |
| Traits | `smithy-validation-model` | Validation shapes for Smithy server SDKs (`smithy.framework#ValidationException`) | cli |
| Testing | `smithy-protocol-test-traits` | Protocol test traits (`@httpRequestTests`, `@httpResponseTests`) | model |
| Testing | `smithy-smoke-test-traits` | Smoke test traits | model |
| Testing | `smithy-aws-smoke-test-model` | Shapes AWS uses to model smoke tests | smoke-test-traits |
| Testing | `smithy-protocol-tests` | Protocol tests for the Smithy HTTP protocols | protocol-test-traits, protocol-traits, validation-model, cli |
| Testing | `smithy-aws-protocol-tests` | Protocol tests for the AWS HTTP protocols | aws-traits, protocol-test-traits, protocol-traits, validation-model, cli |
| Testing | `smithy-rules-engine-tests` | Tests for the rules engine language and traits | rules-engine, model, utils, cli |
| Testing | `smithy-jmespath-tests` | JMESPath compliance tests | jmespath, utils, and JUnit Jupiter (compile scope) |
| Testing | `smithy-benchmark-models` | Models used for benchmarks | aws-traits, protocol-test-traits, protocol-traits, rules-engine, aws-endpoints, cli |
| Conversions | `smithy-jsonschema` | Converts a Smithy model to JSON Schema | utils, model |
| Conversions | `smithy-openapi` | Converts a Smithy model to OpenAPI | model, build, jsonschema, aws-traits, openapi-traits, protocol-traits |
| Conversions | `smithy-aws-apigateway-openapi` | Converts the API Gateway traits when converting to OpenAPI 3 | aws-apigateway-traits, openapi |
| Conversions | `smithy-aws-cloudformation` | Converts Smithy resources to CloudFormation resource schemas | build, jsonschema, aws-cloudformation-traits, aws-iam-traits, aws-traits |
| Conversions | `smithy-docgen` | Generates API documentation from Smithy models | codegen-core, linters |
| Analysis | `smithy-diff` | Finds differences between two models and flags backward-incompatible ones | utils, model |
| Analysis | `smithy-linters` | Customizable linters declared in a model's metadata | model, utils |
| Other | `smithy-agent-skills` | Agent Skill files packaged as a versioned artifact; no code | — |

In sbt, a library is `"software.amazon.smithy" % "smithy-model" % "1.75.1"` ([build.sbt](../../build.sbt)). In Gradle it is `implementation("software.amazon.smithy:smithy-model:1.75.1")`, or `implementation(platform("software.amazon.smithy:smithy-bom:1.75.1"))` followed by unversioned artifacts.

## smithy-gradle-plugin

[smithy-lang/smithy-gradle-plugin](https://github.com/smithy-lang/smithy-gradle-plugin) (version 1.5.0) runs `smithy-build` inside a Gradle build. It provides three plugins:

| Plugin id | Use |
|---|---|
| `software.amazon.smithy.gradle.smithy-base` | Adds the `smithy` source set, the `smithyCli` and `smithyBuild` configurations, and a `smithyBuild` task. Other plugins apply it. |
| `software.amazon.smithy.gradle.smithy-jar` | Builds the models and puts them, with build metadata, into the project's `jar`, so the models travel as a Maven dependency. |
| `software.amazon.smithy.gradle.smithy-trait-package` | Sets up a Java library for custom traits, together with `smithy-trait-codegen`. |

All of them also add a `select` task: `./gradlew select --selector '[trait|trait]'`.

smithy-rs, smithy-swift and smithy-typescript apply it in their Gradle builds, and aws-sdk-go-v2's `codegen` build uses an older version (plugin id `software.amazon.smithy`). It lets one build compile a generator and run it on models: the generator is on the `smithyBuild` classpath, so `smithy-build` finds its plugin through `ServiceLoader`.

## setup-smithy-cli

[smithy-lang/setup-smithy-cli](https://github.com/smithy-lang/setup-smithy-cli) is a GitHub Action that installs the Smithy CLI on a runner, on Linux, macOS or Windows:

```yaml
steps:
  - uses: actions/checkout@v4
  - uses: smithy-lang/setup-smithy-cli@v1
    with:
      version: '1.75.1'            # optional; latest release if omitted
      config: smithy-build.json    # optional; used for Maven dependency caching
  - run: smithy build
```

It caches the CLI binary, and caches the Maven artifacts listed under `maven.dependencies` in `smithy-build.json`. That matters because the CLI downloads generator jars, such as `smithy-typescript-codegen` or `smithy-aws-traits`, from Maven on every build otherwise. The installed version is available as the `cli-version` output.

It's the CI counterpart of smithy-gradle-plugin: projects that build with the plain CLI (smithy-ruby, smithy-php, or a model-only repository like this playground) use the action; Gradle projects use the plugin.

### smithy-php and its nine packages

[smithy-lang/smithy-php](https://github.com/smithy-lang/smithy-php) is a developer-preview generator and runtime for PHP 8.2 or later. Like Ruby's, the **generator is written in its own language**: `vendor/bin/smithy-php-codegen model.json --namespace=... --output=...` reads a JSON AST, usually produced by `smithy build` with the built-in `model` plugin. It generates a client, input and output classes, enums, unions, exceptions and lazily initialized runtime schemas. `--operations=GetForecast,ListForecasts` limits a client to some operations and the shapes they need.

The monorepo's `src/` holds nine components. On every version tag, a GitHub workflow ([split.yml](https://github.com/smithy-lang/smithy-php/blob/main/.github/workflows/split.yml)) uses `git subtree split` to push each component to its own **read-only repository** with the same tag. Composer installs them from there. Issues and pull requests go to the monorepo.

| Repository | Composer package | Source directory | Requires | Role |
|---|---|---|---|---|
| [smithy-php-async](https://github.com/smithy-lang/smithy-php-async) | `smithy/async` | `src/Async` | `revolt/event-loop` | Fiber-based concurrency: `Async::all()`, `Async::map()` with bounded concurrency (default 25), and an event-loop contract. |
| [smithy-php-core](https://github.com/smithy-lang/smithy-php-core) | `smithy/core` | `src/Core` | nothing | Runtime `Schema`, shape contracts (`SerializableStructInterface`, `OperationInterface`, `ServiceInterface` …), documents, endpoint, retry and checksum types. |
| [smithy-php-codec](https://github.com/smithy-lang/smithy-php-codec) | `smithy/codec` | `src/Codec` | core, PSR-7 | Schema-driven serializers and deserializers for JSON, XML, CBOR and form URL encoding. Message bodies only. |
| [smithy-php-http](https://github.com/smithy-lang/smithy-php-http) | `smithy/http` | `src/Http` | async, core, PSR-7, PSR-18 | PSR-7 messages and a cURL client with fiber-aware concurrency, streaming, cancellation and response checksum validation. |
| [smithy-php-auth](https://github.com/smithy-lang/smithy-php-auth) | `smithy/auth` | `src/Auth` | core, http | Identities, caching identity resolvers, auth schemes and signers: bearer, anonymous, and SigV4 (with chunked streaming signatures) under `Aws/`. |
| [smithy-php-protocol](https://github.com/smithy-lang/smithy-php-protocol) | `smithy/protocol` | `src/Protocol` | codec, core, http | `ProtocolInterface`, `AbstractHttpBindingProtocol` (HTTP binding traits) and RPCv2 (CBOR and JSON). |
| [smithy-php-protocol-aws](https://github.com/smithy-lang/smithy-php-protocol-aws) | `smithy/protocol-aws` | `src/ProtocolAws` | protocol, codec, core, http | `AwsJson1_0Protocol`, `AwsJson1_1Protocol`, `RestJsonProtocol`, `RestXmlProtocol`, `AwsQueryProtocol`, `Ec2QueryProtocol`, and AWS error envelopes and metadata. |
| [smithy-php-client](https://github.com/smithy-lang/smithy-php-client) | `smithy/client` | `src/Client` | async, auth, core, http, protocol | `AbstractClient`, `ClientPipeline`, immutable `ClientConfig`, interceptors, plugins, retries, pagination, waiters, and a dynamic client. |
| [smithy-php-codegen](https://github.com/smithy-lang/smithy-php-codegen) | `smithy/codegen` (dev) | `src/Codegen` | client, core | The `smithy-php-codegen` generator. |

The `Requires` column is the clearest picture in the whole ecosystem of how the layers depend on each other:

- `core` depends on nothing.
- `codec` knows only `core` and PSR-7 streams; it never sees HTTP.
- `protocol` adds HTTP on top of codecs.
- `protocol-aws` extends `protocol`.
- `client` brings protocol, auth and HTTP together.
- Notably, `client` doesn't depend on `codec`; it reaches bodies only through a protocol.

As a graph, where each arrow points at a package's main dependency and each box lists all of them:

```text
┌────────────────────────────┐     ┌────────────────────────────┐
│ smithy/async               │     │ smithy/core                │
│ needs: revolt/event-loop   │     │ needs: nothing             │
└────────────────────────────┘     └────────────────────────────┘
              ▲                                  ▲
              │                                  │
┌─────────────┴──────────────┐     ┌─────────────┴──────────────┐
│ smithy/http                │     │ smithy/codec               │
│ needs: async, core, PSR-7, │     │ needs: core, PSR-7         │
│ PSR-18                     │     └────────────────────────────┘
└────────────────────────────┘                   ▲
              ▲                                  │
              │                                  │
┌─────────────┴──────────────┐     ┌─────────────┴──────────────┐     ┌────────────────────────────┐
│ smithy/auth                │     │ smithy/protocol            │     │ smithy/protocol-aws        │
│ needs: core, http          │     │ needs: codec, core, http   │◄────│ needs: protocol, codec,    │
└────────────────────────────┘     └────────────────────────────┘     │ core, http                 │
                                                 ▲                    └────────────────────────────┘
                                                 │
                                                 │
                                   ┌─────────────┴──────────────┐
                                   │ smithy/client              │
                                   │ needs: async, auth, core,  │
                                   │ http, protocol             │
                                   └────────────────────────────┘
                                                 ▲
                                                 │
                                   ┌─────────────┴──────────────┐
                                   │ smithy/codegen             │
                                   │ needs: client, core        │
                                   └────────────────────────────┘
```

The [protocol stack](protocol-stack.md) page explains each layer.

The [pet-store example](https://github.com/smithy-lang/smithy-php/tree/main/examples/pet-store) generates a client with `composer generate`, runs a local `rpcv2Cbor` server with `composer serve`, and calls it with `composer demo`.
