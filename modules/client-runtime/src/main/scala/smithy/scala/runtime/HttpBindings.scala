package smithy.scala.runtime

import java.math.{BigDecimal as JBigDecimal}
import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

import scala.collection.mutable.ArrayBuffer

import smithy.scala.runtime.codecs.*

import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

/**
  * `aws.protocols#restJson1`: the HTTP binding protocol with JSON bodies. Each operation's `@http` trait gives the
  * method, the URI pattern and the success code; the input's members go where their binding traits say (see
  * [[HttpBindingProtocol]]), and the rest form a JSON object body. `@jsonName` and `@timestampFormat` apply.
  * Errors carry their code in the `X-Amzn-Errortype` header, or in the body's `code` or `__type` field.
  */
final class RestJson1Protocol(json: JsonEngine = JsonEngine.Jackson)
    extends HttpBindingProtocol(json.codec(JsonSettings(useJsonName = true, useTimestampFormat = true))) {

  val id: String = ProtocolInfo.RestJson1.traitId

  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String] =
    response.headers.get("X-Amzn-Errortype")
      .orElse(ErrorResponses.text(body, "code"))
      .orElse(ErrorResponses.text(body, "__type"))
}

/**
  * Where one member of an operation's input, output or error goes on the wire. Only the members of that top-level
  * structure are bound; nested structures are always part of the body.
  */
private[runtime] enum Binding derives CanEqual {
  case Label
  case Query(name: String)
  case QueryParams
  case Header(name: String)
  case PrefixHeaders(prefix: String)
  case Payload
  case ResponseCode
  case Body
}

private[runtime] object Binding {

  /**
    * Where a member goes in a request. `@httpResponseCode` means nothing there, so that member is part of the body,
    * as the trait's definition says.
    */
  def inRequest(member: Schema): Binding = of(member) match {
    case ResponseCode => Body
    case other        => other
  }

  /** Where a member comes from in a response: `@httpLabel` and `@httpQuery(Params)` mean nothing there, so the body. */
  def inResponse(member: Schema): Binding = of(member) match {
    case Label | Query(_) | QueryParams => Body
    case other                          => other
  }

  private def of(member: Schema): Binding =
    if (member.hasTrait(Traits.HttpLabel)) Label
    else if (member.hasTrait(Traits.HttpQuery)) Query(member.traitValue(Traits.HttpQuery).get)
    else if (member.hasTrait(Traits.HttpQueryParams)) QueryParams
    else if (member.hasTrait(Traits.HttpHeader)) Header(member.traitValue(Traits.HttpHeader).get)
    else if (member.hasTrait(Traits.HttpPrefixHeaders)) PrefixHeaders(member.traitValue(Traits.HttpPrefixHeaders).get)
    else if (member.hasTrait(Traits.HttpPayload)) Payload
    else if (member.hasTrait(Traits.HttpResponseCode)) ResponseCode
    else Body
}

/** An operation's `@http` trait: `{"method":"PUT","uri":"/things/{id}","code":200}`, as the generator records it. */
private[runtime] final case class HttpTrait(method: String, uri: UriPattern, code: Int)

private[runtime] object HttpTrait {
  private val mapper = JsonMapper.builder().build()

  def parse(value: String): HttpTrait = {
    val node = mapper.readTree(value)
    HttpTrait(
      node.path("method").stringValue(),
      UriPattern.parse(node.path("uri").stringValue()),
      if (node.has("code")) node.path("code").intValue() else 200
    )
  }
}

/** A parsed `@http` URI: path segments, some of them labels, and literal query parameters. */
private[runtime] final case class UriPattern(segments: Vector[UriPattern.Segment], query: Vector[(String, Option[String])])

private[runtime] object UriPattern {
  enum Segment derives CanEqual {
    case Literal(text: String)
    case Label(name: String, greedy: Boolean)
  }

  def parse(uri: String): UriPattern = {
    val (path, query) = uri.indexOf('?') match {
      case -1 => (uri, "")
      case i  => (uri.substring(0, i), uri.substring(i + 1))
    }
    val segments = path.split('/').toVector.filter(_.nonEmpty).map { s =>
      if (s.startsWith("{") && s.endsWith("}")) {
        val inner = s.substring(1, s.length - 1)
        if (inner.endsWith("+")) Segment.Label(inner.dropRight(1), greedy = true) else Segment.Label(inner, greedy = false)
      } else Segment.Literal(s)
    }
    val literals = query.split('&').toVector.filter(_.nonEmpty).map { p =>
      p.indexOf('=') match {
        case -1 => p -> None
        case i  => p.substring(0, i) -> Some(p.substring(i + 1))
      }
    }
    UriPattern(segments, literals)
  }
}

