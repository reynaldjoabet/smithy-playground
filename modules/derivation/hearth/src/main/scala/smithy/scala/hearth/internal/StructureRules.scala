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
  )(using DerivationContext): Attempt[Expr[Unit]] = {
    given UnitT: Type[Unit]                                    = Types.Unit
    given MemberArrayT: Type[IArray[Schema]]                   = Types.MemberArray
    val membersResult: Either[String, List[(String, Expr_??)]] =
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
    membersResult match {
      case Left(reason)   => MIO.pure(Left(reason))
      case Right(members) =>
        // One statement per member, in member order; members are derived in parallel so every failure is reported.
        members.zipWithIndex
          .parTraverse { case ((name, member), index) =>
            import member.{Underlying as F, value as memberValue}
            Log.namedScope(s"member $name: ${Type.prettyPrint[F]}")(
              memberWriter[F](memberValue, index)
            )
          }
          .map { statements =>
            Right(
              if (statements.isEmpty)
                Expr.quote(Expr.splice(w).writeStruct(Expr.splice(s))(_ => ()))
              else
                Expr.quote {
                  Expr.splice(w).writeStruct(Expr.splice(s)) { sw =>
                    val ms = Expr.splice(s).memberArray
                    Expr.splice(inOrder(statements.map(_(Expr.quote(sw), Expr.quote(ms)))))
                  }
                }
            )
          }
    }
  }

  /**
    * A structure member: an empty Option is left out (an empty `@idempotencyToken` String, or an
    * opaque type bounded by String, gets a fresh token). A codec provided for the Option itself
    * says with `isEmpty` which values are left out.
    */
  private def memberWriter[F: Type](
      value: Expr[F],
      index: Int
  )(using DerivationContext): MIO[(Expr[ShapeWriter], Expr[IArray[Schema]]) => Expr[Unit]] = {
    given UnitT: Type[Unit]                            = Types.Unit
    given SchemaT: Type[Schema]                        = Types.Schema
    def member(ms: Expr[IArray[Schema]]): Expr[Schema] =
      Expr.quote(Expr.splice(ms)(Expr.splice(Expr(index))))
    Type[F] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        providedCodec[F].flatMap {
          case Some(codec) =>
            MIO.pure((sw, ms) =>
              Expr.quote(
                smithy.scala.hearth.HearthCodec.writeOptionalMember(
                  Expr.splice(codec),
                  Expr.splice(sw),
                  Expr.splice(member(ms)),
                  Expr.splice(value)
                )
              )
            )
          case None =>
            shapeWriter[Item].map { write => (sw, ms) =>
              val onEmpty =
                if (Type[Item] <:< Types.String)
                  Some(Expr.quote {
                    val m = Expr.splice(member(ms))
                    if (m.hasTrait(smithy.scala.runtime.Traits.IdempotencyToken))
                      Expr
                        .splice(sw)
                        .writeString(m, smithy.scala.hearth.HearthCodec.idempotencyToken())
                  })
                else None
              writeOptionValue[F, Item](
                isOption.value,
                value,
                onEmpty = onEmpty,
                onSome = item => write(sw, member(ms), item)
              )
            }
        }
      case _ =>
        shapeWriter[F].map(write => (sw, ms) => write(sw, member(ms), value))
    }
  }

  /**
    * How a structure member handles being absent from the input.
    */
  private enum AbsentMember[F] {

    /**
      * A pure, cheap constant (`None`, `0`, `""`, `Nil`, `Map.empty`, `null` for Java boxes):
      * initialize the member variable directly and skip `seen` tracking altogether.
      */
    case Direct(init: Expr[F], isNullInit: Boolean = false)

    /**
      * Needs a `seen` bit so the fallback (default value, custom collection builder,
      * `codec.absent`, or `HearthCodec.missing`) runs only when the member is actually absent.
      */
    case Deferred(fallback: Expr[Schema] => Expr[F])

  }

  /**
    * One member of a structure being read: its reader, and how it behaves when absent.
    */
  private final class MemberRead[F](
      val param: Parameter,
      val index: Int,
      val read: ShapeRead[F],
      val absent: AbsentMember[F]
  )(using
      val tpe: Type[F]
  )

  /**
    * What one member contributes to the generated block: its assignment inside `readStruct`, and
    * its constructor argument.
    */
  private final case class MemberSlot(
      name: String,
      assign: (Expr[Schema], Expr[ShapeReader]) => Expr[Unit],
      arg: Expr_??
  )

  private type StructureShape[B] = (
      members: List[(Parameter, Int)],
      construct: (Parameter => MIO[Expr_??]) => MIO[Option[Expr[B]]]
  )

  protected def readStructure[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using DerivationContext): Attempt[Expr[B]] = {
    given SchemaT: Type[Schema]                   = Types.Schema
    given LongT: Type[Long]                       = Types.Long
    given UnitT: Type[Unit]                       = Types.Unit
    val parsed: Either[String, StructureShape[B]] =
      CaseClass.parse[B].toEither match {
        case Right(_) if Type.isObject[B] || Type.isVal[B] => Left("a singleton")
        case Right(caseClass)                              =>
          Right(
            (
              members =
                caseClass.primaryConstructor.totalParameters.flatten.toList.map(_._2).zipWithIndex,
              construct = makeArg => caseClass.parConstruct[MIO](makeArg)
            )
          )
        case Left(reason) =>
          NamedTuple.parse[B].toEither match {
            case Left(_)   => Left(reason)
            case Right(nt) =>
              Right(
                (
                  members =
                    nt.primaryConstructor.totalParameters.flatten.toList.map(_._2).zipWithIndex,
                  construct = makeArg =>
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
      case Right(shape) =>
        if (shape.members.isEmpty)
          MIO.scoped { runSafe =>
            val constructed = runSafe(
              shape.construct(_ => MIO.fail(DerivationError.NotConstructible(Type.plainPrint[B])))
            ).getOrElse(runSafe(MIO.fail(DerivationError.NotConstructible(Type.plainPrint[B]))))
            Right(Expr.quote {
              Expr.splice(r).readStruct(Expr.splice(s))((_, _) => ())
              Expr.splice(constructed)
            })
          }
        else
          shape.members
            .parTraverse { case (param, index) =>
              import param.tpe.Underlying as F
              Log.namedScope(s"member ${param.name}: ${Type.prettyPrint[F]}") {
                for {
                  read   <- nonNullShapeReader[F]
                  absent <- absentMember[F](param)
                } yield new MemberRead[F](param, index, read, absent): MemberRead[?]
              }
            }
            .flatMap { members =>
              // Only members with `AbsentMember.Deferred` need a `seen` bit; assign them contiguous bit indices.
              val deferredBits: Map[Int, Int] = members
                .collect {
                  case m if m.absent.isInstanceOf[AbsentMember.Deferred[?]] => m.index
                }
                .zipWithIndex
                .toMap

              // For <= 64 members: one typed `var` per member, plus at most ONE `var seenMask: Long = 0L`
              // shared across all `Deferred` members (instead of one boxed `BooleanRef` per member).
              def readIntoVars: ValDefs[List[MemberSlot]] = ValDefs.directStyle.scoped { runSafe =>
                val seenMaskOpt: Option[(Expr[Long], Expr[Long] => Expr[Unit])] =
                  if (deferredBits.isEmpty) None
                  else Some(runSafe(ValDefs.createVar[Long](Expr.quote(0L))))

                def slot[F](f: MemberRead[F]): MemberSlot = {
                  given MemberT: Type[F] = f.tpe
                  f.absent match {
                    case AbsentMember.Direct(init, _) =>
                      val (value, setValue) = runSafe(ValDefs.createVar[F](init))
                      MemberSlot(f.param.name, (m, mr) => setValue(f.read(mr, m)), value.as_??)
                    case AbsentMember.Deferred(fallback) =>
                      val (value, setValue) =
                        runSafe(ValDefs.createVar[F](Expr.quote(null.asInstanceOf[F])))
                      val (seenMask, setSeenMask) = seenMaskOpt.get
                      val mask                    = Expr(1L << deferredBits(f.index))
                      val member                  = Expr.quote(Expr.splice(s).memberAt(Expr.splice(Expr(f.index))))
                      MemberSlot(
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
                members.map(m => slot(m))
              }

              // For > 64 members: `values: Array[Any]` and, when needed, a compact `seen: Array[Long]`
              // bitset (1 bit per Deferred member). Capturing per-member vars would exceed JVM's 255-param
              // method limit on the readStruct lambda.
              def readIntoArrays: ValDefs[List[MemberSlot]] = {
                given ValuesT: Type[Array[Any]] = Types.AnyArray
                given SeenT: Type[Array[Long]]  = Types.LongArray
                val size                        = Expr(members.size)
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

                  def slot[F](f: MemberRead[F]): MemberSlot = {
                    given MemberT: Type[F] = f.tpe
                    val index              = Expr(f.index)
                    f.absent match {
                      case AbsentMember.Direct(init, isNullInit) =>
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
                        MemberSlot(
                          f.param.name,
                          (m, mr) =>
                            Expr.quote(
                              Expr
                                .splice(values)
                                .update(Expr.splice(index), Expr.splice(f.read(mr, m)))
                            ),
                          arg.as_??
                        )
                      case AbsentMember.Deferred(fallback) =>
                        val seen   = seenOpt.get
                        val bit    = deferredBits(f.index)
                        val word   = Expr(bit >>> 6)
                        val mask   = Expr(1L << (bit & 63))
                        val member = Expr.quote(Expr.splice(s).memberAt(Expr.splice(index)))
                        MemberSlot(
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
                  members.map(m => slot(m))
                }
              }

              val allSlots = if (members.size <= ChunkSize) readIntoVars else readIntoArrays
              MIO.scoped { runSafe =>
                Right(allSlots.use { slots =>
                  val byName      = slots.map(slot => slot.name -> slot).toMap
                  val constructed =
                    runSafe(shape.construct(param => MIO.pure(byName(param.name).arg)))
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
                    Expr.splice(constructed)
                  }
                })
              }
            }
    }
  }

  /**
    * A member the input leaves out: its default value; `null` for a Java boxed primitive; `None`
    * for an Option (or the `absent` of a codec provided for that Option); an empty collection
    * (singleton `Direct` for standard collections); a simple shape's (or inlined opaque simple
    * shape's) zero (Smithy's error correction); a provided codec's own `absent`; else a
    * `SerializationException` naming it. A value type such as `RoomName(value: String)` gets no
    * zero: wrapping `""` could break its invariant, and a smart constructor could reject it.
    */
  private def absentMember[F: Type](
      param: Parameter
  )(using DerivationContext): MIO[AbsentMember[F]] = {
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
      case Some(d) => MIO.pure(AbsentMember.Deferred(_ => d))
      case None    =>
        (Type[F], opaqueSimpleShape[F].orElse(simpleShape[F])) match {
          // A structure reads a null member as absent (Smithy's rule), so a boxed primitive's null comes back here.
          case _ if isJavaBoxed[F] =>
            MIO.pure(AbsentMember.Direct(Expr.quote(null.asInstanceOf[F]), isNullInit = true))
          case (IsOption(isOption), _) =>
            providedCodec[F].map {
              case Some(codec) =>
                AbsentMember.Deferred(_ =>
                  Expr.quote(
                    Expr.splice(codec).absent.getOrElse(Expr.splice(isOption.value.empty))
                  )
                )
              case None => AbsentMember.Direct(isOption.value.empty)
            }
          case (_, Some(simpleType))           => MIO.pure(AbsentMember.Direct(simpleType.zero))
          case (IsCollection(isCollection), _) =>
            emptyCollectionSingleton[F] match {
              case Some(empty) => MIO.pure(AbsentMember.Direct(empty))
              case None        =>
                import isCollection.Underlying as Item
                import isCollection.value.CtorResult
                val factory = isCollection.value.factory
                // An empty collection, when the type can be empty; a NonEmptyList can't, so it's reported missing.
                isCollection.value.build match {
                  case CtorLikeOf.PlainValue(ctor, _) =>
                    MIO.pure(
                      AbsentMember.Deferred(_ => ctor(Expr.quote(Expr.splice(factory).newBuilder)))
                    )
                  case _ => MIO.pure(AbsentMember.Deferred(fail))
                }
            }
          case _ =>
            providedCodec[F].map {
              case Some(codec) =>
                AbsentMember.Deferred(member =>
                  Expr.quote(Expr.splice(codec).absent.getOrElse(Expr.splice(fail(member))))
                )
              case None => AbsentMember.Deferred(fail)
            }
        }
    }
  }

}
