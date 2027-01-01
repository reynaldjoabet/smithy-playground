package example

import smithy.scala.runtime.auth.CredentialsProvider
import example.cognitoidp.*

/**
  * The generated Cognito client (`awsJson1_1`) against the emulator.
  */
class EmulatorCognitoSpec extends EmulatorSuite {

  emulatorTest("a user signs in without AWS credentials") {
    val cognito    = CognitoIdentityProviderClient(emulatorConfig)
    val userPoolId = cognito
      .createUserPool(CreateUserPoolRequest(poolName = uniqueName("spec")))
      .userPool
      .flatMap(_.id)
      .get
    try {
      val clientId = cognito
        .createUserPoolClient(
          CreateUserPoolClientRequest(
            userPoolId = userPoolId,
            clientName = "app",
            explicitAuthFlows = Some(
              List(
                ExplicitAuthFlowsType.ALLOW_USER_PASSWORD_AUTH,
                ExplicitAuthFlowsType.ALLOW_REFRESH_TOKEN_AUTH
              )
            )
          )
        )
        .userPoolClient
        .flatMap(_.clientId)
        .get
      val password = s"Aa1!${uniqueName("password")}"
      val _        = cognito.adminCreateUser(
        AdminCreateUserRequest(
          userPoolId = userPoolId,
          username = "ada",
          messageAction = Some(MessageActionType.SUPPRESS)
        )
      )
      val _ = cognito.adminSetUserPassword(
        AdminSetUserPasswordRequest(
          userPoolId = userPoolId,
          username = "ada",
          password = password,
          permanent = Some(true)
        )
      )

      // InitiateAuth isn't signed: a browser or a phone has no AWS keys.
      val anonymousCognito = CognitoIdentityProviderClient(
        emulatorConfig.copy(credentials = CredentialsProvider.fromEnvironment(Map.empty))
      )
      def signIn(attemptedPassword: String): InitiateAuthResponse = anonymousCognito.initiateAuth(
        InitiateAuthRequest(
          authFlow = AuthFlowType.USER_PASSWORD_AUTH,
          authParameters = Some(Map("USERNAME" -> "ada", "PASSWORD" -> attemptedPassword)),
          clientId = clientId
        )
      )
      assert(signIn(password).authenticationResult.flatMap(_.idToken).isDefined)
      intercept[NotAuthorizedException](signIn("wrong")): Unit
    } finally cognito.deleteUserPool(DeleteUserPoolRequest(userPoolId))
  }

}
