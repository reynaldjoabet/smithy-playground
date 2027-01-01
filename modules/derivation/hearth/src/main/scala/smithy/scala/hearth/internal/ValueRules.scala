package smithy.scala.hearth
package internal

import smithy.scala.runtime.*
import hearth.fp.effect.*
import hearth.fp.instances.*
import hearth.fp.syntax.*
import hearth.std.*
import hearth.MacroCommons

private[hearth] trait ValueRules { this: HearthCodecMacrosImpl & MacroCommons & StdExtensions =>

  // ------------------------------------------------------------------------------------------------ Java enums

  /**
    * A Java enum's constants by name, in declaration order: `java.time.DayOfWeek` gives `MONDAY` to
    * `SUNDAY`. Since Hearth 0.4.6 this works for an enum read from a class file (the JDK, a library
    * jar) too, where it used to find no constants. Such an enum also parses as an `Enum` now, so
    * this rule has to come before the union rule, which would write a constant as a union member.
    */
  private def javaEnumConstants[B: Type]: Either[String, List[(name: String, value: Expr[B])]] =
    if (!Type.isJavaEnum[B]) Left("not a Java enum")
    else
      Enum
        .parse[B]
        .toEither
        .map(_.directChildren.toList.flatMap { case (name, child) =>
          import child.Underlying as C
          Expr.singletonOf[C].map(constant => (name = name, value = constant.upcast[B]))
        })

  /**
    * A Java enum constant, written as its name, as a Smithy string enum is: `MONDAY` is `"MONDAY"`.
    */
  protected def writeJavaEnum[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  ): Either[String, Expr[Unit]] =
    javaEnumConstants[B].map { _ =>
      Expr.quote(
        Expr
          .splice(w)
          .writeString(Expr.splice(s), Expr.splice(v).asInstanceOf[java.lang.Enum[?]].name())
      )
    }

  /**
    * A Java enum constant, read by name; a name that isn't one of its constants is a
    * SerializationException.
    */
  protected def readJavaEnum[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): Either[String, Expr[B]] = {
    given Type[String] = Types.String
    javaEnumConstants[B].map { constants =>
      val known = Expr(constants.map(_.name).mkString(", "))
      Expr.quote {
        val name = Expr.splice(r).readString(Expr.splice(s))
        Expr.splice(
          matchOnLiteral[String, B](
            Expr.quote(name),
            constants.map(c => Expr(c.name) -> c.value),
            Expr.quote(
              smithy.scala.hearth.HearthCodec
                .unknownEnumConstant(name, Expr.splice(known), Expr.splice(s))
            )
          )
        )
      }
    }
  }

  // ------------------------------------------------------------------------------------------------ value types

  /**
    * A value type is written as the value it wraps: an `AnyVal` class, a Scala 3 opaque type, a
    * Java boxed primitive, or any type a Hearth `IsValueType` extension on the classpath
    * recognises. Without this rule an `AnyVal` case class would be taken for a structure and
    * written as `{"value": ...}`.
    */
  protected def writeValueType[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using DerivationContext): Attempt[Expr[Unit]] =
    Type[B] match {
      case _ if Type.isNamedTuple[B] => MIO.pure(Left("a named tuple, not a value type"))
      case IsValueType(isValueType)  =>
        import isValueType.Underlying as Inner
        given Type[Unit] = Types.Unit
        shapeWriter[Inner].map { write =>
          val written = write(w, s, isValueType.value.unwrap(v))
          // A Java boxed primitive can be null, which is written as null instead of failing to unwrap.
          Right(
            if (isJavaBoxed[B])
              Expr.quote(
                if (Expr.splice(v).asInstanceOf[AnyRef] eq null)
                  Expr.splice(w).writeNull(Expr.splice(s))
                else Expr.splice(written)
              )
            else written
          )
        }
      case _ => MIO.pure(Left("not a value type"))
    }

  /**
    * The eight `java.lang` boxes: value types in Hearth, but nullable, unlike `AnyVal`s.
    */
  private lazy val javaBoxed: IArray[??] = IArray(
    Type.of[java.lang.Boolean].as_??,
    Type.of[java.lang.Byte].as_??,
    Type.of[java.lang.Short].as_??,
    Type.of[java.lang.Integer].as_??,
    Type.of[java.lang.Long].as_??,
    Type.of[java.lang.Float].as_??,
    Type.of[java.lang.Double].as_??,
    Type.of[java.lang.Character].as_??
  )

  protected def isJavaBoxed[B: Type]: Boolean = javaBoxed.exists { boxed =>
    import boxed.Underlying as Boxed
    Type[B] =:= Type[Boxed]
  }

  /**
    * Reads the wrapped value, then wraps it. A smart constructor (`Either[String, B]`) that rejects
    * the value is a `SerializationException` naming the member, so validation runs while the input
    * is read.
    */
  protected def readValueType[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using DerivationContext): Attempt[Expr[B]] =
    Type[B] match {
      case _ if Type.isNamedTuple[B] => MIO.pure(Left("a named tuple, not a value type"))
      case IsValueType(isValueType)  =>
        import isValueType.Underlying as Inner
        val wrap = isValueType.value.wrap
        Log.info(
          s"${Type.prettyPrint[B]} wraps ${Type.prettyPrint[Inner]} with ${wrap.getClass.getSimpleName}"
        ) >>
          (wrap match {
            case CtorLikeOf.PlainValue(ctor, _) =>
              shapeReader[Inner].map { read =>
                val wrapped = ctor(read(r, s))
                Right(
                  if (isJavaBoxed[B])
                    Expr.quote(
                      if (Expr.splice(r).isNull) null.asInstanceOf[B] else Expr.splice(wrapped)
                    )
                  else wrapped
                )
              }
            case CtorLikeOf.EitherStringOrValue(ctor, _) =>
              given Type[Either[String, B]] = Type.of[Either[String, B]]
              shapeReader[Inner].map { read =>
                Right(Expr.quote {
                  Expr.splice(ctor(read(r, s))) match {
                    case Right(value)  => value
                    case Left(message) =>
                      smithy.scala.hearth.HearthCodec.invalidValue(Expr.splice(s), message)
                  }
                })
              }
            case other =>
              MIO.fail(
                DerivationError
                  .UnsupportedValueType(Type.plainPrint[B], other.getClass.getSimpleName)
              )
          })
      case _ => MIO.pure(Left("not a value type"))
    }

}
