package smithy.scala.runtime
package protocols

import java.net.URI

import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import tools.jackson.databind.json.JsonMapper

/**
  * `aws.protocols#awsQuery` (IAM, STS, SNS, Elastic Load Balancing, RDS, CloudFormation ...): an
  * RPC protocol over forms and XML.
  *   - **Request:** `POST /` with a form body, `Action=<Operation>&Version=<service version>` and
  *     then the input's members as [[FormUrlCodec]] names them.
  *   - **Response:**
  *     `<OperationResponse><OperationResult>…</OperationResult><ResponseMetadata/></OperationResponse>`;
  *     the output's members are the children of `<OperationResult>`.
  *   - **Errors:**
  *     `<ErrorResponse><Error><Type/><Code/><Message/></Error><RequestId/></ErrorResponse>`. The
  *     code is the error's `@awsQueryError(code: …)` when it has one (IAM's `NoSuchEntityException`
  *     is `NoSuchEntity`), else its shape name.
  */
final class AwsQueryProtocol(service: ServiceInfo) extends ClientProtocol {

  val id: String = ProtocolInfo.AwsQuery.traitId

  private val form = new FormUrlCodec()

  if (service.version.isEmpty)
    throw new IllegalStateException(s"${service.id}: awsQuery needs the service version")

  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest = {
    val params = Vector("Action" -> operation.name, "Version" -> service.version) ++ form.params(
      w => operation.writeInput(w, input)
    )
    val target = HostPrefix(operation, input, endpoint)
    val base   = Option(target.getRawPath).getOrElse("").stripSuffix("/")
    HttpRequest(
      "POST",
      target.resolve(base + "/"),
      Headers("Content-Type" -> form.mediaType),
      FormUrlCodec.encode(params).getBytes(java.nio.charset.StandardCharsets.UTF_8)
    )
  }

  def deserializeResponse[I, O](operation: Operation[I, O], response: HttpResponse): O =
    if (response.status >= 200 && response.status < 300) {
      val result =
        if (response.body.isEmpty) None
        else XmlCodec.parse(response.body).child(s"${operation.name}Result")
      operation.readOutput(XmlCodec.reader(result.getOrElse(AwsQueryProtocol.Empty)))
    } else throw toError(operation, response)

  private def toError[I, O](
      operation: Operation[I, O],
      response: HttpResponse
  ): ServiceException = {
    // A body that isn't XML (a proxy's HTML page) is still an error, reported by its status.
    val root =
      try Some(XmlCodec.parse(response.body))
      catch { case _: SerializationException => None }
    val error = root.flatMap(r => if (r.name == "Error") Some(r) else r.child("Error"))
    val code  = error.flatMap(_.child("Code")).map(_.text.trim).filter(_.nonEmpty)
    ErrorResponses.toError(
      operation,
      response,
      code,
      error.flatMap(_.child("Message")).map(_.text).getOrElse(""),
      lookup = Some(c =>
        AwsQueryProtocol.byQueryCode(operation.errors, c).orElse(operation.errors.find(c))
      ),
      requestId = root.flatMap(_.child("RequestId")).map(_.text.trim)
    )(t => t.read(XmlCodec.errorReader(error.getOrElse(AwsQueryProtocol.Empty))))
  }

}

object AwsQueryProtocol {

  private val Empty  = XmlNode("", Map.empty, Vector.empty, "")
  private val mapper = JsonMapper.builder().build()

  /**
    * The error whose `@awsQueryError` code (`{"code":"NoSuchEntity","httpResponseCode":404}`) is
    * `code`.
    */
  private[runtime] def byQueryCode(errors: TypeRegistry, code: String): Option[ErrorType] =
    errors.all.find(
      _.schema
        .traitValue(Traits.AwsQueryError)
        .exists(v => mapper.readTree(v).path("code").stringValue() == code)
    )

}
