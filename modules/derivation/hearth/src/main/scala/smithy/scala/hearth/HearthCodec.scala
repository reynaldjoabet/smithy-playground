package smithy.scala.hearth

import java.util.UUID

import smithy.scala.runtime.*

/**
  * Codecs derived with [Hearth](https://github.com/kubuszok/hearth): the alternative to the
  * runtime's `Mirror`-based `ShapeCodec.struct` / `ShapeCodec.union`. Generated code calls it when
  * the generator's `derivation` setting is `hearth`. See `internal.HearthCodecMacrosImpl` for how
  * it works.
  */
object HearthCodec {

  /**
    * A structure's or a union's codec, derived at compile time with direct writer/reader calls.
    */
  inline def derived[A](schema: Schema): SchemaCodec[A] = ${
    internal.HearthCodecMacros.deriveImpl[A]('schema)
  }

  /**
    * The singleton cases of an enum, in declaration order: everything but `UnknownValue(raw)`.
    */
  inline def enumValues[E]: List[E] = ${ internal.HearthCodecMacros.enumValuesImpl[E] }

  /**
    * If a given of this type is in scope, `derived` reports how it derived each codec.
    */
  sealed trait LogDerivation
  object LogDerivation extends LogDerivation

  // ------------------------------------------------------------------------------------------ used by derived code

  /**
    * Derived codecs are built through this factory, from lambdas, rather than one anonymous class
    * per type.
    */
  def instance[A](
      schema: Schema,
      writeFn: (ShapeWriter, Schema, A) => Unit,
      readFn: (ShapeReader, Schema) => A
  ): SchemaCodec[A] = new DerivedShapeCodec[A](schema, writeFn, readFn)

  /**
    * Derived codecs with a custom `absent` value (such as unions with `UnknownMember`).
    */
  def instance[A](
      schema: Schema,
      writeFn: (ShapeWriter, Schema, A) => Unit,
      readFn: (ShapeReader, Schema) => A,
      absent: => Option[A]
  ): SchemaCodec[A] = new DerivedShapeCodecWithAbsent[A](schema, writeFn, readFn, () => absent)

  /**
    * A required member that is missing and has no zero value (a structure).
    */
  def missing(member: Schema): Nothing =
    throw new SerializationException(s"Missing required member ${member.id}")

  /**
    * A value type's smart constructor rejected what was read.
    */
  def invalidValue(member: Schema, message: String): Nothing =
    throw new SerializationException(s"Invalid value for ${member.id}: $message")

  /**
    * A name that isn't one of a Java enum's constants; `known` lists them.
    */
  def unknownEnumConstant(name: String, known: String, member: Schema): Nothing =
    throw new SerializationException(
      s"Invalid value for ${member.id}: $name is not one of $known"
    )

  def unknownUnionMember(union: Schema): Nothing =
    throw new SerializationException(s"Cannot serialize an unknown member of ${union.id}")

  /**
    * The value an empty `@idempotencyToken` member gets. Input is serialized once per call, so
    * retries reuse it.
    */
  def idempotencyToken(): String = UUID.randomUUID().toString

  /**
    * An optional structure member whose Option type has a codec of its own: what the codec calls
    * empty is left out, or gets a fresh token on an `@idempotencyToken` member.
    */
  def writeOptionalMember[A](
      codec: ShapeCodec[A],
      writer: ShapeWriter,
      member: Schema,
      value: A
  ): Unit =
    if (!codec.isEmpty(value)) codec.write(writer, member, value)
    else if (member.hasTrait(Traits.IdempotencyToken))
      writer.writeString(member, idempotencyToken())

  /**
    * A list element or map value whose Option type has a codec of its own: what the codec calls
    * empty is a null.
    */
  def writeOptionalElement[A](
      codec: ShapeCodec[A],
      writer: ShapeWriter,
      member: Schema,
      value: A
  ): Unit =
    if (codec.isEmpty(value)) writer.writeNull(member) else codec.write(writer, member, value)

  /**
    * What a null list element or map value is to such a codec, or `None` to skip it.
    */
  def nullElement[A](codec: ShapeCodec[A]): Option[A] = codec.absent.filter(codec.isEmpty)

}

private final class DerivedShapeCodec[A](
    val schema: Schema,
    writeFn: (ShapeWriter, Schema, A) => Unit,
    readFn: (ShapeReader, Schema) => A
) extends SchemaCodec[A] {

  def write(writer: ShapeWriter, s: Schema, value: A): Unit = writeFn(writer, s, value)
  def read(reader: ShapeReader, s: Schema): A               = readFn(reader, s)

}

private final class DerivedShapeCodecWithAbsent[A](
    val schema: Schema,
    writeFn: (ShapeWriter, Schema, A) => Unit,
    readFn: (ShapeReader, Schema) => A,
    absentFn: () => Option[A]
) extends SchemaCodec[A] {

  def write(writer: ShapeWriter, s: Schema, value: A): Unit = writeFn(writer, s, value)
  def read(reader: ShapeReader, s: Schema): A               = readFn(reader, s)
  override lazy val absent: Option[A]                       = absentFn()

}
