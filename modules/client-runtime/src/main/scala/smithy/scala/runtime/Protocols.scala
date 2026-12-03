package smithy.scala.runtime

import smithy.scala.runtime.codecs.*

import java.net.URI

import tools.jackson.databind.JsonNode

/**
  * A protocol turns an operation call into an HTTP request, and an HTTP response into the output or
  * an error. It owns method, path, headers and error envelopes, and calls a codec for the body.
  */
trait ClientProtocol {
  def id: String
  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest
  def deserializeResponse[I, O](operation: Operation[I, O], response: HttpResponse): O
}

object ClientProtocol {

  /** The protocol `service` declares; `json` is the engine its JSON protocols write and read bodies with. */
  def forService(service: ServiceInfo, json: JsonEngine = JsonEngine.Jackson): ClientProtocol = service.protocol match {
    case ProtocolInfo.AwsJson1_0 => new AwsJsonProtocol(service, ProtocolInfo.AwsJson1_0, json)
    case ProtocolInfo.AwsJson1_1 => new AwsJsonProtocol(service, ProtocolInfo.AwsJson1_1, json)
    case ProtocolInfo.RpcV2Json  => new RpcV2JsonProtocol(service, json)
    case ProtocolInfo.RpcV2Cbor  => new RpcV2CborProtocol(service)
    case ProtocolInfo.RestJson1  => new RestJson1Protocol(json)
    case ProtocolInfo.AwsQuery   => new AwsQueryProtocol(service)
    case other =>
      throw new UnsupportedOperationException(s"${service.id}: the ${other.traitId} protocol isn't implemented in this runtime")
  }
}

/**
  * Turning an error response into an exception, which every protocol does the same way once it has found the
  * error code: look the code up, fall back to the one error bound to the status, read the error, attach metadata.
  */
private[runtime] object ErrorResponses {

  /**
    * The bare shape name in a code. Codes may carry the namespace (`aws.protocoltests#FooError`), and awsJson and
    * restJson1 codes may carry extra data after `:` (`FooError:http://internal.amazon.com/...`).
    */
  def sanitize(raw: String): String = {
    val noData = raw.takeWhile(_ != ':')
    noData.substring(noData.lastIndexOf('#') + 1).trim
  }

  def requestId(response: HttpResponse): Option[String] =
    response.headers.get("x-amzn-RequestId").orElse(response.headers.get("x-amz-request-id"))

  /**
    * @param code   the sanitized error code, if the response carried one
    * @param message the `message` / `Message` field of the body, for errors the operation doesn't model
    * @param read   reads a modelled error from the response
    * @param lookup finds the error for a code; protocols with codes of their own (awsQuery's `@awsQueryError`) add them
    * @param requestId the request id, when the protocol carries it in the body rather than a header
    */
  def toError[I, O](
      operation: Operation[I, O],
      response: HttpResponse,
      code: Option[String],
      message: => String,
      lookup: Option[String => Option[ErrorType]] = None,
      requestId: Option[String] = None
  )(read: ErrorType => ServiceException): ServiceException = {
    val find  = lookup.getOrElse((c: String) => operation.errors.find(c))
    val found = code.flatMap(find).orElse(if (code.isEmpty) operation.errors.findByStatus(response.status) else None)
    val error = found match {
      case Some(t) => read(t)
      case None    => new UnknownServiceException(code.getOrElse(s"Http${response.status}"), message, response.status)
    }
    // The code as the service sent it, which retry rules match on; the shape's name when there was none.
    val reported = code.orElse(found.map(_.schema.id.name)).getOrElse(s"Http${response.status}")
    error.attach(ErrorMetadata(reported, response.status, requestId.orElse(ErrorResponses.requestId(response)), response.headers))
    error
  }

  /** The message an unmodelled error carries, from a tree body. */
  def message(tree: JsonNode): String =
    Seq("message", "Message").map(tree.path).find(_.isString).map(_.stringValue).getOrElse("")

  def text(node: JsonNode, field: String): Option[String] =
    Option(node.get(field)).filter(_.isString).map(_.stringValue)

  /**
    * Parses an error body for its code, or an empty tree when it isn't in the protocol's format: a proxy or load
    * balancer in front of the service can answer `502` with HTML. The error is still reported (and retried) by its
    * status, rather than failing the call with a [[SerializationException]] that the retry loop doesn't see.
    */
  def tree(codec: TreeCodec, body: Array[Byte]): JsonNode =
    try codec.readTree(body)
    catch { case _: SerializationException => tools.jackson.databind.node.JsonNodeFactory.instance.objectNode() }
}

