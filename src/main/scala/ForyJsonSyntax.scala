package example

import org.apache.fory.json.ForyJson
import org.apache.fory.json.scala.ForyJsonScala
import org.apache.fory.reflect.TypeRef
import scala.reflect.ClassTag

object ForyJsonSyntax {
  // Single thread-safe instance reused across the app
  given defaultForyJson: ForyJson = ForyJsonScala.builder().build()

  extension [T](value: T) {
    inline def toJson(using fj: ForyJson): String = {
      fj.toJson(value)
    }

    inline def toJsonBytes(using fj: ForyJson): Array[Byte] = {
      fj.toJsonBytes(value)
    }
  }

  extension (json: String) {
    inline def fromJson[T](using fj: ForyJson, ct: ClassTag[T]): T = {
      fj.fromJson(json, ct.runtimeClass.asInstanceOf[Class[T]])
    }

    // For generic roots like List[PaymentMethod] or Map[String, TransferRequest]:
    // json.fromJsonRef(ScalaTypeRef[List[PaymentMethod]]). ScalaTypeRef is an object whose apply returns a TypeRef.
    inline def fromJsonRef[T](ref: TypeRef[T])(using fj: ForyJson): T = {
      fj.fromJson(json, ref)
    }
  }
}