/**
  * The HTTP binding protocols (restJson1 now; restXml would share all of this with an XML codec). Input members go:
  *   - `@httpLabel` into the URI path, `@httpQuery` / `@httpQueryParams` into the query string;
  *   - `@httpHeader` / `@httpPrefixHeaders` into headers;
  *   - `@httpPayload` as the whole body: a blob or string as is, a structure, union or document through the codec;
  *   - everything else into a body object, sent only when at least one such member is set.
  *
  * The shape codec doesn't know any of this: it writes its structure as always, to a [[ShapeWriter]] that routes
  * each member by its binding. Reading is the reverse, a [[ShapeReader]] that offers each member from where it was
  * bound. So the generated codecs serve every protocol unchanged.
  *
  * Not supported yet: `@httpChecksumRequired` / `@httpChecksum` (`Content-MD5` and
  * flexible checksums), `@requestCompression`, and `@streaming` payloads (the body is read and written whole).
  */
abstract class HttpBindingProtocol(codec: TreeCodec) extends ClientProtocol {

  /** Where this protocol puts the error code. */
  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String]

  private val httpTraits        = new ConcurrentHashMap[ShapeId, HttpTrait]()
  private val requestBindings  = new BindingCache(Binding.inRequest)
  private val responseBindings = new BindingCache(Binding.inResponse)

  private[runtime] def requestBinding(member: Schema): Binding  = requestBindings(member)
  private[runtime] def responseBinding(member: Schema): Binding = responseBindings(member)

  private def httpTrait(operation: Operation[?, ?]): HttpTrait =
    httpTraits.computeIfAbsent(
      operation.id,
      id =>
        HttpTrait.parse(operation.traits.get(Traits.Http).getOrElse(throw new IllegalStateException(s"$id has no @http trait")))
    )


  // ------------------------------------------------------------------------------------------ requests

  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest = {
    val http    = httpTrait(operation)
    val request = new RequestBindings(this, codec)
    operation.writeInput(request.writer, input)

    val path = http.uri.segments.map {
      case UriPattern.Segment.Literal(text) => text
      case UriPattern.Segment.Label(name, greedy) =>
        val value = request.labels.getOrElse(
          name,
          throw new SerializationException(s"${operation.id}: the @httpLabel member '$name' must be set")
        )
        if (value.isEmpty) throw new SerializationException(s"${operation.id}: the @httpLabel member '$name' is empty")
        if (greedy) value.split('/').map(HttpText.percentEncode).mkString("/") else HttpText.percentEncode(value)
    }.mkString("/", "/", "")

    // Literal query parameters first, then @httpQuery members; @httpQueryParams can't override either.
    val literal = http.uri.query.map((k, v) => k -> v)
    val bound   = request.query.map((k, v) => k -> Some(v))
    val taken   = (literal.map(_._1) ++ bound.map(_._1)).toSet
    val params  = literal ++ bound ++ request.queryParams.filterNot((k, _) => taken.contains(k)).map((k, v) => k -> Some(v))
    val query = params.map {
      case (k, Some(v)) => s"${HttpText.percentEncode(k)}=${HttpText.percentEncode(v)}"
      case (k, None)    => HttpText.percentEncode(k)
    }.mkString("&")

    val base   = Option(endpoint.getRawPath).getOrElse("").stripSuffix("/")
    val target = HostPrefix(operation, input, endpoint).resolve(base + path + (if (query.isEmpty) "" else s"?$query"))

    // @httpPrefixHeaders never override a header a member binds by name.
    val named   = request.headers.map(_._1.toLowerCase).toSet
    val all     = request.headers ++ request.prefixHeaders.filterNot((n, _) => named.contains(n.toLowerCase))
    var headers = Headers(all.toVector.map((n, v) => (name = n, value = v)))

    // The body: the payload member if there is one, else an object of the body members, if there are any. An unset
    // structure payload is still `{}`, an unset blob or string payload no body at all.
    val schema  = operation.inputSchema
    val payload = schema.members.find(requestBinding(_) == Binding.Payload)
    def json(bytes: Array[Byte]) = { headers = headers.set("Content-Type", codec.mediaType); bytes }
    val body = (request.payload, payload) match {
      case (Some((bytes, contentType)), _) =>
        if (headers.get("Content-Type").isEmpty) headers = headers.set("Content-Type", contentType)
        bytes
      case (None, Some(p)) if p.shapeType == ShapeType.Structure => json(codec.serialize(_.writeStruct(p)(_ => ())))
      case (None, Some(_))                                       => Array.emptyByteArray
      case (None, None) if schema.members.exists(requestBinding(_) == Binding.Body) =>
        json(codec.serialize(w => w.writeStruct(schema)(sw => request.body.foreach(_(sw)))))
      case (None, None) => Array.emptyByteArray
    }
    HttpRequest(http.method, target, headers, body)
  }

  // ------------------------------------------------------------------------------------------ responses

  def deserializeResponse[I, O](operation: Operation[I, O], response: HttpResponse): O =
    if (response.status >= 200 && response.status < 300)
      operation.readOutput(new ResponseBindingReader(this, codec, response))
    else throw toError(operation, response)

  private def toError[I, O](operation: Operation[I, O], response: HttpResponse): ServiceException = {
    val tree = ErrorResponses.tree(codec, response.body)
    val code = errorCode(response, tree).map(ErrorResponses.sanitize).filter(_.nonEmpty)
    ErrorResponses.toError(operation, response, code, ErrorResponses.message(tree)) { t =>
      t.read(new ResponseBindingReader(this, codec, response))
    }
  }
}

