package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeId
import Naming.*

/**
  * Resolved Scala client surface. Rendering needs no model traversal or Smithy indexes.
  */
private[codegen] final case class ServiceIR(
    id: ShapeId,
    clientName: String,
    sdkId: String,
    documentation: String,
    endpoint: Option[String],
    signing: Option[String],
    protocolExpr: String,
    version: Option[String],
    operations: List[OperationIR]
)

private[codegen] final case class OperationIR(
    id: ShapeId,
    in: String,
    out: String,
    unitInput: Boolean,
    documentation: String,
    errors: List[String],
    auth: List[String],
    traits: List[(String, String)],
    pagination: Option[PaginationIR]
) {

  def method: String = escape(lowerCamel(id.getName))

  def signature: String =
    if (unitInput) s"def $method(): $out" else s"def $method(input: $in): $out"

}

private[codegen] final case class PaginationIR(
    input: String,
    tokenType: String,
    output: String,
    optional: Boolean,
    conversion: Option[String]
)

private[codegen] object ClientRenderer {

  def traitsExpr(traits: List[(String, String)]): String =
    if (traits.isEmpty) "rt.Traits.empty"
    else traits.map((k, v) => s"${lit(k)} -> ${lit(v)}").mkString("rt.Traits(", ", ", ")")

  def shapeIdExpr(id: ShapeId): String =
    s"rt.ShapeId(${lit(id.getNamespace)}, ${lit(id.getName)})"

  def render(service: ServiceIR): String = {
    import service.*
    val paginators = operations.flatMap { op =>
      op.pagination.map { page =>
        val output = if (page.optional) s"out.${page.output}" else s"scala.Some(out.${page.output})"
        val next   = page.conversion.fold(output)(f => s"$output.map($f)")
        import op.{in, out, method}
        op.documentation +
          s"  def ${lowerCamel(op.id.getName)}Paginator(input: $in): scala.collection.Iterator[$out] =\n" +
          s"    rt.Paginator.pages[$in, $out, ${page.tokenType}](input, in => $method(in), out => $next, (in, t) => in.copy(${page.input} = scala.Some(t)))\n"
      }
    }
    val operationVals = operations.map { o =>
      val errors = o.errors.map(_ + " *: ").mkString
      val auth   = o.auth.map(lit).mkString(", ")
      val traits = if (o.traits.isEmpty) "" else s", ${traitsExpr(o.traits)}"
      s"    lazy val ${o.id.getName}: rt.Operation[${o.in}, ${o.out}] =\n" +
        s"      rt.Operation.of[${o.in}, ${o.out}](${shapeIdExpr(o.id)}, rt.TypeRegistry.of[${errors}EmptyTuple], scala.collection.immutable.List($auth)$traits)\n"
    }
    val impls = operations.map { o =>
      val arg = if (o.unitInput) "()" else "input"
      s"    ${o.signature} = pipeline.invoke(Operations.${o.id.getName}, $arg)"
    }
    def option(value: Option[String]): String =
      value.fold("scala.None")(v => s"scala.Some(${lit(v)})")
    val endpointPrefix = option(endpoint)
    val signingName    = option(signing)
    val versionArg     = version.fold("")(v => s",\n    version = ${lit(v)}")
    service.documentation +
      s"trait $clientName {\n" +
      operations.map(o => o.documentation + s"  ${o.signature}\n").mkString("\n") +
      (if (paginators.isEmpty) "" else "\n" + paginators.mkString("\n")) +
      s"}\n\nobject $clientName {\n" +
      s"  val service: rt.ServiceInfo = rt.ServiceInfo(\n    ${shapeIdExpr(service.id)},\n    ${lit(sdkId)},\n" +
      s"    $endpointPrefix,\n    $signingName,\n    $protocolExpr$versionArg\n  )\n\n" +
      s"  def apply(config: rt.ClientConfig = rt.ClientConfig()): $clientName = new Impl(new rt.ClientPipeline(service, config))\n\n" +
      s"  object Operations {\n${operationVals.mkString("\n")}  }\n\n" +
      s"  private final class Impl(pipeline: rt.ClientPipeline) extends $clientName {\n${impls.mkString("\n")}\n  }\n}\n"
  }

}
