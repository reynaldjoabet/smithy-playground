# Default protocol bundle

The `protocols` sbt project packages the four protocol dependencies together. Use `client` to include this bundle, or combine `clientRuntime` with individual projects from the table.

| Project | Smithy protocol traits |
| --- | --- |
| `awsJson` | awsJson1_0, awsJson1_1 |
| `awsQuery` | awsQuery |
| `restJson` | restJson1 |
| `rpcV2` | rpcv2Json, rpcv2Cbor |

Each artifact registers its factories under `META-INF/services/smithy.scala.runtime.protocols.ProtocolProvider`. Merge these descriptors when building an assembly. The registry rejects duplicate factories for the same protocol. To replace one intentionally, use `ProtocolRegistry.default.updated(protocol)(factory)`.
