package smithy.scala.hearth
package internal

import scala.concurrent.duration.*
import scala.util.control.NoStackTrace

import smithy.scala.runtime.*
import hearth.fp.effect.*
import hearth.fp.instances.*
import hearth.fp.syntax.*
import hearth.std.*
import hearth.MacroCommons

/**
  * Compile-time derivation of [[SchemaCodec]] with Hearth, following its "sanely-automatic"
  * pattern:
  *
  *   - the macro walks the type itself (simple types, options, lists, maps, structures, unions) and
  *     emits direct calls such as `w.writeString(member, value.name)`: no reflection, no boxing, no
  *     per-field codec objects;
  *   - a codec someone provides for a type (generated code, or the user) is used instead of
  *     deriving it, so any shape can be overridden; the library's own fallback instances are
  *     ignored, and so is the type being derived, which is reached through a cached helper `def`
  *     instead (recursive shapes such as DynamoDB's `AttributeValue`);
  *   - every type gets one helper `def` per direction, declared before its body is derived, so each
  *     is derived once and recursion needs no tricks;
  *   - rules say why they did not apply; failures are collected across fields and cases and
  *     rendered once, with a hint on how to see the derivation log (`import
  *     smithy.scala.hearth.debug.logDerivation`, or
  *     `-Xmacro-settings:smithy.scala.hearth.logDerivation=true`).
  *
  * It is the alternative to the runtime's own `Mirror`-based `ShapeCodec.struct` /
  * `ShapeCodec.union`; the generator picks one with its `derivation` setting.
  */
