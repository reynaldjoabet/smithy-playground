package smithy.scala.runtime

import java.net.URI
import java.time.Duration
import java.time.Instant

import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*
import smithy.scala.runtime.protocols.ProtocolRegistry

final case class ClientConfig(
    region: String = sys.env.get("AWS_REGION").filter(_.nonEmpty).getOrElse("us-east-1"),
    endpoint: Option[URI] = None,
    credentials: CredentialsProvider = CredentialsProvider.Default,
    transport: HttpTransport = JavaHttpTransport.default,
    retry: RetryStrategy = RetryStrategy(),
    interceptors: List[Interceptor] = Nil,
    clock: () => Instant = () => Instant.now(),
    userAgent: String = "smithy-scala-client/0.1.0",
    sleep: Duration => Unit = d => Thread.sleep(d.toMillis),
    protocols: ProtocolRegistry = ProtocolRegistry.default,
    endpointResolver: EndpointResolver = EndpointResolver.aws,
    authPolicy: AuthPolicy = AuthPolicy.aws
)