// ------------------------------------------------------------------------------------------------ request side

/** What one input serializes into, collected by [[writer]] as the shape codec writes the input. */
private final class RequestBindings(protocol: HttpBindingProtocol, codec: Codec) {
  val labels      = scala.collection.mutable.Map.empty[String, String]
  val query       = ArrayBuffer.empty[(String, String)]
  val queryParams = ArrayBuffer.empty[(String, String)]
  val headers       = ArrayBuffer.empty[(String, String)]
  val prefixHeaders = ArrayBuffer.empty[(String, String)]
  var payload: Option[(Array[Byte], String)] = None

  /** The body members that were set, replayed into the codec once all of them are known. */
  val body = ArrayBuffer.empty[ShapeWriter => Unit]

  /** Takes the input structure, and hands its members to [[router]]. */
  val writer: ShapeWriter = new OnlyStructWriter {
    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit = members(router)
  }

  private def route(m: Schema, write: ShapeWriter => Unit): Unit = protocol.requestBinding(m) match {
    case Binding.Body         => body += write
    case Binding.ResponseCode => ()
    case Binding.Label        => HttpText.collect(HttpText.Location.Label, write).headOption.foreach(t => labels(m.memberName) = t.text)
    case Binding.Query(name)  => HttpText.collect(HttpText.Location.Query, write).foreach(t => query += name -> t.text)
    case Binding.Header(name) =>
      // An empty list is still sent, as an empty header; only an absent member isn't.
      HttpText.collectHeader(write).foreach(texts => headers += name -> HttpText.headerList(texts))
    case Binding.QueryParams =>
      write(HttpText.mapCollector(HttpText.Location.Query, (k, t) => queryParams += k -> t.text))
    case Binding.PrefixHeaders(prefix) =>
      write(HttpText.mapCollector(HttpText.Location.Header, (k, t) => prefixHeaders += (prefix + k) -> t.text))
    case Binding.Payload => write(payloadWriter)
  }

