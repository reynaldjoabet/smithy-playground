package smithy.scala.runtime

import scala.compiletime.erasedValue
import scala.compiletime.error
import scala.compiletime.summonInline

/**
  * How to build one modelled error from a response body.
  */
final class ErrorType(val schema: Schema, val read: ShapeReader => ServiceException)

/**
  * Maps error codes from the wire to generated error classes (smithy-java's `TypeRegistry`).
  */
final class TypeRegistry(types: Seq[ErrorType]) {

  private val byId   = types.map(t => t.schema.id -> t).toMap
  private val byName = types.map(t => t.schema.id.name -> t).toMap

  /**
    * Accepts a full shape id or a bare name, as protocols send either.
    */
  def find(code: String): Option[ErrorType] =
    if (code.contains('#'))
      byId.get(ShapeId.parse(code)).orElse(byName.get(ShapeId.parse(code).name))
    else byName.get(code)

  /**
    * The one error bound to this HTTP status with `@httpError`, for responses that carry no error
    * code. None when no error, or more than one, uses the status: the response can't be told apart
    * then.
    */
  def all: Seq[ErrorType] = types

  def findByStatus(status: Int): Option[ErrorType] =
    types.filter(_.schema.traitValue(Traits.HttpError).contains(status.toString)) match {
      case Seq(only) => Some(only)
      case _         => None
    }

}

object TypeRegistry {

  /**
    * A registry from a tuple of error types, `TypeRegistry.of[A *: B *: EmptyTuple]`. The tuple is
    * walked at compile time: each type's codec is summoned, and a type that isn't a
    * `ServiceException` is a compile error rather than a runtime surprise.
    */
  inline def of[Es <: Tuple]: TypeRegistry = new TypeRegistry(errorTypes[Es])

  private inline def errorTypes[Es <: Tuple]: List[ErrorType] = inline erasedValue[Es] match {
    case _: EmptyTuple => Nil
    case _: (e *: es)  =>
      inline erasedValue[e] match {
        case _: ServiceException =>
          val codec = summonInline[SchemaCodec[e]]
          ErrorType(
            codec.schema,
            r => codec.read(r, codec.schema).asInstanceOf[ServiceException]
          ) :: errorTypes[es]
        case _ => error("TypeRegistry.of: every error type must extend ServiceException")
      }
  }

}
