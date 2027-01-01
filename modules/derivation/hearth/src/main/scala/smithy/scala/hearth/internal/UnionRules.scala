package smithy.scala.hearth
package internal

import smithy.scala.runtime.*
import hearth.fp.effect.*
import hearth.fp.instances.*
import hearth.fp.syntax.*
import hearth.std.*
import hearth.MacroCommons

private[hearth] trait UnionRules { this: HearthCodecMacrosImpl & MacroCommons & StdExtensions =>

  // ------------------------------------------------------------------------------------------------ unions

  private inline val UnknownMemberCase = "UnknownMember"

  private type UnionMember[B] = (name: String, shape: ??<:[B])

  /**
    * A union is a Scala 3 enum: one case per member, in member order, each a singleton (a `Unit`
    * member) or a case class with one field, then `UnknownMember(name)`. Case `i` is member `i`
    * (Scala 3 enums list cases in declaration order).
    */
  private def unionMembers[B: Type]: Either[String, List[UnionMember[B]]] =
    Enum.parse[B].toEither.map(_.directChildren.toList.map((n, s) => (name = n, shape = s)))

  private def unionMemberIndex[B: Type, C: Type](members: List[UnionMember[B]]): Int =
    members.indexWhere { m =>
      val shape = m.shape
      import shape.Underlying as X
      Type[X] =:= Type[C]
    }

  protected def writeUnion[B: Type](
      w: Expr[ShapeWriter],
      s: Expr[Schema],
      v: Expr[B]
  )(using DerivationContext): Attempt[Expr[Unit]] = {
    given UnitT: Type[Unit]     = Types.Unit
    given SchemaT: Type[Schema] = Types.Schema
    Enum.parse[B].toEither match {
      case Left(reason) => MIO.pure(Left(reason))
      case Right(enumm) =>
        val members: List[UnionMember[B]] =
          enumm.directChildren.toList.map((n, sh) => (name = n, shape = sh))
        if (members.isEmpty) MIO.pure(Left("an enum without cases"))
        else
          // Hoist `w.writeStruct(s)` once outside the match so an N-member union emits 1 lambda
          // instead of N. Throwing `unknownUnionMember` inside the callback aborts serialization.
          MIO.scoped { runSafe =>
            Right(
              Expr.quote(Expr.splice(w).writeStruct(Expr.splice(s)) { sw =>
                Expr.splice(
                  runSafe(
                    enumm.parMatchOn[MIO, Unit](v) { matched =>
                      import matched.{Underlying as C, value as caseValue}
                      val index  = unionMemberIndex[B, C](members)
                      val name   = members(index).name
                      def member = Expr.quote(Expr.splice(s).memberAt(Expr.splice(Expr(index))))
                      if (name == UnknownMemberCase)
                        MIO.pure(
                          Expr.quote(
                            smithy.scala.hearth.HearthCodec.unknownUnionMember(Expr.splice(s))
                          )
                        )
                      else if (Expr.singletonOf[C].isDefined)
                        MIO.pure(
                          Expr.quote(sw.writeStruct(Expr.splice(member))(_ => ()))
                        )
                      else
                        CaseClass
                          .parse[C]
                          .toOption
                          .map(_.caseFieldValuesAt(caseValue).toList) match {
                          case Some(List((_, field))) =>
                            import field.{Underlying as F, value as memberValue}
                            shapeWriter[F].map(write => write(Expr.quote(sw), member, memberValue))
                          case _ =>
                            MIO.fail(
                              DerivationError.UnsupportedUnionCase(Type.plainPrint[B], name)
                            )
                        }
                    }
                  ).get
                )
              })
            )
          }
    }
  }

  protected def readUnion[B: Type](
      r: Expr[ShapeReader],
      s: Expr[Schema]
  )(using DerivationContext): Attempt[Expr[B]] = {
    given UnitT: Type[Unit]     = Types.Unit
    given StringT: Type[String] = Types.String
    given SchemaT: Type[Schema] = Types.Schema
    type MemberBuilder = (index: Int, build: (Expr[ShapeReader], Expr[Schema]) => MIO[Expr[B]])
    unionMembers[B] match {
      case Left(reason)   => MIO.pure(Left(reason))
      case Right(members) =>
        val unknown = members.find(_.name == UnknownMemberCase)
        // One builder per known member: given the member's reader, the value of that member.
        members.zipWithIndex
          .filterNot(_._1.name == UnknownMemberCase)
          .parTraverse[MIO, MemberBuilder] { case (um, index) =>
            val shape = um.shape
            import shape.Underlying as C
            // the builders return MIO and are run by the block that splices them (a runSafe is only valid
            // inside the MIO.scoped that created it)
            Expr.singletonOf[C] match {
              case Some(singleton) =>
                MIO.pure(
                  (
                    index = index,
                    build = (_: Expr[ShapeReader], _: Expr[Schema]) => MIO.pure(singleton.upcast[B])
                  )
                )
              case None =>
                CaseClass
                  .parse[C]
                  .toOption
                  .map(cc => (cc, cc.primaryConstructor.totalParameters.flatten.toList)) match {
                  case Some((cc, List((_, param)))) =>
                    import param.tpe.Underlying as F
                    shapeReader[F].map { read =>
                      (
                        index = index,
                        build = (mr: Expr[ShapeReader], m: Expr[Schema]) =>
                          cc.parConstruct[MIO](_ => MIO.pure(read(mr, m).as_??)).flatMap {
                            case Some(built) => MIO.pure(built.upcast[B])
                            case None        =>
                              MIO.fail(DerivationError.NotConstructible(Type.plainPrint[C]))
                          }
                      )
                    }
                  case _ =>
                    MIO.fail(DerivationError.UnsupportedUnionCase(Type.plainPrint[B], um.name))
                }
            }
          }
          .flatMap { builders =>
            MIO.scoped { runSafe =>
              Right(unknown match {
                case Some(um) =>
                  val shape = um.shape
                  import shape.Underlying as C
                  def unknownMember(name: Expr[String]): Expr[B] =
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
                          builders.map(b => b.index -> setResult(runSafe(b.build(mr, m))))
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
                        else Expr.splice(unknownMember(name))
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
                          builders.map(b => b.index -> setResult(runSafe(b.build(mr, m))))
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
    * What a codec says for an absent required member of its type: a union's unknown member, else
    * nothing.
    */
  protected def absentOf[A: Type]: MIO[Option[Expr[A]]] = {
    given Type[String] = Types.String
    val unknown        = for {
      members <- unionMembers[A].toOption
      um      <- members.find(_.name == UnknownMemberCase)
    } yield um.shape
    unknown match {
      case None        => MIO.pure(None)
      case Some(shape) =>
        import shape.Underlying as C
        CaseClass.parse[C].toOption match {
          case None     => MIO.pure(None)
          case Some(cc) =>
            cc.parConstruct[MIO](_ => MIO.pure(Expr("").as_??)).map(_.map(_.upcast[A]))
        }
    }
  }

}