/**
  * An operation's `@endpoint(hostPrefix: "{Bucket}.data.")`: prepended to the endpoint's host, with each `{label}`
  * replaced by the input member marked `@hostLabel`. Every protocol that lists `@endpoint` applies it.
  */
object HostPrefix {
  private val cache = new java.util.concurrent.ConcurrentHashMap[ShapeId, Option[String]]()

  private def prefix(operation: Operation[?, ?]): Option[String] =
    cache.computeIfAbsent(
      operation.id,
      _ =>
        operation.traits.get(Traits.Endpoint).map { value =>
          tools.jackson.databind.json.JsonMapper.builder().build().readTree(value).path("hostPrefix").stringValue()
        }
    )

  def apply[I, O](operation: Operation[I, O], input: I, endpoint: URI): URI = prefix(operation) match {
    case None => endpoint
    case Some(pattern) =>
      val labels = scala.collection.mutable.Map.empty[String, String]
      operation.writeInput(new HostLabelWriter(labels), input)
      val host = "\\{([^}]+)\\}".r.replaceAllIn(
        pattern,
        m => {
          val value = labels.getOrElse(
            m.group(1),
            throw new SerializationException(s"${operation.id}: the @hostLabel member '${m.group(1)}' must be set")
          )
          // A label becomes part of a host name, so it must be one: letters, digits, hyphens and dots.
          if (value.isEmpty || !value.forall(c => c.isLetterOrDigit || c == '-' || c == '.'))
            throw new SerializationException(s"${operation.id}: '$value' isn't a valid host label for '${m.group(1)}'")
          scala.util.matching.Regex.quoteReplacement(value)
        }
      )
      new URI(endpoint.getScheme, endpoint.getRawUserInfo, host + endpoint.getHost, endpoint.getPort, endpoint.getRawPath, endpoint.getRawQuery, null)
  }

  /** Picks the `@hostLabel` members out of what the input codec writes; everything else is ignored. */
  private final class HostLabelWriter(labels: scala.collection.mutable.Map[String, String]) extends ShapeWriter {
    private var depth = 0
    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
      if (depth == 0) { depth += 1; members(this); depth -= 1 }
    def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = ()
    def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit  = ()
    def writeBoolean(schema: Schema, value: Boolean): Unit       = ()
    def writeByte(schema: Schema, value: Byte): Unit             = ()
    def writeShort(schema: Schema, value: Short): Unit           = ()
    def writeInteger(schema: Schema, value: Int): Unit           = ()
    def writeLong(schema: Schema, value: Long): Unit             = ()
    def writeFloat(schema: Schema, value: Float): Unit           = ()
    def writeDouble(schema: Schema, value: Double): Unit         = ()
    def writeBigInteger(schema: Schema, value: BigInt): Unit     = ()
    def writeBigDecimal(schema: Schema, value: BigDecimal): Unit = ()
    def writeString(schema: Schema, value: String): Unit =
      if (schema.hasTrait(Traits.HostLabel)) labels(schema.memberName) = value
    def writeBlob(schema: Schema, value: Blob): Unit             = ()
    def writeTimestamp(schema: Schema, value: java.time.Instant): Unit = ()
    def writeDocument(schema: Schema, value: Document): Unit     = ()
    def writeNull(schema: Schema): Unit                          = ()
  }
}

/** What the RPC protocols share: a body in one format (JSON or CBOR), and an error code to find inside it. */
abstract class RpcProtocolBase(protected val codec: TreeCodec) extends ClientProtocol {

  protected def body[I, O](operation: Operation[I, O], input: I): Array[Byte] =
    codec.serialize(w => operation.writeInput(w, input))

  protected def withPath(endpoint: URI, path: String): URI = {
    val base = Option(endpoint.getRawPath).getOrElse("").stripSuffix("/")
    endpoint.resolve(base + path)
  }

