package smithy.scala.runtime

import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*

/**
  * Hooks into each attempt, in the spirit of smithy-java's interceptors. All are optional.
  */
trait Interceptor {

  def modifyBeforeSigning(request: HttpRequest): HttpRequest                            = request
  def modifyBeforeTransmit(request: HttpRequest): HttpRequest                           = request
  def afterAttempt(request: HttpRequest, result: Either[Throwable, HttpResponse]): Unit = ()

}
