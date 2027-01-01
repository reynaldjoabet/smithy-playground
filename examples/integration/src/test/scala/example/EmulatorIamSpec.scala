package example

import java.net.URLDecoder
import java.nio.charset.StandardCharsets.UTF_8

import example.iam.*

/**
  * The generated IAM client (`awsQuery`) against the emulator.
  */
class EmulatorIamSpec extends EmulatorSuite {

  private lazy val iam = IAMClient(emulatorConfig)

  private val tags = List(Tag(key = "team+=", value = "ünï code"))

  private def withUsers[A](count: Int)(use: (String, List[String]) => A): A = {
    val path      = s"/${uniqueName("spec")}/"
    val userNames = List.fill(count)(uniqueName("user")).sorted
    userNames.foreach { userName =>
      iam.createUser(
        CreateUserRequest(path = Some(path), userName = userName, tags = Some(tags))
      )
    }
    try use(path, userNames)
    finally userNames.foreach(userName => iam.deleteUser(DeleteUserRequest(userName)))
  }

  emulatorTest("the paginator lists every user, and tags come back as sent") {
    withUsers(count = 5) { (path, userNames) =>
      val pages = iam
        .listUsersPaginator(ListUsersRequest(pathPrefix = Some(path), maxItems = Some(2)))
        .toList
      assertEquals(pages.size, 3)
      assertEquals(pages.flatMap(_.users).map(_.userName).sorted, userNames)
      assert(iam.listUserTags(ListUserTagsRequest(userNames.head)).tags == tags)
    }
  }

  emulatorTest("a policy document comes back URL-encoded, as IAM documents it") {
    val policyDocument =
      """{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Action":"sqs:*","Resource":"*"}]}"""
    withUsers(count = 1) { (_, userNames) =>
      val userName = userNames.head
      iam.putUserPolicy(
        PutUserPolicyRequest(
          userName = userName,
          policyName = "queues",
          policyDocument = policyDocument
        )
      )
      try {
        val storedDocument =
          iam.getUserPolicy(GetUserPolicyRequest(userName, policyName = "queues")).policyDocument
        assertEquals(URLDecoder.decode(storedDocument, UTF_8), policyDocument)
      } finally
        iam.deleteUserPolicy(DeleteUserPolicyRequest(userName, policyName = "queues"))
    }
  }

  emulatorTest("modelled errors are found by their @awsQueryError code") {
    withUsers(count = 1) { (_, userNames) =>
      val exception = intercept[EntityAlreadyExistsException](
        iam.createUser(CreateUserRequest(userName = userNames.head))
      )
      assertEquals(exception.smithyMetadata.map(_.code), Some("EntityAlreadyExists"))
      intercept[NoSuchEntityException](
        iam.getUser(GetUserRequest(Some(uniqueName("nobody"))))
      ): Unit
    }
  }

}
