package smithy.scala.runtime
package protocols

import java.net.URI

import smithy.scala.runtime.codecs.*

/**
  * An operation's `@endpoint(hostPrefix: "{Bucket}.data.")`: prepended to the endpoint's host, with
  * each `{label}` replaced by the input member marked `@hostLabel`. Every protocol that lists
  * `@endpoint` applies it.
  */
object HostPrefix {

  private val cache = new java.util.concurrent.ConcurrentHashMap[ShapeId, Option[String]]()

  private def prefix(operation: Operation[?, ?]): Option[String] =
    cache.computeIfAbsent(
      operation.id,
      _ =>
        operation.traits.get(Traits.Endpoint).map { value =>
          tools.jackson.databind.json.JsonMapper
            .builder()
            .build()
            .readTree(value)
            .path("hostPrefix")
            .stringValue()
        }
    )

  def apply[I, O](operation: Operation[I, O], input: I, endpoint: URI): URI = prefix(
    operation
  ) match {
    case None          => endpoint
    case Some(pattern) =>
      val labels = scala.collection.mutable.Map.empty[String, String]
      operation.writeInput(new HostLabelWriter(labels), input)
      val host = "\\{([^}]+)\\}".r.replaceAllIn(
        pattern,
        m => {
          val value = labels.getOrElse(
            m.group(1),
            throw new SerializationException(
              s"${operation.id}: the @hostLabel member '${m.group(1)}' must be set"
            )
          )
          // A label becomes part of a host name, so it must be one: letters, digits, hyphens and dots.
          if (value.isEmpty || !value.forall(c => c.isLetterOrDigit || c == '-' || c == '.'))
            throw new SerializationException(
              s"${operation.id}: '$value' isn't a valid host label for '${m.group(1)}'"
            )
          scala.util.matching.Regex.quoteReplacement(value)
        }
      )
      new URI(
        endpoint.getScheme,
        endpoint.getRawUserInfo,
        host + endpoint.getHost,
        endpoint.getPort,
        endpoint.getRawPath,
        endpoint.getRawQuery,
        null
      )
  }

  /**
    * Picks the `@hostLabel` members out of what the input codec writes; everything else is ignored.
    */
  private final class HostLabelWriter(labels: scala.collection.mutable.Map[String, String])
      extends ShapeWriter {

    private var depth = 0

    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
      if (depth == 0) { depth += 1; members(this); depth -= 1 }

    def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = ()
    def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit     = ()
    def writeBoolean(schema: Schema, value: Boolean): Unit                        = ()
    def writeByte(schema: Schema, value: Byte): Unit                              = ()
    def writeShort(schema: Schema, value: Short): Unit                            = ()
    def writeInteger(schema: Schema, value: Int): Unit                            = ()
    def writeLong(schema: Schema, value: Long): Unit                              = ()
    def writeFloat(schema: Schema, value: Float): Unit                            = ()
    def writeDouble(schema: Schema, value: Double): Unit                          = ()
    def writeBigInteger(schema: Schema, value: BigInt): Unit                      = ()
    def writeBigDecimal(schema: Schema, value: BigDecimal): Unit                  = ()

    def writeString(schema: Schema, value: String): Unit =
      if (schema.hasTrait(Traits.HostLabel)) labels(schema.memberName) = value

    def writeBlob(schema: Schema, value: Blob): Unit                   = ()
    def writeTimestamp(schema: Schema, value: java.time.Instant): Unit = ()
    def writeDocument(schema: Schema, value: Document): Unit           = ()
    def writeNull(schema: Schema): Unit                                = ()

  }

}
