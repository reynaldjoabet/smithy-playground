package smithy.scala.hearth
package internal

import smithy.scala.runtime.*
import hearth.fp.effect.*
import hearth.fp.instances.*
import hearth.fp.syntax.*
import hearth.std.*
import hearth.MacroCommons

private[hearth] trait CollectionRules {
  this: HearthCodecMacrosImpl & MacroCommons & StdExtensions =>

  // ------------------------------------------------------------------------------------------------ Option

  /**
    * In a list or map an empty Option is a null (a `@sparse` collection); structures leave it out
    * instead.
    */
  protected def writeOption[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using Shared): Attempt[Expr[Unit]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        given Type[Unit] = Types.Unit
        writer[Item].map { write =>
          Right(
            isOption.value.fold[Unit](v)(
              onEmpty = Expr.quote(Expr.splice(w).writeNull(Expr.splice(s))),
              onSome = item => write(w, s, item)
            )
          )
        }
      case _ => MIO.pure(Left("not an Option"))
    }

  protected def readOption[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using Shared): Attempt[Expr[B]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        reader[Item].map { read =>
          Right(Expr.quote {
            if (Expr.splice(r).isNull) Expr.splice(isOption.value.empty)
            else Expr.splice(isOption.value.of(read(r, s)))
          })
        }
      case _ => MIO.pure(Left("not an Option"))
    }

  // ------------------------------------------------------------------------------------------------ lists and maps

  protected def writeCollection[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using Shared): Attempt[Expr[Unit]] = {
    given UnitT: Type[Unit]     = Types.Unit
    given SchemaT: Type[Schema] = Types.Schema
    given StringT: Type[String] = Types.String
    Type[B] match {
      case IsCollection(isCollection) =>
        import isCollection.Underlying as Item
        isCollection.value.asMap match {
          case Some(isMap) =>
            import isMap.{Key, Value}
            if (!(Type[Key] =:= Types.String))
              MIO.fail(DerivationError.UnsupportedMapKey(Type.plainPrint[B], Type.plainPrint[Key]))
            else
              writer[Value].map { write =>
                val pairs = isCollection.value.asIterable(v)
                Right(Expr.quote {
                  val all = Expr.splice(pairs)
                  val m   = Expr.splice(s).members(1)
                  Expr.splice(w).writeMap(Expr.splice(s), all.size) { mw =>
                    all.foreach { pair =>
                      mw.writeEntry(Expr.splice(isMap.key(Expr.quote(pair)).upcast[String])) { vw =>
                        Expr.splice(
                          write(Expr.quote(vw), Expr.quote(m), isMap.value(Expr.quote(pair)))
                        )
                      }
                    }
                  }
                })
              }
          case None =>
            writer[Item].map { write =>
              val items = isCollection.value.asIterable(v)
              Right(Expr.quote {
                val all = Expr.splice(items)
                val m   = Expr.splice(s).members(0)
                Expr.splice(w).writeList(Expr.splice(s), all.size) { lw =>
                  all.foreach(item =>
                    Expr.splice(write(Expr.quote(lw), Expr.quote(m), Expr.quote(item)))
                  )
                }
              })
            }
        }
      case _ => MIO.pure(Left("not a collection"))
    }
  }

  /**
    * What a null element of a list or map becomes: `None` where the element type is an Option, else
    * it is skipped.
    */
  private def nullElement[X: Type]: Option[Expr[X]] = Type[X] match {
    case IsOption(isOption) => Some(isOption.value.empty)
    case _                  => None
  }

  protected def readCollection[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using Shared): Attempt[Expr[B]] = {
    given SchemaT: Type[Schema] = Types.Schema
    given StringT: Type[String] = Types.String
    given UnitT: Type[Unit]     = Types.Unit
    Type[B] match {
      case IsCollection(isCollection) =>
        import isCollection.Underlying as Item
        import isCollection.value.CtorResult
        finishCollection[Item, CtorResult, B](isCollection.value.build, s) match {
          case Left(error)   => MIO.fail(error)
          case Right(finish) =>
            val factory = isCollection.value.factory
            isCollection.value.asMap match {
              case Some(isMap) =>
                import isMap.{Key, Value}
                if (!(Type[Key] =:= Types.String))
                  MIO.fail(
                    DerivationError.UnsupportedMapKey(Type.plainPrint[B], Type.plainPrint[Key])
                  )
                else
                  nonNullReader[Value].map { read =>
                    def entry(k: Expr[String], value: Expr[Value]): Expr[Item] =
                      isMap.pair(k.asInstanceOf[Expr[Key]], value)
                    Right(nullElement[Value] match {
                      case Some(none) =>
                        Expr.quote {
                          val b = Expr.splice(factory).newBuilder
                          val m = Expr.splice(s).members(1)
                          Expr.splice(r).readMap(Expr.splice(s)) { (k, vr) =>
                            if (!vr.isNull)
                              b.addOne(
                                Expr
                                  .splice(entry(Expr.quote(k), read(Expr.quote(vr), Expr.quote(m))))
                              ): Unit
                            else
                              b.addOne(Expr.splice(entry(Expr.quote(k), none))): Unit
                          }
                          Expr.splice(finish(Expr.quote(b)))
                        }
                      case None =>
                        Expr.quote {
                          val b = Expr.splice(factory).newBuilder
                          val m = Expr.splice(s).members(1)
                          Expr.splice(r).readMap(Expr.splice(s)) { (k, vr) =>
                            if (!vr.isNull) {
                              b.addOne(
                                Expr
                                  .splice(entry(Expr.quote(k), read(Expr.quote(vr), Expr.quote(m))))
                              ): Unit
                            }
                          }
                          Expr.splice(finish(Expr.quote(b)))
                        }
                    })
                  }
              case None =>
                nonNullReader[Item].map { read =>
                  Right(nullElement[Item] match {
                    case Some(none) =>
                      Expr.quote {
                        val b = Expr.splice(factory).newBuilder
                        val m = Expr.splice(s).members(0)
                        Expr.splice(r).readList(Expr.splice(s)) { er =>
                          if (!er.isNull)
                            b.addOne(Expr.splice(read(Expr.quote(er), Expr.quote(m)))): Unit
                          else
                            b.addOne(Expr.splice(none)): Unit
                        }
                        Expr.splice(finish(Expr.quote(b)))
                      }
                    case None =>
                      Expr.quote {
                        val b = Expr.splice(factory).newBuilder
                        val m = Expr.splice(s).members(0)
                        Expr.splice(r).readList(Expr.splice(s)) { er =>
                          if (!er.isNull) {
                            b.addOne(Expr.splice(read(Expr.quote(er), Expr.quote(m)))): Unit
                          }
                        }
                        Expr.splice(finish(Expr.quote(b)))
                      }
                  })
                }
            }
        }
      case _ => MIO.pure(Left("not a collection"))
    }
  }

  /**
    * Turns a filled builder into the collection, through Hearth's `build` for that collection type:
    * a plain constructor (`List`, `Vector`, `Map`, ...), or a validating one returning
    * `Either[String, B]` (cats' `NonEmptyList` refuses an empty list), whose `Left` is a
    * `SerializationException` naming the member.
    */
  private def finishCollection[Item: Type, R: Type, B: Type](
      build: CtorLikeOf[scala.collection.mutable.Builder[Item, R], B],
      s: Expr[Schema]
  ): Either[DerivationError, Expr[scala.collection.mutable.Builder[Item, R]] => Expr[B]] =
    build match {
      case CtorLikeOf.PlainValue(ctor, _)          => Right(ctor)
      case CtorLikeOf.EitherStringOrValue(ctor, _) =>
        given Type[Either[String, B]] = Type.of[Either[String, B]]
        Right(builder =>
          Expr.quote {
            Expr.splice(ctor(builder)) match {
              case Right(value)  => value
              case Left(message) =>
                smithy.scala.hearth.HearthCodec.invalidValue(Expr.splice(s), message)
            }
          }
        )
      case other =>
        Left(
          DerivationError.UnsupportedCollection(Type.plainPrint[B], other.getClass.getSimpleName)
        )
    }

}
