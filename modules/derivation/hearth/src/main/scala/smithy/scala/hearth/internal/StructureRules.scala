package smithy.scala.hearth
package internal

import smithy.scala.runtime.*
import hearth.fp.effect.*
import hearth.fp.instances.*
import hearth.fp.syntax.*
import hearth.std.*
import hearth.MacroCommons

private[hearth] trait StructureRules { this: HearthCodecMacrosImpl & MacroCommons & StdExtensions =>

  // ------------------------------------------------------------------------------------------------ structures

  protected def writeStructure[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using Shared): Attempt[Expr[Unit]] = {
    given UnitT: Type[Unit]                                   = Types.Unit
    given MembersT: Type[IndexedSeq[Schema]]                  = Types.Members
    val fieldsResult: Either[String, List[(String, Expr_??)]] =
      CaseClass.parse[B].toEither match {
        case Right(_) if Type.isObject[B] || Type.isVal[B] => Left("a singleton")
        case Right(caseClass)                              => Right(caseClass.caseFieldValuesAt(v).toList)
        case Left(reason)                                  =>
          NamedTuple.parse[B].toEither match {
            case Left(_)   => Left(reason)
            case Right(nt) =>
              Right(nt.fields.zipWithIndex.map { case ((name, fieldTpe), index) =>
                import fieldTpe.Underlying as F
                name -> Expr
                  .quote(
                    Expr
                      .splice(v)
                      .asInstanceOf[Product]
                      .productElement(Expr.splice(Expr(index)))
                      .asInstanceOf[F]
                  )
                  .as_??
              })
          }
      }
    fieldsResult match {
      case Left(reason)  => MIO.pure(Left(reason))
      case Right(fields) =>
        // One statement per field, in member order; fields are derived in parallel so every failure is reported.
        fields.zipWithIndex
          .parTraverse { case ((name, field), index) =>
            import field.{Underlying as F, value as fieldValue}
            Log.namedScope(s"field $name: ${Type.prettyPrint[F]}")(
              fieldWriter[F](fieldValue, index)
            )
          }
          .map { statements =>
            Right(
              if (statements.isEmpty)
                Expr.quote(Expr.splice(w).writeStruct(Expr.splice(s))(_ => ()))
              else
                Expr.quote {
                  Expr.splice(w).writeStruct(Expr.splice(s)) { sw =>
                    val ms = Expr.splice(s).members
                    Expr.splice(inOrder(statements.map(_(Expr.quote(sw), Expr.quote(ms)))))
                  }
                }
            )
          }
    }
  }

  /**
    * A structure member: an empty Option is left out (an empty `@idempotencyToken` String, or an
    * opaque type bounded by String, gets a fresh token).
    */
  private def fieldWriter[F: Type](
      value: Expr[F],
      index: Int
  )(using Shared): MIO[(Expr[ShapeWriter], Expr[IndexedSeq[Schema]]) => Expr[Unit]] = {
    given UnitT: Type[Unit]                                = Types.Unit
    given SchemaT: Type[Schema]                            = Types.Schema
    def member(ms: Expr[IndexedSeq[Schema]]): Expr[Schema] =
      Expr.quote(Expr.splice(ms)(Expr.splice(Expr(index))))
    Type[F] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        writer[Item].map { write => (sw, ms) =>
          val ifEmpty =
            if (Type[Item] <:< Types.String)
              Expr.quote {
                val m = Expr.splice(member(ms))
                if (m.hasTrait(smithy.scala.runtime.Traits.IdempotencyToken))
                  Expr
                    .splice(sw)
                    .writeString(m, smithy.scala.hearth.HearthCodec.idempotencyToken())
              }
            else Expr.quote(())
          isOption.value
            .fold[Unit](value)(onEmpty = ifEmpty, onSome = item => write(sw, member(ms), item))
        }
      case _ =>
        writer[F].map(write => (sw, ms) => write(sw, member(ms), value))
    }
  }

  /**
    * How a structure field handles being absent from the input.
    */
  private enum Missing[F] {

    /**
      * A pure, cheap constant (`None`, `0`, `""`, `null` for Java boxes): initialize the field
      * variable directly and skip `seen` tracking altogether.
      */
    case Direct(init: Expr[F], isNullInit: Boolean = false)

    /**
      * Needs a `seen` bit so the fallback (default value, collection builder, `codec.absent`, or
      * `HearthCodec.missing`) runs only when the member is actually absent.
      */
    case Deferred(fallback: Expr[Schema] => Expr[F])

  }

  /**
    * One field of a structure being read: its reader, and how it behaves when absent.
    */
  private final class FieldRead[F](
      val param: Parameter,
      val index: Int,
      val read: ReadCall[F],
      val missing: Missing[F]
  )(using
      val tpe: Type[F]
  )

  /**
    * What one field contributes to the generated block: its assignment inside `readStruct`, and its
    * constructor argument.
    */
  private final case class FieldSlot(
      name: String,
      assign: (Expr[Schema], Expr[ShapeReader]) => Expr[Unit],
      arg: Expr_??
  )

  private type ParsedStructure[B] = (
      params: List[(Parameter, Int)],
      build: (Parameter => MIO[Expr_??]) => MIO[Option[Expr[B]]]
  )

  protected def readStructure[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using Shared): Attempt[Expr[B]] = {
    given SchemaT: Type[Schema]                    = Types.Schema
    given LongT: Type[Long]                        = Types.Long
    given UnitT: Type[Unit]                        = Types.Unit
    val parsed: Either[String, ParsedStructure[B]] =
      CaseClass.parse[B].toEither match {
        case Right(_) if Type.isObject[B] || Type.isVal[B] => Left("a singleton")
        case Right(caseClass)                              =>
          Right(
            (
              params =
                caseClass.primaryConstructor.totalParameters.flatten.toList.map(_._2).zipWithIndex,
              build = makeArg => caseClass.parConstruct[MIO](makeArg)
            )
          )
        case Left(reason) =>
          NamedTuple.parse[B].toEither match {
            case Left(_)   => Left(reason)
            case Right(nt) =>
              Right(
                (
                  params =
                    nt.primaryConstructor.totalParameters.flatten.toList.map(_._2).zipWithIndex,
                  build = makeArg =>
                    nt.construct[MIO](
                      new CaseClass.ConstructField[MIO] {
                        def apply(param: Parameter): MIO[Expr[param.tpe.Underlying]] =
                          makeArg(param).map(_.value.asInstanceOf[Expr[param.tpe.Underlying]])
                      }
                    )
                )
              )
          }
      }
    parsed match {
      case Left(reason) => MIO.pure(Left(reason))
      case Right(p)     =>
        if (p.params.isEmpty)
          MIO.scoped { runSafe =>
            val construct = runSafe(
              p.build(_ => MIO.fail(DerivationError.NotConstructible(Type.plainPrint[B])))
            ).getOrElse(runSafe(MIO.fail(DerivationError.NotConstructible(Type.plainPrint[B]))))
            Right(Expr.quote {
              Expr.splice(r).readStruct(Expr.splice(s))((_, _) => ())
              Expr.splice(construct)
            })
          }
        else
          p.params
            .parTraverse { case (param, index) =>
              import param.tpe.Underlying as F
              Log.namedScope(s"field ${param.name}: ${Type.prettyPrint[F]}") {
                for {
                  read    <- nonNullReader[F]
                  missing <- missingValue[F](param)
                } yield new FieldRead[F](param, index, read, missing): FieldRead[?]
              }
            }
            .flatMap { fields =>
              // Only fields with `Missing.Deferred` need a `seen` bit; assign them contiguous bit indices.
              val deferredBits: Map[Int, Int] = fields
                .collect {
                  case f if f.missing.isInstanceOf[Missing.Deferred[?]] => f.index
                }
                .zipWithIndex
                .toMap

              // For <= 64 fields: one typed `var` per field, plus at most ONE `var seenMask: Long = 0L`
              // shared across all `Deferred` fields (instead of one boxed `BooleanRef` per field).
              def inVars: ValDefs[List[FieldSlot]] = ValDefs.directStyle.scoped { runSafe =>
                val seenMaskOpt: Option[(Expr[Long], Expr[Long] => Expr[Unit])] =
                  if (deferredBits.isEmpty) None
                  else Some(runSafe(ValDefs.createVar[Long](Expr.quote(0L))))

                def slot[F](f: FieldRead[F]): FieldSlot = {
                  given FieldT: Type[F] = f.tpe
                  f.missing match {
                    case Missing.Direct(init, _) =>
                      val (value, setValue) = runSafe(ValDefs.createVar[F](init))
                      FieldSlot(f.param.name, (m, mr) => setValue(f.read(mr, m)), value.as_??)
                    case Missing.Deferred(fallback) =>
                      val (value, setValue) =
                        runSafe(ValDefs.createVar[F](Expr.quote(null.asInstanceOf[F])))
                      val (seenMask, setSeenMask) = seenMaskOpt.get
                      val mask                    = Expr(1L << deferredBits(f.index))
                      val member                  = Expr.quote(Expr.splice(s).members(Expr.splice(Expr(f.index))))
                      FieldSlot(
                        f.param.name,
                        (m, mr) =>
                          Expr.quote {
                            Expr.splice(setValue(f.read(mr, m)))
                            Expr.splice(
                              setSeenMask(Expr.quote(Expr.splice(seenMask) | Expr.splice(mask)))
                            )
                          },
                        Expr
                          .quote(
                            if ((Expr.splice(seenMask) & Expr.splice(mask)) != 0L)
                              Expr.splice(value)
                            else Expr.splice(fallback(member))
                          )
                          .as_??
                      )
                  }
                }
                fields.map(f => slot(f))
              }

              // For > 64 fields: `values: Array[Any]` and, when needed, a compact `seen: Array[Long]`
              // bitset (1 bit per Deferred field). Capturing per-field vars would exceed JVM's 255-param
              // method limit on the readStruct lambda.
              def inArrays: ValDefs[List[FieldSlot]] = {
                given ValuesT: Type[Array[Any]] = Types.AnyArray
                given SeenT: Type[Array[Long]]  = Types.LongArray
                val size                        = Expr(fields.size)
                ValDefs.directStyle.scoped { runSafe =>
                  val values = runSafe(
                    ValDefs.createVal[Array[Any]](Expr.quote(new Array[Any](Expr.splice(size))))
                  )
                  val seenOpt: Option[Expr[Array[Long]]] =
                    if (deferredBits.isEmpty) None
                    else {
                      val words = Expr((deferredBits.size + 63) >>> 6)
                      Some(
                        runSafe(
                          ValDefs.createVal[Array[Long]](
                            Expr.quote(new Array[Long](Expr.splice(words)))
                          )
                        )
                      )
                    }

                  def slot[F](f: FieldRead[F]): FieldSlot = {
                    given FieldT: Type[F] = f.tpe
                    val index             = Expr(f.index)
                    f.missing match {
                      case Missing.Direct(init, isNullInit) =>
                        val arg =
                          if (isNullInit)
                            Expr.quote(
                              Expr.splice(values).apply(Expr.splice(index)).asInstanceOf[F]
                            )
                          else
                            Expr.quote {
                              val v = Expr.splice(values).apply(Expr.splice(index))
                              if (v.asInstanceOf[AnyRef] ne null) v.asInstanceOf[F]
                              else Expr.splice(init)
                            }
                        FieldSlot(
                          f.param.name,
                          (m, mr) =>
                            Expr.quote(
                              Expr
                                .splice(values)
                                .update(Expr.splice(index), Expr.splice(f.read(mr, m)))
                            ),
                          arg.as_??
                        )
                      case Missing.Deferred(fallback) =>
                        val seen   = seenOpt.get
                        val bit    = deferredBits(f.index)
                        val word   = Expr(bit >>> 6)
                        val mask   = Expr(1L << (bit & 63))
                        val member = Expr.quote(Expr.splice(s).members(Expr.splice(index)))
                        FieldSlot(
                          f.param.name,
                          (m, mr) =>
                            Expr.quote {
                              Expr
                                .splice(values)
                                .update(Expr.splice(index), Expr.splice(f.read(mr, m)))
                              Expr
                                .splice(seen)
                                .update(
                                  Expr.splice(word),
                                  Expr.splice(seen).apply(Expr.splice(word)) | Expr.splice(mask)
                                )
                            },
                          Expr
                            .quote(
                              if (
                                (Expr.splice(seen).apply(Expr.splice(word)) & Expr.splice(mask)) !=
                                  0L
                              )
                                Expr.splice(values).apply(Expr.splice(index)).asInstanceOf[F]
                              else Expr.splice(fallback(member))
                            )
                            .as_??
                        )
                    }
                  }
                  fields.map(f => slot(f))
                }
              }

              val allSlots = if (fields.size <= ChunkSize) inVars else inArrays
              MIO.scoped { runSafe =>
                Right(allSlots.use { slots =>
                  val byName    = slots.map(slot => slot.name -> slot).toMap
                  val construct =
                    runSafe(p.build(param => MIO.pure(byName(param.name).arg)))
                      .getOrElse(
                        runSafe(MIO.fail(DerivationError.NotConstructible(Type.plainPrint[B])))
                      )
                  def assignments(m: Expr[Schema], mr: Expr[ShapeReader]): Expr[Unit] =
                    matchOnMember(
                      m,
                      slots.zipWithIndex.map { case (slot, index) =>
                        index -> slot.assign(m, mr)
                      }
                    )
                  Expr.quote {
                    Expr.splice(r).readStruct(Expr.splice(s)) { (m, mr) =>
                      if (!mr.isNull) Expr.splice(assignments(Expr.quote(m), Expr.quote(mr)))
                    }
                    Expr.splice(construct)
                  }
                })
              }
            }
    }
  }

  /**
    * A member the input leaves out: its default value; `null` for a Java boxed primitive; `None`
    * for an Option; an empty collection; a simple type's (or inlined opaque simple's) zero
    * (Smithy's error correction); a provided codec's own `absent`; else a SerializationException
    * naming it. A value type such as `RoomName(value: String)` gets no zero: wrapping `""` could
    * break its invariant, and a smart constructor could reject it.
    */
  private def missingValue[F: Type](param: Parameter)(using Shared): MIO[Missing[F]] = {
    val default: Option[Expr[F]] =
      if (!param.hasDefault) None
      else
        param.defaultValue.flatMap { method =>
          type EitherString[X] = Either[String, X]
          method
            .foldF[EitherString](
              onInstance = _ => Left("a default value needs no instance"),
              onTypes = _ => Right(Map.empty),
              onValues = _ => Right(Map.empty)
            )
            .flatten
            .toOption
            .map { ee =>
              import ee.Underlying
              ee.value.upcast[F]
            }
        }
    def fail(member: Expr[Schema]): Expr[F] =
      Expr.quote(smithy.scala.hearth.HearthCodec.missing(Expr.splice(member)))
    default match {
      case Some(d) => MIO.pure(Missing.Deferred(_ => d))
      case None    =>
        (Type[F], opaqueSimple[F].orElse(simple[F])) match {
          // A structure reads a null member as absent (Smithy's rule), so a boxed primitive's null comes back here.
          case _ if isJavaBoxed[F] =>
            MIO.pure(Missing.Direct(Expr.quote(null.asInstanceOf[F]), isNullInit = true))
          case (IsOption(isOption), _)         => MIO.pure(Missing.Direct(isOption.value.empty))
          case (_, Some(simpleType))           => MIO.pure(Missing.Direct(simpleType.zero))
          case (IsCollection(isCollection), _) =>
            import isCollection.Underlying as Item
            import isCollection.value.CtorResult
            val factory = isCollection.value.factory
            // An empty collection, when the type can be empty; a NonEmptyList can't, so it's reported missing.
            isCollection.value.build match {
              case CtorLikeOf.PlainValue(ctor, _) =>
                MIO.pure(Missing.Deferred(_ => ctor(Expr.quote(Expr.splice(factory).newBuilder))))
              case _ => MIO.pure(Missing.Deferred(fail))
            }
          case _ =>
            provided[F].map {
              case Some(codec) =>
                Missing.Deferred(member =>
                  Expr.quote(Expr.splice(codec).absent.getOrElse(Expr.splice(fail(member))))
                )
              case None => Missing.Deferred(fail)
            }
        }
    }
  }

}