  /** Where this protocol puts the error code. */
  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String]

  /** A success streams straight into the output. An error is parsed twice: once as a tree, to find its code, then into its shape. */
  def deserializeResponse[I, O](operation: Operation[I, O], response: HttpResponse): O =
    if (response.status >= 200 && response.status < 300) codec.deserialize(response.body)(operation.readOutput)
    else throw toError(operation, response)

  private def toError[I, O](operation: Operation[I, O], response: HttpResponse): ServiceException = {
    val tree = ErrorResponses.tree(codec, response.body)
    val code = errorCode(response, tree).map(ErrorResponses.sanitize).filter(_.nonEmpty)
    ErrorResponses.toError(operation, response, code, ErrorResponses.message(tree))(t => codec.deserialize(response.body)(t.read))
  }

  protected def text(node: JsonNode, field: String): Option[String] = ErrorResponses.text(node, field)
}

/**
  * `aws.protocols#awsJson1_0` / `awsJson1_1`: `POST /`, the operation in `X-Amz-Target`, the input as
  * the JSON body. `@jsonName` is ignored, `@timestampFormat` is honoured.
  */
final class AwsJsonProtocol(
    service: ServiceInfo,
    protocol: ProtocolInfo.AwsJson1_0.type | ProtocolInfo.AwsJson1_1.type,
    json: JsonEngine = JsonEngine.Jackson
) extends RpcProtocolBase(json.codec(JsonSettings(useJsonName = false, useTimestampFormat = true))) {

  val id: String = protocol.traitId

  /** The version in `Content-Type: application/x-amz-json-<version>`. */
  private val version: String = if (protocol == ProtocolInfo.AwsJson1_0) "1.0" else "1.1"

  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest =
    HttpRequest(
      "POST",
      withPath(HostPrefix(operation, input, endpoint), "/"),
      Headers(
        "Content-Type" -> s"application/x-amz-json-$version",
        "X-Amz-Target" -> s"${service.id.name}.${operation.name}"
      ),
      body(operation, input)
    )

  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String] =
    response.headers.get("X-Amzn-Errortype").orElse(text(body, "__type")).orElse(text(body, "code"))
}

/**
  * The Smithy RPC v2 protocols: `POST /service/<Service>/operation/<Operation>` with a `Smithy-Protocol` header
  * naming the format. An operation with `Unit` input sends no body and no `Content-Type`. Errors name their shape
  * in `__type`. The two differ only in the format: `rpcv2Json` sends JSON, `rpcv2Cbor` CBOR.
  */
abstract class RpcV2Protocol(service: ServiceInfo, codec: TreeCodec, smithyProtocol: String)
    extends RpcProtocolBase(codec) {

  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest = {
    val unitInput = operation.inputSchema.id == Prelude.Unit.id
    val base      = Headers("Smithy-Protocol" -> smithyProtocol, "Accept" -> codec.mediaType)
    HttpRequest(
      "POST",
      withPath(HostPrefix(operation, input, endpoint), s"/service/${service.id.name}/operation/${operation.name}"),
      if (unitInput) base else base.set("Content-Type", codec.mediaType),
      if (unitInput) Array.emptyByteArray else body(operation, input)
    )
  }

  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String] =
    text(body, "__type")
}

/** `smithy.protocols#rpcv2Json`: RPC v2 with JSON bodies. `@jsonName` and `@timestampFormat` are ignored. */
final class RpcV2JsonProtocol(service: ServiceInfo, json: JsonEngine = JsonEngine.Jackson)
    extends RpcV2Protocol(service, json.codec(JsonSettings(useJsonName = false, useTimestampFormat = false)), "rpc-v2-json") {
  val id: String = ProtocolInfo.RpcV2Json.traitId
}

/** `smithy.protocols#rpcv2Cbor`: RPC v2 with CBOR bodies ([[codecs.CborCodec]]). */
final class RpcV2CborProtocol(service: ServiceInfo) extends RpcV2Protocol(service, new CborCodec, "rpc-v2-cbor") {
  val id: String = ProtocolInfo.RpcV2Cbor.traitId
}
