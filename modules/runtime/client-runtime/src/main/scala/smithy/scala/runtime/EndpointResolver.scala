package smithy.scala.runtime

import java.net.URI

/**
  * Called once per invocation when the client has no explicit endpoint.
  */
trait EndpointResolver {
  def resolve(service: ServiceInfo, region: String): URI
}

object EndpointResolver {

  val aws: EndpointResolver = (service, region) =>
    service.endpointPrefix match {
      case Some(prefix) => URI.create(s"https://$prefix.$region.amazonaws.com")
      case None         =>
        throw new IllegalStateException(
          s"${service.sdkId} has no endpoint prefix; set ClientConfig.endpoint"
        )
    }

}
