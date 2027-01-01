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
      HearthCodecMacrosImpl {

  /**
    * Checks whether a structure's default-value getter for member `index` trivially returns
    * `scala.None` (as generated Smithy optional members `foo: Option[T] = None` do). When true,
    * `readStructure` initializes the member directly to `None` without allocating a `seen` bit.
    */
  override protected def isDefaultNone[B: this.Type](memberIndex: Int): Boolean = {
    import q.reflect.*
    val tpe = summon[this.Type[B]].asInstanceOf[scala.quoted.Type[B]]
    scala.util
      .Try {
        val companion = TypeRepr.of[B](using tpe).typeSymbol.companionModule
        val getter    = companion.methodMember(s"$$lessinit$$greater$$default$$${memberIndex + 1}")
        getter.headOption.exists { sym =>
          sym.tree match {
            case DefDef(_, _, _, Some(rhs @ (_: Ident | _: Select))) =>
              rhs.tpe =:= TypeRepr.of[None.type]
            case _ => false
          }
        }
      }
      .getOrElse(false)
  }

}

private[hearth] object HearthCodecMacros {

  def deriveImpl[A: Type](schema: Expr[Schema])(using q: Quotes): Expr[SchemaCodec[A]] =
    new HearthCodecMacros(q).deriveCodec[A](schema)

  def enumValuesImpl[E: Type](using q: Quotes): Expr[List[E]] =
    new HearthCodecMacros(q).deriveEnumValues[E]

}