private[hearth] trait HearthCodecMacrosImpl
    extends FlatCode
    with ValueRules
    with CollectionRules
    with StructureRules
    with UnionRules { this: MacroCommons & StdExtensions =>

  // ------------------------------------------------------------------------------------------------ errors

  enum DerivationError(val message: String) extends NoStackTrace {

    override def getMessage: String = message

    case UnsupportedType(tpe: String, reasons: List[String])
        extends DerivationError(
          s"No rule could derive a codec for $tpe:\n${reasons.map("  - " + _).mkString("\n")}"
        )

    case UnsupportedMapKey(tpe: String, key: String)
        extends DerivationError(s"$tpe: Smithy maps have String keys, but this one has $key")

    case UnsupportedCollection(tpe: String, build: String)
        extends DerivationError(
          s"$tpe: a collection is built through a plain constructor or one returning Either[String, _], not $build"
        )

    case UnsupportedUnionCase(union: String, caseName: String)
        extends DerivationError(
          s"$union.$caseName: a union case must be a singleton (a Unit member) or have exactly one field"
        )

    case UnsupportedValueType(tpe: String, wrap: String)
        extends DerivationError(
          s"$tpe: a value type is read through a plain constructor or one returning Either[String, _], not $wrap"
        )

    case NotConstructible(tpe: String)
        extends DerivationError(s"$tpe: its primary constructor is not accessible here")

    case AmbiguousProvidedCodec(codec: String, reason: String)
        extends DerivationError(s"$codec: more than one is provided, so none was used: $reason")

    case ProvidedCodecFailed(codec: String, reason: String)
        extends DerivationError(
          s"$codec: one is provided but its own macro failed, so it wasn't replaced by a derived one: $reason"
        )

  }

  // ------------------------------------------------------------------------------------------------ types

  /**
    * Kept out of implicit scope, so that a `Type[X]` never resolves to itself (Hearth's
    * recommendation).
    */
  protected object Types {

    val Writer: Type[ShapeWriter]                      = Type.of[ShapeWriter]
    val Reader: Type[ShapeReader]                      = Type.of[ShapeReader]
    val Schema: Type[Schema]                           = Type.of[Schema]
    val MemberArray: Type[IArray[Schema]]              = Type.of[IArray[Schema]]
    val Unit: Type[Unit]                               = Type.of[Unit]
    val Int: Type[Int]                                 = Type.of[Int]
    val Long: Type[Long]                               = Type.of[Long]
    val String: Type[String]                           = Type.of[String]
    val Codec: Type.Ctor1[ShapeCodec]                  = Type.Ctor1.of[ShapeCodec]
    val SchemaCodec: Type.Ctor1[SchemaCodec]           = Type.Ctor1.of[SchemaCodec]
    val SimpleCodec: Type.Ctor1[SimpleCodec]           = Type.Ctor1.of[SimpleCodec]
    val Option: Type.Ctor1[Option]                     = Type.Ctor1.of[Option]
    val List: Type.Ctor1[List]                         = Type.Ctor1.of[List]
    val Vector: Type.Ctor1[Vector]                     = Type.Ctor1.of[Vector]
    val Set: Type.Ctor1[Set]                           = Type.Ctor1.of[Set]
    val Map: Type.Ctor2[Map]                           = Type.Ctor2.of[Map]
    val AnyArray: Type[Array[Any]]                     = Type.of[Array[Any]]
    val LongArray: Type[Array[Long]]                   = Type.of[Array[Long]]
    val LogDerivation: Type[HearthCodec.LogDerivation] = Type.of[HearthCodec.LogDerivation]

  }

  /**
    * The runtime's fallback instances and this module's own methods: never summoned by the
    * derivation.
    */
  private lazy val ignoredImplicits: Seq[UntypedMethod] =
    Type.of[ShapeCodec.type].asUntyped.methods ++ Type.of[HearthCodec.type].asUntyped.methods

  // ------------------------------------------------------------------------------------------------ entry points

  def deriveCodec[A: Type](schema: Expr[Schema]): Expr[SchemaCodec[A]] = {
    given SchemaT: Type[Schema]        = Types.Schema
    given WriterT: Type[ShapeWriter]   = Types.Writer
    given ReaderT: Type[ShapeReader]   = Types.Reader
    given UnitT: Type[Unit]            = Types.Unit
    given CodecA: Type[SchemaCodec[A]] = Types.SchemaCodec[A]
    run[A, SchemaCodec[A]]("HearthCodec.derived") {
      given ctx: DerivationContext = DerivationContext(ValDefsCache.mlocal, Type[A].as_??)
      // The two bodies are derived with parTuple, not one after the other, so a type that fails both ways reports
      // every error of both; identical messages are merged when they're rendered.
      for {
        _             <- loadExtensionsOnce
        (write, read) <- shapeWriter[A].parTuple(shapeReader[A])
        absent        <- absentOf[A]
        cache         <- ctx.cache.get
      } yield cache.toValDefs.use { _ =>
        absent match {
          case None =>
            Expr.quote {
              smithy.scala.hearth.HearthCodec.instance[A](
                Expr.splice(schema),
                (w: ShapeWriter, s: Schema, v: A) =>
                  Expr.splice(write(Expr.quote(w), Expr.quote(s), Expr.quote(v))),
                (r: ShapeReader, s: Schema) => Expr.splice(read(Expr.quote(r), Expr.quote(s)))
              )
            }
          case Some(value) =>
            Expr.quote {
              smithy.scala.hearth.HearthCodec.instance[A](
                Expr.splice(schema),
                (w: ShapeWriter, s: Schema, v: A) =>
                  Expr.splice(write(Expr.quote(w), Expr.quote(s), Expr.quote(v))),
                (r: ShapeReader, s: Schema) => Expr.splice(read(Expr.quote(r), Expr.quote(s))),
                Some(Expr.splice(value))
              )
            }
        }
      }
    }
  }

  /**
    * The singleton cases of an enum, in declaration order: every value but `UnknownValue(raw)`.
    */
  def deriveEnumValues[E: Type]: Expr[List[E]] = {
    given Type[List[E]] = Types.List[E]
    run[E, List[E]]("HearthCodec.enumValues") {
      Enum.parse[E].toEither match {
        case Left(reason) =>
          MIO.fail(DerivationError.UnsupportedType(Type.prettyPrint[E], List(reason)))
        case Right(enumm) =>
          val singletons: List[Expr[E]] = enumm.directChildren.toList.flatMap { case (_, child) =>
            import child.Underlying as C
            Expr.singletonOf[C].map(_.upcast[E])
          }
          MIO.pure(listOf(singletons))
      }
    }
  }

  private def run[A: Type, Out: Type](macroName: String)(derive: => MIO[Expr[Out]]): Expr[Out] = {
    given Type[HearthCodec.LogDerivation] = Types.LogDerivation
    val imported                          = Expr.summonImplicit[HearthCodec.LogDerivation].toOption
    val log                               = imported.isDefined || logConfigured
    val derived                           = Log
      .namedScope(
        s"$macroName[${Type.prettyPrint[A]}] at ${Environment.currentPosition.prettyPrint}"
      )(derive)
      .runToExprOrFail(
        macroName,
        infoRendering = if (log) RenderFrom(Log.Level.Info) else DontRender,
        errorRendering = if (log) RenderFrom(Log.Level.Info) else DontRender,
        timeout = timeout
      ) { (logs, errors) =>
        val rendered = errors.toVector.map(_.getMessage).distinct.mkString("\n")
        val hint     = "See how it was derived with: import smithy.scala.hearth.debug.logDerivation, " +
          "or the scalac option -Xmacro-settings:smithy.scala.hearth.logDerivation=true"
        if (logs.nonEmpty)
          s"$macroName failed for ${Type.plainPrint[A]}:\n$rendered\nDerivation log:\n$logs\n$hint"
        else s"$macroName failed for ${Type.plainPrint[A]}:\n$rendered\n$hint"
      }
    // The generated code mentions the marker, or -Wunused reports the import that only the macro reads.
    imported.fold(derived) { marker =>
      Expr.quote {
        val _ = Expr.splice(marker)
        Expr.splice(derived)
      }
    }
  }

  /**
    * This module's `-Xmacro-settings:smithy.scala.hearth.<key>=<value>` settings.
    */
  private def setting(key: String): Option[hearth.data.Data] = for {
    data   <- Environment.typedSettings.toOption
    smithy <- data.get("smithy")
    sc     <- smithy.get("scala")
    scope  <- sc.get("hearth")
    value  <- scope.get(key)
  } yield value

  /**
    * The log is on with `import smithy.scala.hearth.debug.logDerivation`, or `logDerivation=true`
    * for every expansion, or `logDerivation=File.scala:12` (or `File.scala:12:5`) for the one
    * expansion at that position.
    */
  private def logConfigured: Boolean = setting("logDerivation").exists { value =>
    value.asBoolean.getOrElse(value.asString.exists(Environment.isExpandedAt))
  }

  /**
    * `timeout=<seconds>`, or a duration such as `90s` or `2 minutes`: how long one expansion may
    * take. Big services on a loaded CI machine need more than 30 s.
    */
  private def timeout: FiniteDuration =
    setting("timeout").fold(30.seconds) { value =>
      value.asInt
        .orElse(value.asString.flatMap(_.toIntOption))
        .map(_.seconds)
        .orElse(value.asFiniteDuration)
        .filter(_.toNanos > 0)
        .getOrElse {
          Environment.reportWarn(
            s"smithy.scala.hearth.timeout: expected a positive number of seconds or a duration such as 90s, got $value; using 30s"
          )
          30.seconds
        }
    }

  private var extensionsLoaded = false

  private def loadExtensionsOnce: MIO[Unit] =
    if (extensionsLoaded) MIO.pure(())
    else
      Environment
        .loadStandardExtensions()
        .toMIO(allowFailures = false)
        .map(_ => extensionsLoaded = true)

  // ------------------------------------------------------------------------------------------------ derivation context

  /**
    * The cache of helper defs and lazy vals for one derived codec, and the root shape being
    * derived.
    */
  final case class DerivationContext(cache: MLocal[ValDefsCache], rootShape: ??)

  protected type ShapeWrite[B] = (Expr[ShapeWriter], Expr[Schema], Expr[B]) => Expr[Unit]
  protected type ShapeRead[B]  = (Expr[ShapeReader], Expr[Schema]) => Expr[B]

  /**
    * A summoned codec, held in a lazy val of the instance: resolved once, not on every call.
    */
  private def cachedCodec[B: Type](
      instance: Expr[ShapeCodec[B]]
  )(using ctx: DerivationContext): MIO[Expr[ShapeCodec[B]]] = {
    given Type[ShapeCodec[B]] = Types.Codec[B]
    ctx.cache.get0Ary[ShapeCodec[B]]("instance").flatMap {
      case Some(cached) => MIO.pure(cached)
      case None         =>
        ctx.cache.buildCachedWith(
          "instance",
          ValDefBuilder.ofLazy[ShapeCodec[B]](s"codec_${Type.shortName[B]}")
        ) { _ =>
          instance
        } >> ctx.cache.get0Ary[ShapeCodec[B]]("instance").map(_.get)
    }
  }

  /**
    * A codec someone else provides for `B`: generated code, or the user. Never `B` itself, nor
    * library fallbacks.
    *
    * Only "there is none" falls back to deriving `B`. A provided codec that is ambiguous, or whose
    * own macro failed while expanding, is reported with the compiler's reason (Hearth 0.4.6's
    * `SummoningResult#reason`): deriving `B` instead would silently replace the codec the user
    * meant to use. A diverging search is logged and derived, since it says nothing about a codec
    * the user wrote.
    */
  protected def providedCodec[B: Type](using
      ctx: DerivationContext
  ): MIO[Option[Expr[ShapeCodec[B]]]] = {
    given Type[ShapeCodec[B]] = Types.Codec[B]
    import ctx.rootShape.Underlying as RootShape
    if (Type[B] =:= Type[RootShape]) MIO.pure(None)
    else {
      val result = Expr.summonImplicitIgnoring[ShapeCodec[B]](ignoredImplicits*)
      val codec  = Type.plainPrint[ShapeCodec[B]]
      def why    = result.reason.getOrElse("the compiler gave no reason")
      if (result.isEmpty && result.isCandidateMacroFailure)
        MIO.fail(
          DerivationError.ProvidedCodecFailed(codec, result.candidateMacroFailure.getOrElse(why))
        )
      else
        result.fold(
          instance =>
            Log.info(s"Using the provided ${Type.prettyPrint[ShapeCodec[B]]}") >>
              cachedCodec[B](instance).map(Some(_)),
          _ => MIO.fail(DerivationError.AmbiguousProvidedCodec(codec, why)),
          _ =>
            Log.info(s"$codec: the implicit search diverged ($why); deriving it") >> MIO.pure(None),
          _ => MIO.pure(None)
        )
    }
  }

  // ------------------------------------------------------------------------------------------------ simple shapes

  /**
    * A Smithy simple shape: its writer/reader call, and its zero value for an absent required
    * member.
    */
  protected final case class SimpleShape[B](
      write: ShapeWrite[B],
      read: ShapeRead[B],
      zero: Expr[B]
  )

  protected def simpleShape[B: Type]: Option[SimpleShape[B]] = {
    def as[X](s: SimpleShape[X]): Option[SimpleShape[B]] = Some(s.asInstanceOf[SimpleShape[B]])
    if (Type[B] =:= Type.of[Boolean])
      as(
        SimpleShape[Boolean](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBoolean(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBoolean(Expr.splice(s))),
          Expr.quote(false)
        )
      )
    else if (Type[B] =:= Type.of[Byte])
      as(
        SimpleShape[Byte](
          (w, s, v) => Expr.quote(Expr.splice(w).writeByte(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readByte(Expr.splice(s))),
          Expr.quote(0.toByte)
        )
      )
    else if (Type[B] =:= Type.of[Short])
      as(
        SimpleShape[Short](
          (w, s, v) => Expr.quote(Expr.splice(w).writeShort(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readShort(Expr.splice(s))),
          Expr.quote(0.toShort)
        )
      )
    else if (Type[B] =:= Type.of[Int])
      as(
        SimpleShape[Int](
          (w, s, v) => Expr.quote(Expr.splice(w).writeInteger(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readInteger(Expr.splice(s))),
          Expr.quote(0)
        )
      )
    else if (Type[B] =:= Type.of[Long])
      as(
        SimpleShape[Long](
          (w, s, v) => Expr.quote(Expr.splice(w).writeLong(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readLong(Expr.splice(s))),
          Expr.quote(0L)
        )
      )
    else if (Type[B] =:= Type.of[Float])
      as(
        SimpleShape[Float](
          (w, s, v) => Expr.quote(Expr.splice(w).writeFloat(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readFloat(Expr.splice(s))),
          Expr.quote(0f)
        )
      )
    else if (Type[B] =:= Type.of[Double])
      as(
        SimpleShape[Double](
          (w, s, v) => Expr.quote(Expr.splice(w).writeDouble(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readDouble(Expr.splice(s))),
          Expr.quote(0.0)
        )
      )
    else if (Type[B] =:= Type.of[BigInt])
      as(
        SimpleShape[BigInt](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBigInteger(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBigInteger(Expr.splice(s))),
          Expr.quote(BigInt(0))
        )
      )
    else if (Type[B] =:= Type.of[BigDecimal])
      as(
        SimpleShape[BigDecimal](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBigDecimal(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBigDecimal(Expr.splice(s))),
          Expr.quote(BigDecimal(0))
        )
      )
    else if (Type[B] =:= Type.of[String])
      as(
        SimpleShape[String](
          (w, s, v) => Expr.quote(Expr.splice(w).writeString(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readString(Expr.splice(s))),
          Expr.quote("")
        )
      )
    else if (Type[B] =:= Type.of[Blob])
      as(
        SimpleShape[Blob](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBlob(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBlob(Expr.splice(s))),
          Expr.quote(smithy.scala.runtime.Blob.empty)
        )
      )
    else if (Type[B] =:= Type.of[java.time.Instant])
      as(
        SimpleShape[java.time.Instant](
          (w, s, v) => Expr.quote(Expr.splice(w).writeTimestamp(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readTimestamp(Expr.splice(s))),
          Expr.quote(java.time.Instant.EPOCH)
        )
      )
    else if (Type[B] =:= Type.of[Document])
      as(
        SimpleShape[Document](
          (w, s, v) => Expr.quote(Expr.splice(w).writeDocument(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readDocument(Expr.splice(s))),
          Expr.quote(smithy.scala.runtime.Document.DNull)
        )
      )
    else None
  }

  /**
    * An opaque type over a Smithy simple shape whose codec is the runtime's own: the generator's
    * `given codec: rt.SimpleCodec[CityName] = rt.ShapeCodec.string`. It's written and read inline
    * as its base type, like a plain `String` member, instead of through the companion's codec (a
    * lazy val, then the runtime codec's function values). The casts cost nothing: an opaque type is
    * its base type at runtime. A codec of the user's own for an opaque type isn't a `SimpleCodec`,
    * so this doesn't apply and the provided-codec rule calls it.
    */
  protected def opaqueSimpleShape[B: Type]: Option[SimpleShape[B]] =
    if (!Type[B].isOpaqueType) None
    else
      Type[B].opaqueUnderlyingType.flatMap { underlying =>
        import underlying.Underlying as U
        given Type[SimpleCodec[B]] = Types.SimpleCodec[B]
        val runtimeCodec           = Expr
          .summonImplicitIgnoring[SimpleCodec[B]](ignoredImplicits*)
          .fold(_ => true, _ => false, _ => false, _ => false)
        if (!runtimeCodec) None
        else
          simpleShape[U].map { base =>
            SimpleShape[B](
              (w, s, v) => base.write(w, s, Expr.quote(Expr.splice(v).asInstanceOf[U])),
              (r, s) => Expr.quote(Expr.splice(base.read(r, s)).asInstanceOf[B]),
              Expr.quote(Expr.splice(base.zero).asInstanceOf[B])
            )
          }
      }

  // ------------------------------------------------------------------------------------------------ helper defs

  /**
    * Reasons recorded when none of the inlined leaf rules (`opaqueSimpleShape`, `providedCodec`,
    * `simpleShape`) matched a type, so unsupported-type errors still list every rule tried.
    */
  private val leafRuleReasons: List[String] = List(
    "not an opaque type over a Smithy simple type: not one, or its codec isn't the runtime's",
    "not a provided ShapeCodec: none in implicit scope",
    "not a Smithy simple type: not one of them"
  )

  /**
    * `write_B(w, s, v)`: trivial leaf shapes (simple shapes, runtime-inlined opaque simple shapes,
    * and already-cached provided codecs) are emitted directly at the call site without an extra
    * helper `def`. Every other shape gets one helper `def`, forward-declared before its body so
    * recursion finds it.
    */
  protected def shapeWriter[B: Type](using ctx: DerivationContext): MIO[ShapeWrite[B]] = {
    given WriterT: Type[ShapeWriter] = Types.Writer
    given SchemaT: Type[Schema]      = Types.Schema
    given UnitT: Type[Unit]          = Types.Unit
    val tpe                          = Type.plainPrint[B]
    opaqueSimpleShape[B] match {
      case Some(s) =>
        Log.info(s"$tpe: handled as an opaque type over a Smithy simple type") >> MIO.pure(s.write)
      case None =>
        providedCodec[B].flatMap {
          case Some(codec) =>
            Log.info(s"$tpe: handled as a provided ShapeCodec") >>
              MIO.pure[ShapeWrite[B]]((w, s, v) =>
                Expr.quote(Expr.splice(codec).write(Expr.splice(w), Expr.splice(s), Expr.splice(v)))
              )
          case None =>
            simpleShape[B] match {
              case Some(s) =>
                Log.info(s"$tpe: handled as a Smithy simple type") >> MIO.pure(s.write)
              case None =>
                ctx.cache.get3Ary[ShapeWriter, Schema, B, Unit]("write").flatMap {
                  case Some(call) =>
                    Log.info(s"Reusing write_${Type.shortName[B]}") >> MIO.pure(call)
                  case None =>
                    val builder = ValDefBuilder
                      .ofDef3[ShapeWriter, Schema, B, Unit](s"write_${Type.shortName[B]}")
                    for {
                      _ <- ctx.cache.forwardDeclare("write", builder)
                      _ <- MIO.scoped { runSafe =>
                             runSafe(
                               ctx.cache.buildCachedWith("write", builder) { case (_, (w, s, v)) =>
                                 runSafe(deriveWrite[B](w, s, v))
                               }
                             )
                           }
                      call <- ctx.cache.get3Ary[ShapeWriter, Schema, B, Unit]("write")
                    } yield call.get
                }
            }
        }
    }
  }

  /**
    * `read_B(r, s)`, like [[shapeWriter]].
    */
  protected def shapeReader[B: Type](using ctx: DerivationContext): MIO[ShapeRead[B]] = {
    given ReaderT: Type[ShapeReader] = Types.Reader
    given SchemaT: Type[Schema]      = Types.Schema
    val tpe                          = Type.plainPrint[B]
    opaqueSimpleShape[B] match {
      case Some(s) =>
        Log.info(s"$tpe: handled as an opaque type over a Smithy simple type") >> MIO.pure(s.read)
      case None =>
        providedCodec[B].flatMap {
          case Some(codec) =>
            Log.info(s"$tpe: handled as a provided ShapeCodec") >>
              MIO.pure[ShapeRead[B]]((r, s) =>
                Expr.quote(Expr.splice(codec).read(Expr.splice(r), Expr.splice(s)))
              )
          case None =>
            simpleShape[B] match {
              case Some(s) =>
                Log.info(s"$tpe: handled as a Smithy simple type") >> MIO.pure(s.read)
              case None =>
                ctx.cache.get2Ary[ShapeReader, Schema, B]("read").flatMap {
                  case Some(call) =>
                    Log.info(s"Reusing read_${Type.shortName[B]}") >> MIO.pure(call)
                  case None =>
                    val builder =
                      ValDefBuilder.ofDef2[ShapeReader, Schema, B](s"read_${Type.shortName[B]}")
                    for {
                      _ <- ctx.cache.forwardDeclare("read", builder)
                      _ <- MIO.scoped { runSafe =>
                             runSafe(
                               ctx.cache.buildCachedWith("read", builder) { case (_, (r, s)) =>
                                 runSafe(deriveRead[B](r, s))
                               }
                             )
                           }
                      call <- ctx.cache.get2Ary[ShapeReader, Schema, B]("read")
                    } yield call.get
                }
            }
        }
    }
  }

  /**
    * Reads a value known to be non-null (inside `if (!r.isNull)`): an `Option[Item]` reads `Item`
    * and wraps it directly, avoiding a redundant `r.isNull` check and `read_Option` helper `def`. A
    * codec provided for the Option itself is called instead, as [[shapeWriter]] does.
    */
  protected def nonNullShapeReader[B: Type](using DerivationContext): MIO[ShapeRead[B]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        providedCodec[B].flatMap {
          case Some(codec) =>
            MIO.pure((r, s) => Expr.quote(Expr.splice(codec).read(Expr.splice(r), Expr.splice(s))))
          case None =>
            shapeReader[Item].map(readItem => (r, s) => isOption.value.of(readItem(r, s)))
        }
      case _ => shapeReader[B]
    }

  // ------------------------------------------------------------------------------------------------ rules

  protected type Attempt[T] = MIO[Either[String, T]]

  /**
    * Rules in priority order: the first that applies wins; if none does, every rule's reason is
    * reported.
    */
  private def firstRule[T](
      tpe: String,
      rules: List[(String, () => Attempt[T])],
      priorReasons: List[String] = Nil
  ): MIO[T] = {
    def loop(rest: List[(String, () => Attempt[T])], reasons: List[String]): MIO[T] = rest match {
      case Nil                  => MIO.fail(DerivationError.UnsupportedType(tpe, priorReasons ++ reasons.reverse))
      case (name, rule) :: tail =>
        rule().flatMap {
          case Right(result) => Log.info(s"$tpe: handled as $name") >> MIO.pure(result)
          case Left(reason)  =>
            Log.info(s"$tpe: not $name ($reason)") >> loop(tail, s"not $name: $reason" :: reasons)
        }
    }
    loop(rules, Nil)
  }

  private def deriveWrite[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using DerivationContext): MIO[Expr[Unit]] =
    Log.namedScope(s"write ${Type.prettyPrint[B]}") {
      firstRule[Expr[Unit]](
        Type.plainPrint[B],
        List(
          "a Java enum"     -> (() => MIO.pure(writeJavaEnum[B](w, s, v))),
          "an Option"       -> (() => writeOption[B](w, s, v)),
          "a list or a map" -> (() => writeListOrMap[B](w, s, v)),
          "a value type"    -> (() => writeValueType[B](w, s, v)),
          "a structure"     -> (() => writeStructure[B](w, s, v)),
          "a union"         -> (() => writeUnion[B](w, s, v))
        ),
        priorReasons = leafRuleReasons
      )
    }

  private def deriveRead[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using DerivationContext): MIO[Expr[B]] =
    Log.namedScope(s"read ${Type.prettyPrint[B]}") {
      firstRule[Expr[B]](
        Type.plainPrint[B],
        List(
          "a Java enum"     -> (() => MIO.pure(readJavaEnum[B](r, s))),
          "an Option"       -> (() => readOption[B](r, s)),
          "a list or a map" -> (() => readListOrMap[B](r, s)),
          "a value type"    -> (() => readValueType[B](r, s)),
          "a structure"     -> (() => readStructure[B](r, s)),
          "a union"         -> (() => readUnion[B](r, s))
        ),
        priorReasons = leafRuleReasons
      )
    }

  /**
    * Runs the code of the member being read, by its index; an unknown index does nothing.
    */
  protected def matchOnMember(member: Expr[Schema], code: List[(Int, Expr[Unit])]): Expr[Unit] = {
    given UnitT: Type[Unit] = Types.Unit
    given IntT: Type[Int]   = Types.Int
    matchOnLiteral[Int, Unit](
      Expr.quote(Expr.splice(member).memberIndex),
      code.map { case (index, assign) => Expr(index) -> assign },
      Expr.quote(())
    )
  }

}
