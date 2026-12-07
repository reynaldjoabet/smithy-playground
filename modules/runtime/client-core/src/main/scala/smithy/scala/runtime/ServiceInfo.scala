package smithy.scala.runtime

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
