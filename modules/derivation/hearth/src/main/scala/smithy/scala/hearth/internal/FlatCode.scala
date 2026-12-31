package smithy.scala.hearth
package internal

import hearth.fp.data.NonEmptyVector
import hearth.fp.syntax.*
import hearth.MacroCommons

/**
  * Generated code whose depth doesn't grow with the number of members or values. After Kindlings'
  * `FlatNameDispatch` (Apache 2.0, https://github.com/kubuszok/kindlings).
  *
  * Folding expressions into each other (`a :: (b :: ...)`, `if .. else (if .. else ...)`) nests the
  * tree once per element, and the compiler walks trees recursively: an enum of 200 values or a
  * structure of 120 members overflowed its stack. Long code is also cut into local defs of
  * [[ChunkSize]] elements each, since HotSpot never compiles a method above 8,000 bytes.
  */
private[hearth] trait FlatCode { this: MacroCommons =>

  protected inline val ChunkSize = 64

  /**
    * `List(e1, e2, ...)`.
    */
  protected def listOf[A: Type](items: List[Expr[A]]): Expr[List[A]] =
    if (items.isEmpty) Expr.quote(List.empty[A])
    else Expr.quote(List[A](Expr.splice(VarArgs.from[A](items))*))

  /**
    * `scrutinee match { case <literal> => <result> ... case _ => <default> }`, for Int and String
    * literals: the compiler emits a switch. `scrutinee` must be cheap and pure, as every chunk
    * evaluates it.
    */
  protected def matchOnLiteral[S: Type, A: Type](
      scrutinee: Expr[S],
      cases: List[(Expr[S], Expr[A])],
      default: Expr[A]
  ): Expr[A] =
    chunked[(Expr[S], Expr[A]), A](cases, default) { (chunk, next) =>
      val literals = chunk.map { case (literal, result) =>
        MatchCase.eqValue[S](literal, FreshName.FromPrefix("literal")).map(_ => result)
      }
      val other = MatchCase.typeMatch[S](FreshName.FromPrefix("other")).map(_ => next)
      NonEmptyVector
        .fromVector((literals :+ other).toVector)
        .fold(next)(all => MatchCase.matchOn[S, A](scrutinee)(all))
    }

  /**
    * The statements one after the other, without appending a trailing `()` on the last chunk.
    */
  protected def inOrder(statements: List[Expr[Unit]]): Expr[Unit] = {
    given Type[Unit] = Type.of[Unit]
    if (statements.isEmpty) Expr.quote(())
    else if (statements.size <= ChunkSize) balanced(statements.toVector)
    else {
      val (cache, first) =
        statements
          .grouped(ChunkSize)
          .toList
          .zipWithIndex
          .foldRight(
            (ValDefsCache.empty, Option.empty[Expr[Unit]])
          ) { case ((chunk, index), (defs, next)) =>
            val key   = s"chunk$index"
            val body  = balanced((chunk ++ next).toVector)
            val built = ValDefBuilder
              .ofDef0[Unit](FreshName.FromPrefix("chunk"))
              .buildCachedWith(defs, key)(_ => body)
            (built, Some(built.get0Ary[Unit](key).getOrElse(body)))
          }
      cache.toValDefs.use(_ => first.get)
    }
  }

  /**
    * A tree of blocks as deep as the logarithm of their number.
    */
  private def balanced(statements: Vector[Expr[Unit]]): Expr[Unit] =
    if (statements.size == 1) statements.head
    else {
      val (first, second) = statements.splitAt(statements.size / 2)
      Expr.quote { Expr.splice(balanced(first)); Expr.splice(balanced(second)) }
    }

  /**
    * `code` for each chunk, given what follows the chunk: a call of the next chunk's local def, or
    * `last`. A single chunk needs no def.
    */
  private def chunked[X, A: Type](items: List[X], last: Expr[A])(
      code: (List[X], Expr[A]) => Expr[A]
  ): Expr[A] =
    if (items.isEmpty) last
    else if (items.size <= ChunkSize) code(items, last)
    else {
      val (cache, first) =
        items.grouped(ChunkSize).toList.zipWithIndex.foldRight((ValDefsCache.empty, last)) {
          case ((chunk, index), (defs, next)) =>
            val key   = s"chunk$index"
            val body  = code(chunk, next)
            val built = ValDefBuilder
              .ofDef0[A](FreshName.FromPrefix("chunk"))
              .buildCachedWith(defs, key)(_ => body)
            (built, built.get0Ary[A](key).getOrElse(body))
        }
      cache.toValDefs.use(_ => first)
    }

}