  private val router: ShapeWriter = new ShapeWriter {
    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit        = route(schema, _.writeStruct(schema)(members))
    def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = route(schema, _.writeList(schema, size)(elements))
    def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit  = route(schema, _.writeMap(schema, size)(entries))
    def writeBoolean(schema: Schema, value: Boolean): Unit       = route(schema, _.writeBoolean(schema, value))
    def writeByte(schema: Schema, value: Byte): Unit             = route(schema, _.writeByte(schema, value))
    def writeShort(schema: Schema, value: Short): Unit           = route(schema, _.writeShort(schema, value))
    def writeInteger(schema: Schema, value: Int): Unit           = route(schema, _.writeInteger(schema, value))
    def writeLong(schema: Schema, value: Long): Unit             = route(schema, _.writeLong(schema, value))
    def writeFloat(schema: Schema, value: Float): Unit           = route(schema, _.writeFloat(schema, value))
    def writeDouble(schema: Schema, value: Double): Unit         = route(schema, _.writeDouble(schema, value))
    def writeBigInteger(schema: Schema, value: BigInt): Unit     = route(schema, _.writeBigInteger(schema, value))
    def writeBigDecimal(schema: Schema, value: BigDecimal): Unit = route(schema, _.writeBigDecimal(schema, value))
    def writeString(schema: Schema, value: String): Unit         = route(schema, _.writeString(schema, value))
    def writeBlob(schema: Schema, value: Blob): Unit             = route(schema, _.writeBlob(schema, value))
    def writeTimestamp(schema: Schema, value: Instant): Unit     = route(schema, _.writeTimestamp(schema, value))
    def writeDocument(schema: Schema, value: Document): Unit     = route(schema, _.writeDocument(schema, value))
    def writeNull(schema: Schema): Unit                          = route(schema, _.writeNull(schema))
  }

  /** The `@httpPayload` member: a blob or string is the body as is; a structure, union or document goes through the codec. */
  private val payloadWriter: ShapeWriter = new OnlyStructWriter {
    private def set(bytes: Array[Byte], schema: Schema, default: String): Unit =
      payload = Some(bytes -> schema.traitValue(Traits.MediaType).getOrElse(default))

    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
      payload = Some(codec.serialize(_.writeStruct(schema)(members)) -> codec.mediaType)
    override def writeString(schema: Schema, value: String): Unit = set(value.getBytes(UTF_8), schema, "text/plain")
    override def writeBlob(schema: Schema, value: Blob): Unit     = set(value.toArray, schema, "application/octet-stream")
    override def writeDocument(schema: Schema, value: Document): Unit =
      payload = Some(codec.serialize(_.writeDocument(schema, value)) -> codec.mediaType)
    override def writeNull(schema: Schema): Unit = ()
  }
}

/** Each member's binding, worked out from its traits once. Keyed by identity: schemas are built once per shape. */
private final class BindingCache(of: Schema => Binding) {
  private val cache = new java.util.IdentityHashMap[Schema, Binding]()

  def apply(member: Schema): Binding = cache.synchronized {
    val known = cache.get(member)
    if (known ne null) known
    else {
      val b = of(member)
      cache.put(member, b): Unit
      b
    }
  }
}

/** A writer that accepts one kind of value; everything else is a model the protocol can't bind. */
private abstract class OnlyStructWriter extends ShapeWriter {
  private def unsupported(schema: Schema): Nothing =
    throw new SerializationException(s"${schema.id} can't be bound here by an HTTP binding protocol")
  def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = unsupported(schema)
  def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit  = unsupported(schema)
  def writeBoolean(schema: Schema, value: Boolean): Unit       = unsupported(schema)
  def writeByte(schema: Schema, value: Byte): Unit             = unsupported(schema)
  def writeShort(schema: Schema, value: Short): Unit           = unsupported(schema)
  def writeInteger(schema: Schema, value: Int): Unit           = unsupported(schema)
  def writeLong(schema: Schema, value: Long): Unit             = unsupported(schema)
  def writeFloat(schema: Schema, value: Float): Unit           = unsupported(schema)
  def writeDouble(schema: Schema, value: Double): Unit         = unsupported(schema)
  def writeBigInteger(schema: Schema, value: BigInt): Unit     = unsupported(schema)
  def writeBigDecimal(schema: Schema, value: BigDecimal): Unit = unsupported(schema)
  def writeString(schema: Schema, value: String): Unit         = unsupported(schema)
  def writeBlob(schema: Schema, value: Blob): Unit             = unsupported(schema)
  def writeTimestamp(schema: Schema, value: Instant): Unit     = unsupported(schema)
  def writeDocument(schema: Schema, value: Document): Unit     = unsupported(schema)
  def writeNull(schema: Schema): Unit                          = unsupported(schema)
}

// ------------------------------------------------------------------------------------------------ text values

