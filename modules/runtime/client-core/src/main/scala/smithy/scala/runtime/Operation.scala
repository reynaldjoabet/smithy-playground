package smithy.scala.runtime

import scala.compiletime.erasedValue
import scala.compiletime.error
import scala.compiletime.summonInline

import smithy.scala.runtime.http.Headers

/**
  * Details of a modelled error a response turned into, filled in by the protocol.
  */
final case class ErrorMetadata(
    code: String,
    statusCode: Int,
    requestId: Option[String],
    headers: Headers
)

/**
  * The base class of every generated error. Accessors are prefixed `smithy` so they can't clash
  * with an error's own members (AWS errors often have `Code` or `ErrorCode` members).
  */
abstract class ServiceException(
    val smithyShapeId: ShapeId,
    message: String,
    val smithyFault: String
) extends RuntimeException(if (message eq null) smithyShapeId.name else message) {

  @volatile private var metadata: Option[ErrorMetadata] = None
  def smithyMetadata: Option[ErrorMetadata]             = metadata
  private[runtime] def attach(m: ErrorMetadata): Unit   = metadata = Some(m)

  /**
    * True when the model marks the error `@retryable`.
    */
  def smithyRetryable: Boolean  = false
  def smithyThrottling: Boolean = false

}

/**
  * An error code the operation doesn't model.
  */
final class UnknownServiceException(val code: String, message: String, statusCode: Int)
    extends ServiceException(
      ShapeId("", code),
      s"$code (HTTP $statusCode): $message",
      if (statusCode >= 500) "server" else "client"
    )

/**
  * How to build one modelled error from a response body.
  */
final class ErrorType(val schema: Schema, val read: ShapeReader => ServiceException)

/**
  * Maps error codes from the wire to generated error classes (smithy-java's `TypeRegistry`).
  */
final class TypeRegistry(types: Seq[ErrorType]) {

  private val byId   = types.map(t => t.schema.id -> t).toMap
  private val byName = types.map(t => t.schema.id.name -> t).toMap

  /**
    * Accepts a full shape id or a bare name, as protocols send either.
    */
  def find(code: String): Option[ErrorType] =
    if (code.contains('#'))
      byId.get(ShapeId.parse(code)).orElse(byName.get(ShapeId.parse(code).name))
    else byName.get(code)

  /**
    * The one error bound to this HTTP status with `@httpError`, for responses that carry no error
    * code. None when no error, or more than one, uses the status: the response can't be told apart
    * then.
    */
  def all: Seq[ErrorType] = types

  def findByStatus(status: Int): Option[ErrorType] =
    types.filter(_.schema.traitValue(Traits.HttpError).contains(status.toString)) match {
      case Seq(only) => Some(only)
      case _         => None
    }

}

object TypeRegistry {

  /**
    * A registry from a tuple of error types, `TypeRegistry.of[A *: B *: EmptyTuple]`. The tuple is
    * walked at compile time: each type's codec is summoned, and a type that isn't a
    * `ServiceException` is a compile error rather than a runtime surprise.
    */
  inline def of[Es <: Tuple]: TypeRegistry = new TypeRegistry(errorTypes[Es])

  private inline def errorTypes[Es <: Tuple]: List[ErrorType] = inline erasedValue[Es] match {
    case _: EmptyTuple => Nil
    case _: (e *: es)  =>
      inline erasedValue[e] match {
        case _: ServiceException =>
          val codec = summonInline[SchemaCodec[e]]
          ErrorType(
            codec.schema,
            r => codec.read(r, codec.schema).asInstanceOf[ServiceException]
          ) :: errorTypes[es]
        case _ => error("TypeRegistry.of: every error type must extend ServiceException")
      }
  }

}

/**
  * Everything the pipeline needs to call one operation. Generated once per operation.
  */
final class Operation[I, O](
    val id: ShapeId,
    inputCodec: SchemaCodec[I],
    outputCodec: SchemaCodec[O],
    val errors: TypeRegistry,
    val authSchemes: List[String],
    val traits: Traits
) {

  def name: String         = id.name
  def inputSchema: Schema  = inputCodec.schema
  def outputSchema: Schema = outputCodec.schema

  def writeInput(writer: ShapeWriter, value: I): Unit =
    inputCodec.write(writer, inputCodec.schema, value)

  def readOutput(reader: ShapeReader): O = outputCodec.read(reader, outputCodec.schema)

  /**
    * The reverse directions, for servers and for protocol tests that build an input from the model.
    */
  def readInput(reader: ShapeReader): I = inputCodec.read(reader, inputCodec.schema)

  def writeOutput(writer: ShapeWriter, value: O): Unit =
    outputCodec.write(writer, outputCodec.schema, value)

}

object Operation {

  /**
    * The input and output codecs come from context bounds, named with `as`. `traits` are the
    * operation's runtime traits, such as `@http` for the HTTP binding protocols; most operations
    * have none.
    */
  def of[I: SchemaCodec as in, O: SchemaCodec as out](
      id: ShapeId,
      errors: TypeRegistry,
      authSchemes: List[String],
      traits: Traits = Traits.empty
  ): Operation[I, O] =
    new Operation(id, in, out, errors, authSchemes, traits)

}

/**
  * The protocol a service speaks: one case per protocol trait that Smithy, AWS or this repo
  * defines, each carrying that trait's shape id. `AwsJson1_0`, `AwsJson1_1`, `RpcV2Json`,
  * `RpcV2Cbor`, `RestJson1` and `AwsQuery` are implemented; for the others
  * [[ClientProtocol.forService]] throws, and the generator refuses the model before it gets that
  * far (see docs/smithy/protocol-flows.md).
  *
  * @param traitId
  *   the protocol trait's shape id, as the model writes it. It's the protocol's identity:
  *   implemented protocols report it as [[ClientProtocol.id]], and unimplemented ones name it when
  *   they're refused.
  */
enum ProtocolInfo(val traitId: String) derives CanEqual {

  case AwsJson1_0 extends ProtocolInfo("aws.protocols#awsJson1_0")
  case AwsJson1_1 extends ProtocolInfo("aws.protocols#awsJson1_1")
  case RpcV2Json  extends ProtocolInfo("smithy.protocols#rpcv2Json")
  case RpcV2Cbor  extends ProtocolInfo("smithy.protocols#rpcv2Cbor")
  case RestJson1  extends ProtocolInfo("aws.protocols#restJson1")
  case RestXml    extends ProtocolInfo("aws.protocols#restXml")
  case AwsQuery   extends ProtocolInfo("aws.protocols#awsQuery")
  case Ec2Query   extends ProtocolInfo("aws.protocols#ec2Query")

  /**
    * This repo's JSON-RPC 2.0 definition.
    */
  case JsonRpc extends ProtocolInfo("jsonrpc#jsonRpc")

  /**
    * This repo's OAuth authorization server protocol.
    */
  case OAuthFormJson extends ProtocolInfo("oauth#oauthFormJson")

}

/**
  * Service-level facts from the model that the runtime needs.
  *
  * @param version
  *   the service shape's `version`, which awsQuery and ec2Query send as `Version=` with every
  *   request
  */
final case class ServiceInfo(
    id: ShapeId,
    sdkId: String,
    endpointPrefix: Option[String],
    signingName: Option[String],
    protocol: ProtocolInfo,
    version: String = ""
)
