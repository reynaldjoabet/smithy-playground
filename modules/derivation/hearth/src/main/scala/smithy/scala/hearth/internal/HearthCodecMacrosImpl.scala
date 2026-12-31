package smithy.scala.hearth
package internal

import java.util.concurrent.TimeUnit

import scala.concurrent.duration.FiniteDuration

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
private[hearth] trait HearthCodecMacrosImpl extends FlatCode { this: MacroCommons & StdExtensions =>

  // ------------------------------------------------------------------------------------------------ errors

  sealed trait DerivationError
      extends scala.util.control.NoStackTrace
      with Product
      with Serializable {

    def message: String
    override def getMessage: String = message

  }

  object DerivationError {

    final case class UnsupportedType(tpe: String, reasons: List[String]) extends DerivationError {

      def message: String =
        s"No rule could derive a codec for $tpe:\n${reasons.map("  - " + _).mkString("\n")}"

    }

    final case class UnsupportedMapKey(tpe: String, key: String) extends DerivationError {
      def message: String = s"$tpe: Smithy maps have String keys, but this one has $key"
    }

    final case class UnsupportedCollection(tpe: String, build: String) extends DerivationError {

      def message: String =
        s"$tpe: a collection is built through a plain constructor or one returning Either[String, _], not $build"

    }

    final case class UnsupportedUnionCase(union: String, caseName: String) extends DerivationError {

      def message: String =
        s"$union.$caseName: a union case must be a singleton (a Unit member) or have exactly one field"

    }

    final case class UnsupportedValueType(tpe: String, wrap: String) extends DerivationError {

      def message: String =
        s"$tpe: a value type is read through a plain constructor or one returning Either[String, _], not $wrap"

    }

    final case class NotConstructible(tpe: String) extends DerivationError {
      def message: String = s"$tpe: its primary constructor is not accessible here"
    }

    final case class AmbiguousProvidedCodec(codec: String, reason: String) extends DerivationError {
      def message: String = s"$codec: more than one is provided, so none was used: $reason"
    }

    final case class ProvidedCodecFailed(codec: String, reason: String) extends DerivationError {

      def message: String =
        s"$codec: one is provided but its own macro failed, so it wasn't replaced by a derived one: $reason"

    }

  }

  // ------------------------------------------------------------------------------------------------ types

  /**
    * Kept out of implicit scope, so that a `Type[X]` never resolves to itself (Hearth's
    * recommendation).
    */
  private object Types {

    val Writer: Type[ShapeWriter]                      = Type.of[ShapeWriter]
    val Reader: Type[ShapeReader]                      = Type.of[ShapeReader]
    val Schema: Type[Schema]                           = Type.of[Schema]
    val Members: Type[IndexedSeq[Schema]]              = Type.of[IndexedSeq[Schema]]
    val Unit: Type[Unit]                               = Type.of[Unit]
    val Boolean: Type[Boolean]                         = Type.of[Boolean]
    val Int: Type[Int]                                 = Type.of[Int]
    val Long: Type[Long]                               = Type.of[Long]
    val String: Type[String]                           = Type.of[String]
    val Codec: Type.Ctor1[ShapeCodec]                  = Type.Ctor1.of[ShapeCodec]
    val SchemaCodec: Type.Ctor1[SchemaCodec]           = Type.Ctor1.of[SchemaCodec]
    val SimpleCodec: Type.Ctor1[SimpleCodec]           = Type.Ctor1.of[SimpleCodec]
    val Option: Type.Ctor1[Option]                     = Type.Ctor1.of[Option]
    val List: Type.Ctor1[List]                         = Type.Ctor1.of[List]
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
    implicit val SchemaT: Type[Schema]        = Types.Schema
    implicit val WriterT: Type[ShapeWriter]   = Types.Writer
    implicit val ReaderT: Type[ShapeReader]   = Types.Reader
    implicit val UnitT: Type[Unit]            = Types.Unit
    implicit val CodecA: Type[SchemaCodec[A]] = Types.SchemaCodec[A]
    implicit val OptionA: Type[Option[A]]     = Types.Option[A]
    run[A, SchemaCodec[A]]("HearthCodec.derived") {
      val shared = Shared(ValDefsCache.mlocal, Type[A].as_??)
      // The two bodies are derived with parTuple, not one after the other, so a type that fails both ways reports
      // every error of both; identical messages are merged when they're rendered.
      for {
        _             <- loadExtensionsOnce
        (write, read) <- writer[A](shared).parTuple(reader[A](shared))
        absent        <- absentOf[A]
        cache         <- shared.cache.get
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
    implicit val ListE: Type[List[E]] = Types.List[E]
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
    implicit val LogT: Type[HearthCodec.LogDerivation] = Types.LogDerivation
    val imported                                       = Expr.summonImplicit[HearthCodec.LogDerivation].toOption
    val log                                            = imported.isDefined || logConfigured
    val derived                                        = Log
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
  private def timeout: FiniteDuration = {
    def seconds(n: Int) = FiniteDuration(n.toLong, TimeUnit.SECONDS)
    setting("timeout").fold(seconds(30)) { value =>
      value.asInt
        .orElse(value.asString.flatMap(_.toIntOption))
        .map(seconds)
        .orElse(value.asFiniteDuration)
        .filter(_.toNanos > 0)
        .getOrElse {
          Environment.reportWarn(
            s"smithy.scala.hearth.timeout: expected a positive number of seconds or a duration such as 90s, got $value; using 30s"
          )
          seconds(30)
        }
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

  // ------------------------------------------------------------------------------------------------ shared state

  /**
    * The cache of helper defs and lazy vals for one derived instance, and the type being derived.
    */
  final case class Shared(cache: MLocal[ValDefsCache], self: ??)

  private type WriteCall[B] = (Expr[ShapeWriter], Expr[Schema], Expr[B]) => Expr[Unit]
  private type ReadCall[B]  = (Expr[ShapeReader], Expr[Schema]) => Expr[B]

  /**
    * A summoned codec, held in a lazy val of the instance: resolved once, not on every call.
    */
  private def cachedInstance[B: Type](
      shared: Shared,
      instance: Expr[ShapeCodec[B]]
  ): MIO[Expr[ShapeCodec[B]]] = {
    implicit val CodecB: Type[ShapeCodec[B]] = Types.Codec[B]
    shared.cache.get0Ary[ShapeCodec[B]]("instance").flatMap {
      case Some(cached) => MIO.pure(cached)
      case None         =>
        shared.cache.buildCachedWith(
          "instance",
          ValDefBuilder.ofLazy[ShapeCodec[B]](s"codec_${Type.shortName[B]}")
        ) { _ =>
          instance
        } >> shared.cache.get0Ary[ShapeCodec[B]]("instance").map(_.get)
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
  private def provided[B: Type](shared: Shared): MIO[Option[Expr[ShapeCodec[B]]]] = {
    implicit val CodecB: Type[ShapeCodec[B]] = Types.Codec[B]
    import shared.self.Underlying as Self
    if (Type[B] =:= Type[Self]) MIO.pure(None)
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
              cachedInstance[B](shared, instance).map(Some(_)),
          _ => MIO.fail(DerivationError.AmbiguousProvidedCodec(codec, why)),
          _ =>
            Log.info(s"$codec: the implicit search diverged ($why); deriving it") >> MIO.pure(None),
          _ => MIO.pure(None)
        )
    }
  }

  // ------------------------------------------------------------------------------------------------ simple types

  /**
    * A Smithy simple type: its writer/reader call, and its zero value for a missing required
    * member.
    */
  private final case class Simple[B](write: WriteCall[B], read: ReadCall[B], zero: Expr[B])

  private def simple[B: Type]: Option[Simple[B]] = {
    def as[X](s: Simple[X]): Option[Simple[B]] = Some(s.asInstanceOf[Simple[B]])
    if (Type[B] =:= Type.of[Boolean])
      as(
        Simple[Boolean](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBoolean(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBoolean(Expr.splice(s))),
          Expr.quote(false)
        )
      )
    else if (Type[B] =:= Type.of[Byte])
      as(
        Simple[Byte](
          (w, s, v) => Expr.quote(Expr.splice(w).writeByte(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readByte(Expr.splice(s))),
          Expr.quote(0.toByte)
        )
      )
    else if (Type[B] =:= Type.of[Short])
      as(
        Simple[Short](
          (w, s, v) => Expr.quote(Expr.splice(w).writeShort(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readShort(Expr.splice(s))),
          Expr.quote(0.toShort)
        )
      )
    else if (Type[B] =:= Type.of[Int])
      as(
        Simple[Int](
          (w, s, v) => Expr.quote(Expr.splice(w).writeInteger(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readInteger(Expr.splice(s))),
          Expr.quote(0)
        )
      )
    else if (Type[B] =:= Type.of[Long])
      as(
        Simple[Long](
          (w, s, v) => Expr.quote(Expr.splice(w).writeLong(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readLong(Expr.splice(s))),
          Expr.quote(0L)
        )
      )
    else if (Type[B] =:= Type.of[Float])
      as(
        Simple[Float](
          (w, s, v) => Expr.quote(Expr.splice(w).writeFloat(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readFloat(Expr.splice(s))),
          Expr.quote(0f)
        )
      )
    else if (Type[B] =:= Type.of[Double])
      as(
        Simple[Double](
          (w, s, v) => Expr.quote(Expr.splice(w).writeDouble(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readDouble(Expr.splice(s))),
          Expr.quote(0.0)
        )
      )
    else if (Type[B] =:= Type.of[BigInt])
      as(
        Simple[BigInt](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBigInteger(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBigInteger(Expr.splice(s))),
          Expr.quote(BigInt(0))
        )
      )
    else if (Type[B] =:= Type.of[BigDecimal])
      as(
        Simple[BigDecimal](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBigDecimal(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBigDecimal(Expr.splice(s))),
          Expr.quote(BigDecimal(0))
        )
      )
    else if (Type[B] =:= Type.of[String])
      as(
        Simple[String](
          (w, s, v) => Expr.quote(Expr.splice(w).writeString(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readString(Expr.splice(s))),
          Expr.quote("")
        )
      )
    else if (Type[B] =:= Type.of[Blob])
      as(
        Simple[Blob](
          (w, s, v) => Expr.quote(Expr.splice(w).writeBlob(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readBlob(Expr.splice(s))),
          Expr.quote(smithy.scala.runtime.Blob.empty)
        )
      )
    else if (Type[B] =:= Type.of[java.time.Instant])
      as(
        Simple[java.time.Instant](
          (w, s, v) => Expr.quote(Expr.splice(w).writeTimestamp(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readTimestamp(Expr.splice(s))),
          Expr.quote(java.time.Instant.EPOCH)
        )
      )
    else if (Type[B] =:= Type.of[Document])
      as(
        Simple[Document](
          (w, s, v) => Expr.quote(Expr.splice(w).writeDocument(Expr.splice(s), Expr.splice(v))),
          (r, s) => Expr.quote(Expr.splice(r).readDocument(Expr.splice(s))),
          Expr.quote(smithy.scala.runtime.Document.DNull)
        )
      )
    else None
  }

  /**
    * An opaque type over a Smithy simple type whose codec is the runtime's own: the generator's
    * `given codec: rt.SimpleCodec[CityName] = rt.ShapeCodec.string`. It's written and read inline
    * as its base type, like a plain `String` member, instead of through the companion's codec (a
    * lazy val, then the runtime codec's function values). The casts cost nothing: an opaque type is
    * its base type at runtime. A codec of the user's own for an opaque type isn't a `SimpleCodec`,
    * so this doesn't apply and the provided-codec rule calls it.
    */
  private def opaqueSimple[B: Type]: Option[Simple[B]] =
    if (!Type[B].isOpaqueType) None
    else
      Type[B].opaqueUnderlyingType.flatMap { underlying =>
        import underlying.Underlying as U
        implicit val SimpleCodecB: Type[SimpleCodec[B]] = Types.SimpleCodec[B]
        val runtimeCodec                                = Expr
          .summonImplicitIgnoring[SimpleCodec[B]](ignoredImplicits*)
          .fold(_ => true, _ => false, _ => false, _ => false)
        if (!runtimeCodec) None
        else
          simple[U].map { base =>
            Simple[B](
              (w, s, v) => base.write(w, s, Expr.quote(Expr.splice(v).asInstanceOf[U])),
              (r, s) => Expr.quote(Expr.splice(base.read(r, s)).asInstanceOf[B]),
              Expr.quote(Expr.splice(base.zero).asInstanceOf[B])
            )
          }
      }

  // ------------------------------------------------------------------------------------------------ helper defs

  /**
    * Reasons recorded when none of the inlined leaf rules (`opaqueSimple`, `provided`, `simple`)
    * matched a type, so unsupported-type errors still list every rule tried.
    */
  private val leafRuleReasons: List[String] = List(
    "not an opaque type over a Smithy simple type: not one, or its codec isn't the runtime's",
    "not a provided ShapeCodec: none in implicit scope",
    "not a Smithy simple type: not one of them"
  )

  /**
    * `write_B(w, s, v)`: trivial leaf types (simple types, runtime-inlined opaque simples, and
    * already-cached provided codecs) are emitted directly at the call site without an extra helper
    * `def`. Every other type gets one helper `def`, forward-declared before its body so recursion
    * finds it.
    */
  private def writer[B: Type](shared: Shared): MIO[WriteCall[B]] = {
    implicit val WriterT: Type[ShapeWriter] = Types.Writer
    implicit val SchemaT: Type[Schema]      = Types.Schema
    implicit val UnitT: Type[Unit]          = Types.Unit
    val tpe                                 = Type.plainPrint[B]
    opaqueSimple[B] match {
      case Some(s) =>
        Log.info(s"$tpe: handled as an opaque type over a Smithy simple type") >> MIO.pure(s.write)
      case None =>
        provided[B](shared).flatMap {
          case Some(codec) =>
            Log.info(s"$tpe: handled as a provided ShapeCodec") >>
              MIO.pure((w, s, v) =>
                Expr.quote(Expr.splice(codec).write(Expr.splice(w), Expr.splice(s), Expr.splice(v)))
              )
          case None =>
            simple[B] match {
              case Some(s) =>
                Log.info(s"$tpe: handled as a Smithy simple type") >> MIO.pure(s.write)
              case None =>
                shared.cache.get3Ary[ShapeWriter, Schema, B, Unit]("write").flatMap {
                  case Some(call) =>
                    Log.info(s"Reusing write_${Type.shortName[B]}") >> MIO.pure(call)
                  case None =>
                    val builder = ValDefBuilder
                      .ofDef3[ShapeWriter, Schema, B, Unit](s"write_${Type.shortName[B]}")
                    for {
                      _ <- shared.cache.forwardDeclare("write", builder)
                      _ <- MIO.scoped { runSafe =>
                             runSafe(
                               shared.cache.buildCachedWith("write", builder) {
                                 case (_, (w, s, v)) => runSafe(deriveWrite[B](shared, w, s, v))
                               }
                             )
                           }
                      call <- shared.cache.get3Ary[ShapeWriter, Schema, B, Unit]("write")
                    } yield call.get
                }
            }
        }
    }
  }

  /**
    * `read_B(r, s)`, like [[writer]].
    */
  private def reader[B: Type](shared: Shared): MIO[ReadCall[B]] = {
    implicit val ReaderT: Type[ShapeReader] = Types.Reader
    implicit val SchemaT: Type[Schema]      = Types.Schema
    val tpe                                 = Type.plainPrint[B]
    opaqueSimple[B] match {
      case Some(s) =>
        Log.info(s"$tpe: handled as an opaque type over a Smithy simple type") >> MIO.pure(s.read)
      case None =>
        provided[B](shared).flatMap {
          case Some(codec) =>
            Log.info(s"$tpe: handled as a provided ShapeCodec") >>
              MIO.pure((r, s) =>
                Expr.quote(Expr.splice(codec).read(Expr.splice(r), Expr.splice(s)))
              )
          case None =>
            simple[B] match {
              case Some(s) =>
                Log.info(s"$tpe: handled as a Smithy simple type") >> MIO.pure(s.read)
              case None =>
                shared.cache.get2Ary[ShapeReader, Schema, B]("read").flatMap {
                  case Some(call) =>
                    Log.info(s"Reusing read_${Type.shortName[B]}") >> MIO.pure(call)
                  case None =>
                    val builder =
                      ValDefBuilder.ofDef2[ShapeReader, Schema, B](s"read_${Type.shortName[B]}")
                    for {
                      _ <- shared.cache.forwardDeclare("read", builder)
                      _ <- MIO.scoped { runSafe =>
                             runSafe(
                               shared.cache.buildCachedWith("read", builder) { case (_, (r, s)) =>
                                 runSafe(deriveRead[B](shared, r, s))
                               }
                             )
                           }
                      call <- shared.cache.get2Ary[ShapeReader, Schema, B]("read")
                    } yield call.get
                }
            }
        }
    }
  }

  /**
    * Reads a value known to be non-null (inside `if (!r.isNull)`): an `Option[Item]` reads `Item`
    * and wraps it directly, avoiding a redundant `r.isNull` check and `read_Option` helper `def`.
    */
  private def nonNullReader[B: Type](shared: Shared): MIO[ReadCall[B]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        reader[Item](shared).map(readItem => (r, s) => isOption.value.of(readItem(r, s)))
      case _ => reader[B](shared)
    }

  // ------------------------------------------------------------------------------------------------ rules

  private type Attempt[T] = MIO[Either[String, T]]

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
      case Nil => MIO.fail(DerivationError.UnsupportedType(tpe, priorReasons ++ reasons.reverse))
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
      shared: Shared,
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  ): MIO[Expr[Unit]] =
    Log.namedScope(s"write ${Type.prettyPrint[B]}") {
      firstRule[Expr[Unit]](
        Type.plainPrint[B],
        List(
          "a Java enum"     -> (() => MIO.pure(writeJavaEnum[B](w, s, v))),
          "an Option"       -> (() => writeOption[B](shared, w, s, v)),
          "a list or a map" -> (() => writeCollection[B](shared, w, s, v)),
          "a value type"    -> (() => writeValueType[B](shared, w, s, v)),
          "a structure"     -> (() => writeStructure[B](shared, w, s, v)),
          "a union"         -> (() => writeUnion[B](shared, w, s, v))
        ),
        priorReasons = leafRuleReasons
      )
    }

  private def deriveRead[B: Type](
      shared: Shared,
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): MIO[Expr[B]] =
    Log.namedScope(s"read ${Type.prettyPrint[B]}") {
      firstRule[Expr[B]](
        Type.plainPrint[B],
        List(
          "a Java enum"     -> (() => MIO.pure(readJavaEnum[B](r, s))),
          "an Option"       -> (() => readOption[B](shared, r, s)),
          "a list or a map" -> (() => readCollection[B](shared, r, s)),
          "a value type"    -> (() => readValueType[B](shared, r, s)),
          "a structure"     -> (() => readStructure[B](shared, r, s)),
          "a union"         -> (() => readUnion[B](shared, r, s))
        ),
        priorReasons = leafRuleReasons
      )
    }

  // ------------------------------------------------------------------------------------------------ Java enums

  /**
    * A Java enum's constants by name, in declaration order: `java.time.DayOfWeek` gives `MONDAY` to
    * `SUNDAY`. Since Hearth 0.4.6 this works for an enum read from a class file (the JDK, a library
    * jar) too, where it used to find no constants. Such an enum also parses as an `Enum` now, so
    * this rule has to come before the union rule, which would write a constant as a union member.
    */
  private def javaEnumConstants[B: Type]: Either[String, List[(String, Expr[B])]] =
    if (!Type.isJavaEnum[B]) Left("not a Java enum")
    else
      Enum
        .parse[B]
        .toEither
        .map(_.directChildren.toList.flatMap { case (name, child) =>
          import child.Underlying as C
          Expr.singletonOf[C].map(constant => name -> constant.upcast[B])
        })

  /**
    * A Java enum constant, written as its name, as a Smithy string enum is: `MONDAY` is `"MONDAY"`.
    */
  private def writeJavaEnum[B: Type](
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
  private def readJavaEnum[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): Either[String, Expr[B]] = {
    implicit val StringT: Type[String] = Types.String
    javaEnumConstants[B].map { constants =>
      val known = Expr(constants.map(_._1).mkString(", "))
      Expr.quote {
        val name = Expr.splice(r).readString(Expr.splice(s))
        Expr.splice(
          matchOnLiteral[String, B](
            Expr.quote(name),
            constants.map { case (constant, value) => Expr(constant) -> value },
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
  private def writeValueType[B: Type](
      shared: Shared,
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  ): Attempt[Expr[Unit]] =
    Type[B] match {
      case _ if Type.isNamedTuple[B] => MIO.pure(Left("a named tuple, not a value type"))
      case IsValueType(isValueType)  =>
        import isValueType.Underlying as Inner
        implicit val UnitT: Type[Unit] = Types.Unit
        writer[Inner](shared).map { write =>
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
  private lazy val javaBoxed: List[??] = List(
    Type.of[java.lang.Boolean].as_??,
    Type.of[java.lang.Byte].as_??,
    Type.of[java.lang.Short].as_??,
    Type.of[java.lang.Integer].as_??,
    Type.of[java.lang.Long].as_??,
    Type.of[java.lang.Float].as_??,
    Type.of[java.lang.Double].as_??,
    Type.of[java.lang.Character].as_??
  )

  private def isJavaBoxed[B: Type]: Boolean = javaBoxed.exists { boxed =>
    import boxed.Underlying as Boxed
    Type[B] =:= Type[Boxed]
  }

  /**
    * Reads the wrapped value, then wraps it. A smart constructor (`Either[String, B]`) that rejects
    * the value is a `SerializationException` naming the member, so validation runs while the input
    * is read.
    */
  private def readValueType[B: Type](
      shared: Shared,
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): Attempt[Expr[B]] =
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
              reader[Inner](shared).map { read =>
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
              implicit val EitherT: Type[Either[String, B]] = Type.of[Either[String, B]]
              reader[Inner](shared).map { read =>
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

  // ------------------------------------------------------------------------------------------------ Option

  /**
    * In a list or map an empty Option is a null (a `@sparse` collection); structures leave it out
    * instead.
    */
  private def writeOption[B: Type](
      shared: Shared,
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  ): Attempt[Expr[Unit]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        implicit val UnitT: Type[Unit] = Types.Unit
        writer[Item](shared).map { write =>
          Right(
            isOption.value.fold[Unit](v)(
              onEmpty = Expr.quote(Expr.splice(w).writeNull(Expr.splice(s))),
              onSome = item => write(w, s, item)
            )
          )
        }
      case _ => MIO.pure(Left("not an Option"))
    }

  private def readOption[B: Type](
      shared: Shared,
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): Attempt[Expr[B]] =
    Type[B] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        reader[Item](shared).map { read =>
          Right(Expr.quote {
            if (Expr.splice(r).isNull) Expr.splice(isOption.value.empty)
            else Expr.splice(isOption.value.of(read(r, s)))
          })
        }
      case _ => MIO.pure(Left("not an Option"))
    }

  // ------------------------------------------------------------------------------------------------ lists and maps

  private def writeCollection[B: Type](
      shared: Shared,
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  ): Attempt[Expr[Unit]] = {
    implicit val UnitT: Type[Unit]     = Types.Unit
    implicit val SchemaT: Type[Schema] = Types.Schema
    implicit val StringT: Type[String] = Types.String
    Type[B] match {
      case IsCollection(isCollection) =>
        import isCollection.Underlying as Item
        isCollection.value.asMap match {
          case Some(isMap) =>
            import isMap.{Key, Value}
            if (!(Type[Key] =:= Types.String))
              MIO.fail(DerivationError.UnsupportedMapKey(Type.plainPrint[B], Type.plainPrint[Key]))
            else
              writer[Value](shared).map { write =>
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
            writer[Item](shared).map { write =>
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

  private def readCollection[B: Type](
      shared: Shared,
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): Attempt[Expr[B]] = {
    implicit val SchemaT: Type[Schema] = Types.Schema
    implicit val StringT: Type[String] = Types.String
    implicit val UnitT: Type[Unit]     = Types.Unit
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
                  nonNullReader[Value](shared).map { read =>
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
                nonNullReader[Item](shared).map { read =>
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
        implicit val EitherT: Type[Either[String, B]] = Type.of[Either[String, B]]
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

  // ------------------------------------------------------------------------------------------------ structures

  private def writeStructure[B: Type](
      shared: Shared,
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  ): Attempt[Expr[Unit]] = {
    implicit val UnitT: Type[Unit]                  = Types.Unit
    implicit val MembersT: Type[IndexedSeq[Schema]] = Types.Members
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
              fieldWriter[F](shared, fieldValue, index)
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
      shared: Shared,
      value: Expr[F],
      index: Int
  ): MIO[(Expr[ShapeWriter], Expr[IndexedSeq[Schema]]) => Expr[Unit]] = {
    implicit val UnitT: Type[Unit]                         = Types.Unit
    implicit val SchemaT: Type[Schema]                     = Types.Schema
    def member(ms: Expr[IndexedSeq[Schema]]): Expr[Schema] =
      Expr.quote(Expr.splice(ms)(Expr.splice(Expr(index))))
    Type[F] match {
      case IsOption(isOption) =>
        import isOption.Underlying as Item
        writer[Item](shared).map { write => (sw, ms) =>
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
        writer[F](shared).map(write => (sw, ms) => write(sw, member(ms), value))
    }
  }

  /**
    * Runs the code of the member being read, by its index; an unknown index does nothing.
    */
  private def matchOnMember(member: Expr[Schema], code: List[(Int, Expr[Unit])]): Expr[Unit] = {
    implicit val UnitT: Type[Unit] = Types.Unit
    implicit val IntT: Type[Int]   = Types.Int
    matchOnLiteral[Int, Unit](
      Expr.quote(Expr.splice(member).memberIndex),
      code.map { case (index, assign) => Expr(index) -> assign },
      Expr.quote(())
    )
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

  private def readStructure[B: Type](
      shared: Shared,
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): Attempt[Expr[B]] = {
    implicit val SchemaT: Type[Schema] = Types.Schema
    implicit val LongT: Type[Long]     = Types.Long
    implicit val UnitT: Type[Unit]     = Types.Unit
    val parsed: Either[String, (List[(Parameter, Int)], (Parameter => MIO[Expr_??]) => MIO[Option[Expr[B]]])] =
      CaseClass.parse[B].toEither match {
        case Right(_) if Type.isObject[B] || Type.isVal[B] => Left("a singleton")
        case Right(caseClass)                              =>
          Right(
            (
              caseClass.primaryConstructor.totalParameters.flatten.toList.map(_._2).zipWithIndex,
              makeArg => caseClass.parConstruct[MIO](makeArg)
            )
          )
        case Left(reason) =>
          NamedTuple.parse[B].toEither match {
            case Left(_)   => Left(reason)
            case Right(nt) =>
              Right(
                (
                  nt.primaryConstructor.totalParameters.flatten.toList.map(_._2).zipWithIndex,
                  makeArg =>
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
      case Left(reason)              => MIO.pure(Left(reason))
      case Right((params, buildObj)) =>
        if (params.isEmpty)
          MIO.scoped { runSafe =>
            val construct = runSafe(
              buildObj(_ => MIO.fail(DerivationError.NotConstructible(Type.plainPrint[B])))
            ).getOrElse(runSafe(MIO.fail(DerivationError.NotConstructible(Type.plainPrint[B]))))
            Right(Expr.quote {
              Expr.splice(r).readStruct(Expr.splice(s))((_, _) => ())
              Expr.splice(construct)
            })
          }
        else
          params
            .parTraverse { case (param, index) =>
              import param.tpe.Underlying as F
              Log.namedScope(s"field ${param.name}: ${Type.prettyPrint[F]}") {
                for {
                  read    <- nonNullReader[F](shared)
                  missing <- missingValue[F](shared, param)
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
                  implicit val FieldT: Type[F] = f.tpe
                  f.missing match {
                    case Missing.Direct(init, _) =>
                      val (value, setValue) = runSafe(ValDefs.createVar[F](init))
                      FieldSlot(f.param.name, (m, mr) => setValue(f.read(mr, m)), value.as_??)
                    case Missing.Deferred(fallback) =>
                      val (value, setValue) =
                        runSafe(ValDefs.createVar[F](Expr.quote(null.asInstanceOf[F])))
                      val (seenMask, setSeenMask) = seenMaskOpt.get
                      val mask                    = Expr(1L << deferredBits(f.index))
                      val member = Expr.quote(Expr.splice(s).members(Expr.splice(Expr(f.index))))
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
                implicit val ValuesT: Type[Array[Any]] = Types.AnyArray
                implicit val SeenT: Type[Array[Long]]  = Types.LongArray
                val size                               = Expr(fields.size)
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
                    implicit val FieldT: Type[F] = f.tpe
                    val index                    = Expr(f.index)
                    f.missing match {
                      case Missing.Direct(init, isNullInit) =>
                        val arg =
                          if (isNullInit)
                            Expr.quote(Expr.splice(values).apply(Expr.splice(index)).asInstanceOf[F])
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
                              Expr.splice(values).update(Expr.splice(index), Expr.splice(f.read(mr, m)))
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
                    runSafe(buildObj(param => MIO.pure(byName(param.name).arg)))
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
  private def missingValue[F: Type](
      shared: Shared,
      param: Parameter
  ): MIO[Missing[F]] = {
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
            provided[F](shared).map {
              case Some(codec) =>
                Missing.Deferred(member =>
                  Expr.quote(Expr.splice(codec).absent.getOrElse(Expr.splice(fail(member))))
                )
              case None => Missing.Deferred(fail)
            }
        }
    }
  }

  // ------------------------------------------------------------------------------------------------ unions

  private val UnknownMemberCase = "UnknownMember"

  /**
    * A union is a Scala 3 enum: one case per member, in member order, each a singleton (a `Unit`
    * member) or a case class with one field, then `UnknownMember(name)`. Case `i` is member `i`
    * (Scala 3 enums list cases in declaration order).
    */
  private def unionCases[B: Type]: Either[String, List[(String, ??<:[B])]] =
    Enum.parse[B].toEither.map(_.directChildren.toList)

  private def caseIndex[B: Type, C: Type](cases: List[(String, ??<:[B])]): Int =
    cases.indexWhere { case (_, child) => import child.Underlying as X; Type[X] =:= Type[C] }

  private def writeUnion[B: Type](
      shared: Shared,
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  ): Attempt[Expr[Unit]] = {
    implicit val UnitT: Type[Unit]     = Types.Unit
    implicit val SchemaT: Type[Schema] = Types.Schema
    Enum.parse[B].toEither match {
      case Left(reason) => MIO.pure(Left(reason))
      case Right(enumm) =>
        val cases = enumm.directChildren.toList
        enumm
          .parMatchOn[MIO, Unit](v) { matched =>
            import matched.{Underlying as C, value as caseValue}
            val index  = caseIndex[B, C](cases)
            val name   = cases(index)._1
            def member = Expr.quote(Expr.splice(s).members(Expr.splice(Expr(index))))
            if (name == UnknownMemberCase)
              MIO.pure(
                Expr.quote(smithy.scala.hearth.HearthCodec.unknownUnionMember(Expr.splice(s)))
              )
            else if (Expr.singletonOf[C].isDefined)
              MIO.pure(
                Expr.quote(
                  Expr
                    .splice(w)
                    .writeStruct(Expr.splice(s))(sw => sw.writeStruct(Expr.splice(member))(_ => ()))
                )
              )
            else
              CaseClass.parse[C].toOption.map(_.caseFieldValuesAt(caseValue).toList) match {
                case Some(List((_, field))) =>
                  import field.{Underlying as F, value as fieldValue}
                  writer[F](shared).map { write =>
                    Expr.quote(Expr.splice(w).writeStruct(Expr.splice(s)) { sw =>
                      Expr.splice(write(Expr.quote(sw), member, fieldValue))
                    })
                  }
                case _ => MIO.fail(DerivationError.UnsupportedUnionCase(Type.plainPrint[B], name))
              }
          }
          .map(_.toRight("an enum without cases"))
    }
  }

  private def readUnion[B: Type](
      shared: Shared,
      r: Expr[ShapeReader],
      s: Expr[Schema]
  ): Attempt[Expr[B]] = {
    implicit val UnitT: Type[Unit]     = Types.Unit
    implicit val StringT: Type[String] = Types.String
    implicit val SchemaT: Type[Schema] = Types.Schema
    unionCases[B] match {
      case Left(reason) => MIO.pure(Left(reason))
      case Right(cases) =>
        val unknown = cases.find(_._1 == UnknownMemberCase)
        // One builder per known case: given the member's reader, the value of that case.
        cases.zipWithIndex
          .filterNot(_._1._1 == UnknownMemberCase)
          .parTraverse { case ((name, child), index) =>
            import child.Underlying as C
            // the builders return MIO and are run by the block that splices them (a runSafe is only valid
            // inside the MIO.scoped that created it)
            Expr.singletonOf[C] match {
              case Some(singleton) =>
                MIO.pure(
                  (index, (_: Expr[ShapeReader], _: Expr[Schema]) => MIO.pure(singleton.upcast[B]))
                )
              case None =>
                CaseClass
                  .parse[C]
                  .toOption
                  .map(cc => (cc, cc.primaryConstructor.totalParameters.flatten.toList)) match {
                  case Some((cc, List((_, param)))) =>
                    import param.tpe.Underlying as F
                    reader[F](shared).map { read =>
                      (
                        index,
                        (mr: Expr[ShapeReader], m: Expr[Schema]) =>
                          cc.parConstruct[MIO](_ => MIO.pure(read(mr, m).as_??)).flatMap {
                            case Some(built) => MIO.pure(built.upcast[B])
                            case None        =>
                              MIO.fail(DerivationError.NotConstructible(Type.plainPrint[C]))
                          }
                      )
                    }
                  case _ => MIO.fail(DerivationError.UnsupportedUnionCase(Type.plainPrint[B], name))
                }
            }
          }
          .flatMap { builders =>
            MIO.scoped { runSafe =>
              Right(unknown match {
                case Some((_, child)) =>
                  import child.Underlying as C
                  def unknownValue(name: Expr[String]): Expr[B] =
                    CaseClass
                      .parse[C]
                      .toOption
                      .flatMap(cc => runSafe(cc.parConstruct[MIO](_ => MIO.pure(name.as_??))))
                      .map(_.upcast[B])
                      .getOrElse(
                        runSafe(
                          MIO.fail(
                            DerivationError
                              .UnsupportedUnionCase(Type.plainPrint[B], UnknownMemberCase)
                          )
                        )
                      )
                  ValDefs.directStyle
                    .scoped { runVals =>
                      val (result, setResult) =
                        runVals(ValDefs.createVar[B](Expr.quote(null.asInstanceOf[B])))
                      val (name, setName) = runVals(ValDefs.createVar[String](Expr.quote("")))
                      (result, setResult, name, setName)
                    }
                    .use { case (result, setResult, name, setName) =>
                      def assignments(m: Expr[Schema], mr: Expr[ShapeReader]): Expr[Unit] =
                        matchOnMember(
                          m,
                          builders.map { case (index, build) =>
                            index -> setResult(runSafe(build(mr, m)))
                          }
                        )
                      Expr.quote {
                        Expr
                          .splice(r)
                          .readStruct(
                            Expr.splice(s),
                            (n: String) => Expr.splice(setName(Expr.quote(n)))
                          ) { (m, mr) =>
                            if (!mr.isNull) Expr.splice(assignments(Expr.quote(m), Expr.quote(mr)))
                          }
                        if (Expr.splice(result).asInstanceOf[AnyRef] ne null) Expr.splice(result)
                        else Expr.splice(unknownValue(name))
                      }
                    }
                case None =>
                  ValDefs.directStyle
                    .scoped { runVals =>
                      runVals(ValDefs.createVar[B](Expr.quote(null.asInstanceOf[B])))
                    }
                    .use { case (result, setResult) =>
                      def assignments(m: Expr[Schema], mr: Expr[ShapeReader]): Expr[Unit] =
                        matchOnMember(
                          m,
                          builders.map { case (index, build) =>
                            index -> setResult(runSafe(build(mr, m)))
                          }
                        )
                      Expr.quote {
                        Expr.splice(r).readStruct(Expr.splice(s)) { (m, mr) =>
                          if (!mr.isNull) Expr.splice(assignments(Expr.quote(m), Expr.quote(mr)))
                        }
                        if (Expr.splice(result).asInstanceOf[AnyRef] ne null) Expr.splice(result)
                        else smithy.scala.hearth.HearthCodec.missing(Expr.splice(s))
                      }
                    }
              })
            }
          }
    }
  }

  /**
    * What a codec says for a missing required member of its type: a union's unknown case, else
    * nothing.
    */
  private def absentOf[A: Type]: MIO[Option[Expr[A]]] = {
    implicit val StringT: Type[String] = Types.String
    val unknown                        = for {
      cases      <- unionCases[A].toOption
      (_, child) <- cases.find(_._1 == UnknownMemberCase)
    } yield child
    unknown match {
      case None        => MIO.pure(None)
      case Some(child) =>
        import child.Underlying as C
        CaseClass.parse[C].toOption match {
          case None     => MIO.pure(None)
          case Some(cc) =>
            cc.parConstruct[MIO](_ => MIO.pure(Expr("").as_??)).map(_.map(_.upcast[A]))
        }
    }
  }

}