/** How scalars look in a URI label, a query string or a header, and back. */
private[runtime] object HttpText {
  enum Location derives CanEqual { case Label, Query, Header }

  /** One value as text; `quotable` for strings, which a header list quotes when they hold `,` or `"`. */
  final case class Text(text: String, quotable: Boolean)

  def timestampFormat(schema: Schema, location: Location): String =
    schema.traitValue(Traits.TimestampFormat).getOrElse(if (location == Location.Header) "http-date" else "date-time")

  def formatTimestamp(value: Instant, format: String): String = format match {
    case "http-date"     => JsonCodec.HttpDate.format(value)
    case "epoch-seconds" => JsonCodec.epochSeconds(value)
    case _               => DateTimeFormatter.ISO_INSTANT.format(value)
  }

  def parseTimestamp(schema: Schema, text: String, format: String): Instant =
    try format match {
      case "http-date"     => Instant.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(text))
      case "epoch-seconds" => JsonCodec.fromEpochSeconds(new JBigDecimal(text))
      case _               => java.time.OffsetDateTime.parse(text).toInstant
    } catch {
      case e: (java.time.DateTimeException | NumberFormatException) =>
        throw new SerializationException(s"Invalid timestamp '$text' for ${schema.id}", e)
    }

  /** A finite number without exponent notation (`1.1`, `10000000000.0`), and Smithy's names for the others. */
  private[runtime] def decimal(text: String, value: Double): String =
    if (value.isNaN) "NaN"
    else if (value.isPosInfinity) "Infinity"
    else if (value.isNegInfinity) "-Infinity"
    else new JBigDecimal(text).toPlainString

  /** RFC 3986 percent-encoding: everything but the unreserved characters. */
  def percentEncode(value: String): String = {
    val bytes = value.getBytes(UTF_8)
    val out   = new java.lang.StringBuilder(bytes.length)
    for (b <- bytes) {
      val c = (b & 0xff).toChar
      if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '.' || c == '_' || c == '~')
        out.append(c)
      else out.append('%').append("0123456789ABCDEF".charAt((b >> 4) & 0xf)).append("0123456789ABCDEF".charAt(b & 0xf))
    }
    out.toString
  }

  /** A header list: elements joined by `, `, and strings quoted when they hold a comma or a quote. */
  def headerList(values: Seq[Text]): String =
    values.map { v =>
      if (v.quotable && (v.text.contains(',') || v.text.contains('"')))
        "\"" + v.text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
      else v.text
    }.mkString(", ")

  /** Splits a header list on commas outside quotes, and unquotes the elements. */
  def splitHeaderList(value: String): Vector[String] = {
    val parts   = Vector.newBuilder[String]
    val current = new java.lang.StringBuilder
    var quoted  = false
    var i       = 0
    while (i < value.length) {
      val c = value.charAt(i)
      if (quoted && c == '\\' && i + 1 < value.length) { current.append(value.charAt(i + 1)); i += 1 }
      else if (c == '"') quoted = !quoted
      else if (c == ',' && !quoted) { parts += current.toString.trim; current.setLength(0) }
      else current.append(c)
      i += 1
    }
    parts += current.toString.trim
    parts.result()
  }

  /** Runs a write against a collector and returns the texts it produced: one for a scalar, one per element for a list. */
  def collect(location: Location, write: ShapeWriter => Unit): Vector[Text] = {
    val c = new TextCollector(location)
    write(c)
    c.texts.toVector
  }

  /** A header's texts; `None` when nothing was written (a null), `Some(empty)` for an empty list. */
  def collectHeader(write: ShapeWriter => Unit): Option[Vector[Text]] = {
    val c = new TextCollector(Location.Header)
    write(c)
    if (c.texts.isEmpty && !c.sawList) None else Some(c.texts.toVector)
  }

  /** A writer for a map of strings or lists of strings (`@httpQueryParams`, `@httpPrefixHeaders`): one call per value. */
  def mapCollector(location: Location, onValue: (String, Text) => Unit): ShapeWriter = new OnlyStructWriter {
    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
      throw new SerializationException(s"${schema.id} can't be bound to a query string or headers")
    override def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit =
      entries(new MapWriter {
        def writeEntry(key: String)(value: ShapeWriter => Unit): Unit = collect(location, value).foreach(onValue(key, _))
      })
  }

  /** Turns scalar writes, and the elements of a list, into text for one location. */
  private final class TextCollector(location: Location) extends ShapeWriter {
    val texts       = ArrayBuffer.empty[Text]
    var sawList     = false
    private def add(text: String): Unit = texts += Text(text, quotable = false)

    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
      throw new SerializationException(s"${schema.id}: a structure can't be bound to a label, query string or header")
    def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = { sawList = true; elements(this) }
    def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit =
      throw new SerializationException(s"${schema.id}: a map can't be bound to a label, query string or header")

    def writeBoolean(schema: Schema, value: Boolean): Unit       = add(value.toString)
    def writeByte(schema: Schema, value: Byte): Unit             = add(value.toString)
    def writeShort(schema: Schema, value: Short): Unit           = add(value.toString)
    def writeInteger(schema: Schema, value: Int): Unit           = add(value.toString)
    def writeLong(schema: Schema, value: Long): Unit             = add(value.toString)
    def writeFloat(schema: Schema, value: Float): Unit           = add(decimal(java.lang.Float.toString(value), value.toDouble))
    def writeDouble(schema: Schema, value: Double): Unit         = add(decimal(java.lang.Double.toString(value), value))
    def writeBigInteger(schema: Schema, value: BigInt): Unit     = add(value.toString)
    def writeBigDecimal(schema: Schema, value: BigDecimal): Unit = add(value.bigDecimal.toPlainString)

    /** A header string with `@mediaType` is base64, so JSON and other text survive the header syntax. */
    def writeString(schema: Schema, value: String): Unit =
      if (location == Location.Header && schema.hasTrait(Traits.MediaType)) add(Base64.getEncoder.encodeToString(value.getBytes(UTF_8)))
      else texts += Text(value, quotable = true)

    def writeBlob(schema: Schema, value: Blob): Unit = add(Base64.getEncoder.encodeToString(value.unsafeBytes))
    def writeTimestamp(schema: Schema, value: Instant): Unit = add(formatTimestamp(value, timestampFormat(schema, location)))
    def writeDocument(schema: Schema, value: Document): Unit =
      throw new SerializationException(s"${schema.id}: a document can't be bound to a label, query string or header")
    def writeNull(schema: Schema): Unit = ()
  }
}

