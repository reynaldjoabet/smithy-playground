package example

import org.apache.fory.json.scala.ScalaTypeRef
import org.apache.fory.json.ForyJson
import org.apache.fory.reflect.TypeRef

/**
  * JSON for `T` with fory-json, keeping `T`'s full type. `ForyJsonSyntax.fromJson[T]` goes through
  * a `ClassTag`, which erases type arguments: `List[PaymentMethod]` becomes `List`, and
  * fory-json-scala refuses that ("List requires a complete parameterized TypeRef"). A codec holds a
  * `TypeRef[T]` captured once, at derivation, so generic roots read back as what they are.
  *
  * {{{
  * final case class PaymentMethod(kind: String, last4: Option[String]) derives ForyCodec
  * given ForyCodec[List[PaymentMethod]] = ForyCodec.derived
  *
  * import ForyCodec.*
  * PaymentMethod("card", Some("4242")).asJson               // {"kind":"card","last4":"4242"}
  * json.decodeAs[List[PaymentMethod]]                       // List(PaymentMethod(...), ...)
  * }}}
  */
trait ForyCodec[T] {

  def typeRef: TypeRef[T]
  def write(value: T): String
  def writeBytes(value: T): Array[Byte]
  def read(json: String): T
  def read(bytes: Array[Byte]): T

}

object ForyCodec {

  def apply[T](using codec: ForyCodec[T]): ForyCodec[T] = codec

  /**
    * The codec for `T`, for `derives ForyCodec` or `given ForyCodec[X] = ForyCodec.derived`.
    *
    * It has to be `inline`: `ScalaTypeRef[T]` is a macro that reads `T`'s type, and inside an
    * ordinary method `T` is abstract. Inlined, the call expands where the codec is derived, with
    * the concrete type, so the macro sees `List[PaymentMethod]` and not just `T`. It runs once per
    * derived codec, not on every read.
    *
    * The `ForyJson` is a given in scope at the derivation site, or `ForyJsonSyntax.defaultForyJson`
    * if there is none, so `derives` works without an import.
    */
  inline def derived[T](using fj: ForyJson = ForyJsonSyntax.defaultForyJson): ForyCodec[T] =
    fromTypeRef(ScalaTypeRef[T], fj)

  /**
    * A codec from a `TypeRef` built some other way.
    */
  def fromTypeRef[T](ref: TypeRef[T], fj: ForyJson): ForyCodec[T] = new ForyCodec[T] {
    val typeRef: TypeRef[T]               = ref
    def write(value: T): String           = fj.toJson(value, ref)
    def writeBytes(value: T): Array[Byte] = fj.toJsonBytes(value, ref)
    def read(json: String): T             = fj.fromJson(json, ref)
    def read(bytes: Array[Byte]): T       = fj.fromJson(bytes, ref)
  }

  extension [T](value: T)(using codec: ForyCodec[T]) {

    def asJson: String           = codec.write(value)
    def asJsonBytes: Array[Byte] = codec.writeBytes(value)

  }

  extension (json: String) {
    def decodeAs[T](using codec: ForyCodec[T]): T = codec.read(json)
  }

  extension (bytes: Array[Byte]) {
    def decodeAs[T](using codec: ForyCodec[T]): T = codec.read(bytes)
  }

}
