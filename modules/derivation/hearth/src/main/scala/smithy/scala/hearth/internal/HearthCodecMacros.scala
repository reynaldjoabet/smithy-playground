package smithy.scala.hearth
package internal

import scala.quoted.*

import smithy.scala.runtime.*
import hearth.MacroCommonsScala3

/**
  * The Scala 3 adapter: Hearth's `MacroCommonsScala3` with the derivation mixed in.
  */
private[hearth] final class HearthCodecMacros(q: Quotes)
    extends MacroCommonsScala3(using q),
      HearthCodecMacrosImpl

private[hearth] object HearthCodecMacros {

  def deriveImpl[A: Type](schema: Expr[Schema])(using q: Quotes): Expr[SchemaCodec[A]] =
    new HearthCodecMacros(q).deriveCodec[A](schema)

  def enumValuesImpl[E: Type](using q: Quotes): Expr[List[E]] =
    new HearthCodecMacros(q).deriveEnumValues[E]

}