// ------------------------------------------------------------------------------------------------ response side

/**
  * Offers an output's or error's members from where they're bound: headers, the status code, the payload, and the
  * body object. Only [[readStruct]] is used: the output and errors are always structures.
  */
private final class ResponseBindingReader(protocol: HttpBindingProtocol, codec: Codec, response: HttpResponse)
    extends UnsupportedReader("an HTTP response") {

  override def readStruct(schema: Schema, onUnknown: String => Unit)(onMember: (Schema, ShapeReader) => Unit): Unit = {
    var hasBody = false
    for (m <- schema.members) protocol.responseBinding(m) match {
      case Binding.Header(name) =>
        val values = response.headers.entries.filter(_.name.equalsIgnoreCase(name)).map(_.value)
        if (values.nonEmpty) onMember(m, new TextReader(values.mkString(", "), HttpText.Location.Header))
      case Binding.PrefixHeaders(prefix) =>
        val entries = response.headers.entries.filter(_.name.regionMatches(true, 0, prefix, 0, prefix.length))
        onMember(m, new PrefixHeadersReader(entries.map(e => e.name.substring(prefix.length) -> e.value)))
      case Binding.ResponseCode => onMember(m, new TextReader(response.status.toString, HttpText.Location.Header))
      case Binding.Payload =>
        if (response.body.nonEmpty) m.shapeType match {
          case ShapeType.Blob                     => onMember(m, new PayloadReader(response.body))
          case ShapeType.String | ShapeType.Enum  => onMember(m, new PayloadReader(response.body))
          case _                                  => codec.deserialize(response.body)(r => onMember(m, r))
        }
      case Binding.Body => hasBody = true
      case _            => ()
    }
    if (hasBody && response.body.nonEmpty)
      codec.deserialize(response.body) { r =>
        r.readStruct(schema, onUnknown)((m, mr) => if (protocol.responseBinding(m) == Binding.Body) onMember(m, mr))
      }
  }
}

