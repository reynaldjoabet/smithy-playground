package smithy.scala.runtime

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
