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
    * Branches on an optional value without allocating a `Function1` closure for standard
    * `scala.Option[Item]` (falling back to `isOption.fold` for custom `IsOption` extensions).
    */
  protected def writeOptionValue[B: Type, Item: Type](
      isOption: IsOptionOf[B, Item],
      value: Expr[B],
      onEmpty: Option[Expr[Unit]],
      onSome: Expr[Item] => Expr[Unit]
  ): Expr[Unit] = {
    given UnitT: Type[Unit]        = Types.Unit
    given OptT: Type[Option[Item]] = Types.Option[Item]
    if (Type[B] =:= Types.Option[Item]) {
      val opt = value.asInstanceOf[Expr[Option[Item]]]
      onEmpty match {
        case None =>
          Expr.quote {
            val o = Expr.splice(opt)
            if (o.isDefined) Expr.splice(onSome(Expr.quote(o.get)))
          }
        case Some(empty) =>
          Expr.quote {
            val o = Expr.splice(opt)
            if (o.isDefined) Expr.splice(onSome(Expr.quote(o.get)))
            else Expr.splice(empty)
          }
      }
    } else
      isOption.fold[Unit](value)(onEmpty = onEmpty.getOrElse(Expr.quote(())), onSome = onSome)
  }

  /**
    * In a list or map an empty Option is a null (a `@sparse` collection); structures leave it out
    * instead.
    */
  protected def writeOption[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using DerivationContext): Attempt[Expr[Unit]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        shapeWriter[Item].map { write =>
          Right(
            writeOptionValue[B, Item](
              isOption.value,
              v,
              onEmpty = Some(Expr.quote(Expr.splice(w).writeNull(Expr.splice(s)))),
              onSome = item => write(w, s, item)
            )
          )
        }
      case _ => MIO.pure(Left("not an Option"))
    }

  protected def readOption[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using DerivationContext): Attempt[Expr[B]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        shapeReader[Item].map { read =>
          Right(Expr.quote {
            if (Expr.splice(r).isNull) Expr.splice(isOption.value.empty)
            else Expr.splice(isOption.value.of(read(r, s)))
          })
        }
      case _ => MIO.pure(Left("not an Option"))
    }

  // ------------------------------------------------------------------------------------------------ lists and maps

  /**
    * Zero-allocation empty singleton for standard immutable collections (`List`, `Vector`, `Set`,
    * `Map`), used to skip `seen` tracking and `Factory.newBuilder` when a collection member is
    * absent.
    */
  protected def emptyCollectionSingleton[F: Type]: Option[Expr[F]] = Type[F] match {
    case IsCollection(isCollection) =>
      import isCollection.Underlying as Item
      isCollection.value.asMap match {
        case Some(isMap) =>
          import isMap.{Key, Value}
          if (Type[F] =:= Types.Map[Key, Value])
            Some(Expr.quote(scala.collection.immutable.Map.empty[Key, Value]).asInstanceOf[Expr[F]])
          else None
        case None =>
          if (Type[F] =:= Types.List[Item])
            Some(Expr.quote(scala.collection.immutable.Nil).asInstanceOf[Expr[F]])
          else if (Type[F] =:= Types.Vector[Item])
            Some(Expr.quote(scala.collection.immutable.Vector.empty[Item]).asInstanceOf[Expr[F]])
          else if (Type[F] =:= Types.Set[Item])
            Some(Expr.quote(scala.collection.immutable.Set.empty[Item]).asInstanceOf[Expr[F]])
          else None
      }
    case _ => None
  }

  protected def writeListOrMap[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using DerivationContext): Attempt[Expr[Unit]] = {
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
              elementWriter[Value].map { write =>
                if (Type[B] =:= Types.Map[String, Value]) {
                  given MapT: Type[Map[String, Value]] = Types.Map[String, Value]
                  val map                              = v.asInstanceOf[Expr[Map[String, Value]]]
                  Right(Expr.quote {
                    val entries = Expr.splice(map)
                    val m       = Expr.splice(s).memberAt(1)
                    Expr.splice(w).writeMap(Expr.splice(s), entries.size) { mw =>
                      val it = entries.iterator
                      while (it.hasNext) {
                        val kv = it.next()
                        mw.writeEntry(kv._1)(vw =>
                          Expr.splice(write(Expr.quote(vw), Expr.quote(m), Expr.quote(kv._2)))
                        )
                      }
                    }
                  })
                } else {
                  val pairs = isCollection.value.asIterable(v)
                  Right(
                    Expr.quote {
                      val all = Expr.splice(pairs)
                      val m   = Expr.splice(s).memberAt(1)
                      Expr.splice(w).writeMap(Expr.splice(s), all.size) { mw =>
                        all.foreach { pair =>
                          mw.writeEntry(Expr.splice(isMap.key(Expr.quote(pair)).upcast[String])) {
                            vw =>
                              Expr.splice(
                                write(Expr.quote(vw), Expr.quote(m), isMap.value(Expr.quote(pair)))
                              )
                          }
                        }
                      }
                    }
                  )
                }
              }
          case None =>
            elementWriter[Item].map { write =>
              if (Type[B] =:= Types.List[Item]) {
                given ListT: Type[List[Item]] = Types.List[Item]
                val list                      = v.asInstanceOf[Expr[List[Item]]]
                Right(Expr.quote {
                  val xs = Expr.splice(list)
                  val m  = Expr.splice(s).memberAt(0)
                  Expr.splice(w).writeList(Expr.splice(s), xs.size) { lw =>
                    var cur = xs
                    while (cur.nonEmpty) {
                      Expr.splice(write(Expr.quote(lw), Expr.quote(m), Expr.quote(cur.head)))
                      cur = cur.tail
                    }
                  }
                })
              } else {
                val items = isCollection.value.asIterable(v)
                Right(Expr.quote {
                  val all = Expr.splice(items)
                  val m   = Expr.splice(s).memberAt(0)
                  Expr.splice(w).writeList(Expr.splice(s), all.size) { lw =>
                    all.foreach(item =>
                      Expr.splice(write(Expr.quote(lw), Expr.quote(m), Expr.quote(item)))
                    )
                  }
                })
              }
            }
        }
      case _ => MIO.pure(Left("not a collection"))
    }
  }

  /**
    * Writes a list element or map value. Like [[shapeWriter]], except that a codec provided for an
    * Option says with `isEmpty` which values are nulls.
    */
  private def elementWriter[X: Type](using DerivationContext): MIO[ShapeWrite[X]] = {
    given UnitT: Type[Unit] = Types.Unit
    Type[X] match {
      case IsOption(_) =>
        providedCodec[X].flatMap {
          case Some(codec) =>
            MIO.pure((w, s, v) =>
              Expr.quote(
                smithy.scala.hearth.HearthCodec.writeOptionalElement(
                  Expr.splice(codec),
                  Expr.splice(w),
                  Expr.splice(s),
                  Expr.splice(v)
                )
              )
            )
          case None => shapeWriter[X]
        }
      case _ => shapeWriter[X]
    }
  }

  /**
    * What a null element of a list or map is read as, if `isKept`.
    */
  private final case class NullElement[X](isKept: Expr[Boolean], element: Expr[X])

  /**
    * A null element is kept as `None` where the element type is an Option (or as whatever a codec
    * provided for that Option makes of it), else it is skipped.
    */
  private def nullElement[X: Type](using DerivationContext): MIO[Option[NullElement[X]]] =
    Type[X] match {
      case IsOption(isOption) =>
        providedCodec[X].map {
          case Some(codec) =>
            val element =
              Expr.quote(smithy.scala.hearth.HearthCodec.nullElement(Expr.splice(codec)))
            Some(
              NullElement(
                Expr.quote(Expr.splice(element).isDefined),
                Expr.quote(Expr.splice(element).get)
              )
            )
          case None => Some(NullElement(Expr(true), isOption.value.empty))
        }
      case _ => MIO.pure(None)
    }

  protected def readListOrMap[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using DerivationContext): Attempt[Expr[B]] = {
    given SchemaT: Type[Schema] = Types.Schema
    given StringT: Type[String] = Types.String
    given UnitT: Type[Unit]     = Types.Unit
    Type[B] match {
      case IsCollection(isCollection) =>
        import isCollection.Underlying as Item
        import isCollection.value.CtorResult
        buildCollection[Item, CtorResult, B](isCollection.value.build, s) match {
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
                  for {
                    read   <- nonNullShapeReader[Value]
                    ifNull <- nullElement[Value]
                  } yield {
                    def entry(k: Expr[String], value: Expr[Value]): Expr[Item] =
                      isMap.pair(k.asInstanceOf[Expr[Key]], value)
                    Right(Expr.quote {
                      val b = Expr.splice(factory).newBuilder
                      val m = Expr.splice(s).memberAt(1)
                      Expr.splice(r).readMap(Expr.splice(s)) { (k, vr) =>
                        if (!vr.isNull)
                          b.addOne(
                            Expr.splice(entry(Expr.quote(k), read(Expr.quote(vr), Expr.quote(m))))
                          ): Unit
                        else
                          Expr.splice(ifNull match {
                            case Some(none) =>
                              Expr.quote {
                                if (Expr.splice(none.isKept))
                                  b.addOne(Expr.splice(entry(Expr.quote(k), none.element))): Unit
                              }
                            case None => Expr.quote(())
                          })
                      }
                      Expr.splice(finish(Expr.quote(b)))
                    })
                  }
              case None =>
                for {
                  read   <- nonNullShapeReader[Item]
                  ifNull <- nullElement[Item]
                } yield Right(Expr.quote {
                  val b = Expr.splice(factory).newBuilder
                  val m = Expr.splice(s).memberAt(0)
                  Expr.splice(r).readList(Expr.splice(s)) { er =>
                    if (!er.isNull)
                      b.addOne(Expr.splice(read(Expr.quote(er), Expr.quote(m)))): Unit
                    else
                      Expr.splice(ifNull match {
                        case Some(none) =>
                          Expr.quote {
                            if (Expr.splice(none.isKept))
                              b.addOne(Expr.splice(none.element)): Unit
                          }
                        case None => Expr.quote(())
                      })
                  }
                  Expr.splice(finish(Expr.quote(b)))
                })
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
  private def buildCollection[Item: Type, R: Type, B: Type](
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