/** A reader for values that only ever arrive as one kind; everything else is a protocol error. */
private abstract class UnsupportedReader(what: String) extends ShapeReader {
  protected def unsupported(schema: Schema): Nothing =
    throw new SerializationException(s"${schema.id} can't be read from $what")
  def isNull: Boolean = false
  def readStruct(schema: Schema, onUnknown: String => Unit)(onMember: (Schema, ShapeReader) => Unit): Unit = unsupported(schema)
  def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit             = unsupported(schema)
  def readMap(schema: Schema)(onEntry: (String, ShapeReader) => Unit): Unit       = unsupported(schema)
  def readBoolean(schema: Schema): Boolean       = unsupported(schema)
  def readByte(schema: Schema): Byte             = unsupported(schema)
  def readShort(schema: Schema): Short           = unsupported(schema)
  def readInteger(schema: Schema): Int           = unsupported(schema)
  def readLong(schema: Schema): Long             = unsupported(schema)
  def readFloat(schema: Schema): Float           = unsupported(schema)
  def readDouble(schema: Schema): Double         = unsupported(schema)
  def readBigInteger(schema: Schema): BigInt     = unsupported(schema)
  def readBigDecimal(schema: Schema): BigDecimal = unsupported(schema)
  def readString(schema: Schema): String         = unsupported(schema)
  def readBlob(schema: Schema): Blob             = unsupported(schema)
  def readTimestamp(schema: Schema): Instant     = unsupported(schema)
  def readDocument(schema: Schema): Document     = unsupported(schema)
}

/** A blob or string `@httpPayload`: the body itself. */
private final class PayloadReader(body: Array[Byte]) extends UnsupportedReader("a raw payload") {
  override def readBlob(schema: Schema): Blob     = Blob(body)
  override def readString(schema: Schema): String = new String(body, UTF_8)
}

/** `@httpPrefixHeaders`: the matching headers as a map, the prefix removed. */
private final class PrefixHeadersReader(entries: Vector[(String, String)]) extends UnsupportedReader("prefixed headers") {
  override def readMap(schema: Schema)(onEntry: (String, ShapeReader) => Unit): Unit =
    entries.foreach((k, v) => onEntry(k, new TextReader(v, HttpText.Location.Header)))
}

/** One header value (or status code) read as a scalar, or as a list when the member is a list. */
private final class TextReader(text: String, location: HttpText.Location) extends UnsupportedReader("a header") {
  private def number[A](schema: Schema)(parse: String => A): A =
    try parse(text.trim)
    catch { case e: NumberFormatException => throw new SerializationException(s"Invalid number '$text' for ${schema.id}", e) }

  private def double(schema: Schema): Double = text.trim match {
    case "NaN"       => Double.NaN
    case "Infinity"  => Double.PositiveInfinity
    case "-Infinity" => Double.NegativeInfinity
    case other       => number(schema)(_ => other.toDouble)
  }

  override def readBoolean(schema: Schema): Boolean = text.trim match {
    case "true"  => true
    case "false" => false
    case _       => throw new SerializationException(s"Invalid boolean '$text' for ${schema.id}")
  }
  override def readByte(schema: Schema): Byte             = number(schema)(_.toByte)
  override def readShort(schema: Schema): Short           = number(schema)(_.toShort)
  override def readInteger(schema: Schema): Int           = number(schema)(_.toInt)
  override def readLong(schema: Schema): Long             = number(schema)(_.toLong)
  override def readFloat(schema: Schema): Float           = double(schema).toFloat
  override def readDouble(schema: Schema): Double         = double(schema)
  override def readBigInteger(schema: Schema): BigInt     = number(schema)(BigInt(_))
  override def readBigDecimal(schema: Schema): BigDecimal = number(schema)(BigDecimal(_))

  override def readString(schema: Schema): String =
    if (location == HttpText.Location.Header && schema.hasTrait(Traits.MediaType))
      try new String(Base64.getDecoder.decode(text.trim), UTF_8)
      catch { case e: IllegalArgumentException => throw new SerializationException(s"Invalid base64 for ${schema.id}", e) }
    else text

  override def readBlob(schema: Schema): Blob =
    try Blob.wrap(Base64.getDecoder.decode(text.trim))
    catch { case e: IllegalArgumentException => throw new SerializationException(s"Invalid base64 for ${schema.id}", e) }

  override def readTimestamp(schema: Schema): Instant =
    HttpText.parseTimestamp(schema, text.trim, HttpText.timestampFormat(schema, location))

  /**
    * A header list. `http-date` timestamps hold a comma themselves (`Mon, 16 Dec 2019 ...`), so a list of them
    * splits into twice as many parts, which are paired up again.
    */
  override def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit = {
    val element = schema.members(0)
    val parts   = HttpText.splitHeaderList(text)
    val values =
      if (element.shapeType == ShapeType.Timestamp && HttpText.timestampFormat(element, location) == "http-date")
        parts.grouped(2).map(_.mkString(", ")).toVector
      else parts
    values.foreach(v => onElement(new TextReader(v, location)))
  }
}
