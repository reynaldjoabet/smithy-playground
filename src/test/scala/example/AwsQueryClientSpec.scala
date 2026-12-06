package example

import java.net.URLDecoder
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant

import smithy.scala.runtime.*
import smithy.scala.runtime.auth.*
import example.elbv2.*
import example.iam.*

/**
  * The generated IAM and Elastic Load Balancing v2 clients (awsQuery) against a local server: form
  * requests, signed; XML responses as AWS writes them, with lists, nested structures, timestamps
  * and enums; and `<ErrorResponse>` errors, matched by their `@awsQueryError` code.
  */
class AwsQueryClientSpec extends munit.FunSuite {

  private val server = FunFixture[FakeAwsServer](_ => new FakeAwsServer, _.close())

  private def config(s: FakeAwsServer) = ClientConfig(
    region = "us-east-1",
    endpoint = Some(s.endpoint),
    credentials = CredentialsProvider.static(Credentials("AKIDEXAMPLE", "secret")),
    clock = () => Instant.parse("2026-11-29T12:00:00Z"),
    sleep = _ => ()
  )

  private def form(body: String): List[(String, String)] =
    body.split('&').toList.map { p =>
      val i = p.indexOf('=')
      URLDecoder.decode(p.substring(0, i), UTF_8) -> URLDecoder.decode(p.substring(i + 1), UTF_8)
    }

  private val iamNs = """xmlns="https://iam.amazonaws.com/doc/2010-05-08/""""

  server.test("IAM GetUser: a form request, signed; the user read from <GetUserResult>") { s =>
    s.reply(
      200,
      s"""<GetUserResponse $iamNs>
         |  <GetUserResult>
         |    <User>
         |      <Path>/</Path>
         |      <UserName>alice</UserName>
         |      <UserId>AIDAEXAMPLE</UserId>
         |      <Arn>arn:aws:iam::123456789012:user/alice</Arn>
         |      <CreateDate>2024-05-01T10:00:00Z</CreateDate>
         |      <Tags><member><Key>team</Key><Value>payments</Value></member></Tags>
         |    </User>
         |  </GetUserResult>
         |  <ResponseMetadata><RequestId>7a62c49f-347e-4fc4-9331-6e8eEXAMPLE</RequestId></ResponseMetadata>
         |</GetUserResponse>""".stripMargin
    )
    val out =
      IAMClient(config(s)).getUser(GetUserRequest(userName = Some(existingUserNameType("alice"))))

    val req = s.requests.head
    assertEquals((req.method, req.path), ("POST", "/"))
    assertEquals(req.headers.get("content-type"), Some("application/x-www-form-urlencoded"))
    assert(
      req.headers.get("authorization").exists(_.contains("/us-east-1/iam/aws4_request")),
      req.headers
    )
    assertEquals(
      form(req.body),
      List("Action" -> "GetUser", "Version" -> "2010-05-08", "UserName" -> "alice")
    )

    assertEquals(out.user.userName, "alice")
    assertEquals(out.user.createDate, Instant.parse("2024-05-01T10:00:00Z"))
    assertEquals(
      out.user.tags,
      Some(List(example.iam.Tag(tagKeyType("team"), tagValueType("payments"))))
    )
  }

  server.test("IAM: <ErrorResponse> with code NoSuchEntity is a NoSuchEntityException, with its message and request id") {
    s =>
      s.reply(
        404,
        s"""<ErrorResponse $iamNs>
         |  <Error><Type>Sender</Type><Code>NoSuchEntity</Code><Message>The user with name bob cannot be found.</Message></Error>
         |  <RequestId>req-404</RequestId>
         |</ErrorResponse>""".stripMargin
      )
      val e = intercept[NoSuchEntityException](
        IAMClient(config(s)).getUser(GetUserRequest(userName = Some(existingUserNameType("bob"))))
      )
      assertEquals(e.message, Some(noSuchEntityMessage("The user with name bob cannot be found.")))
      assertEquals(
        e.smithyMetadata.map(m => (m.code, m.statusCode, m.requestId)),
        Some(("NoSuchEntity", 404, Some("req-404")))
      )
  }

  server.test("IAM ListUsers: the paginator follows Marker while IsTruncated") { s =>
    def page(users: Seq[String], marker: Option[String]) =
      s"""<ListUsersResponse $iamNs><ListUsersResult>
         |  <Users>${users
          .map(u =>
            s"<member><Path>/</Path><UserName>$u</UserName><UserId>id-$u</UserId><Arn>arn:$u</Arn><CreateDate>2024-05-01T10:00:00Z</CreateDate></member>"
          )
          .mkString}</Users>
         |  <IsTruncated>${marker.isDefined}</IsTruncated>${marker.fold("")(m =>
          s"<Marker>$m</Marker>"
        )}
         |</ListUsersResult></ListUsersResponse>""".stripMargin
    s.reply(200, page(Seq("alice", "bob"), Some("m1")))
    s.reply(200, page(Seq("carol"), None))

    val names = IAMClient(config(s))
      .listUsersPaginator(ListUsersRequest(maxItems = Some(maxItemsType(2))))
      .flatMap(_.users.map(_.userName))
      .toList
    assertEquals(names, List("alice", "bob", "carol"))
    assertEquals(form(s.requests(1).body).toMap.get("Marker"), Some("m1"))
    assertEquals(form(s.requests(0).body).toMap.get("MaxItems"), Some("2"))
  }

  server.test(
    "ELBv2 DescribeLoadBalancers: a list in the form; nested lists, enums and timestamps in the XML"
  ) { s =>
    s.reply(
      200,
      """<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        |  <DescribeLoadBalancersResult>
        |    <LoadBalancers>
        |      <member>
        |        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:123456789012:loadbalancer/app/web/50dc6c495c0c9188</LoadBalancerArn>
        |        <LoadBalancerName>web</LoadBalancerName>
        |        <DNSName>web-1234.us-east-1.elb.amazonaws.com</DNSName>
        |        <Scheme>internet-facing</Scheme>
        |        <Type>application</Type>
        |        <CreatedTime>2024-05-01T10:00:00.123Z</CreatedTime>
        |        <State><Code>active</Code></State>
        |        <AvailabilityZones>
        |          <member><ZoneName>us-east-1a</ZoneName><SubnetId>subnet-1</SubnetId></member>
        |          <member><ZoneName>us-east-1b</ZoneName><SubnetId>subnet-2</SubnetId></member>
        |        </AvailabilityZones>
        |      </member>
        |    </LoadBalancers>
        |  </DescribeLoadBalancersResult>
        |  <ResponseMetadata><RequestId>req-1</RequestId></ResponseMetadata>
        |</DescribeLoadBalancersResponse>""".stripMargin
    )
    val out = ElasticLoadBalancingv2Client(config(s)).describeLoadBalancers(
      DescribeLoadBalancersInput(names =
        Some(List(LoadBalancerName("web"), LoadBalancerName("api")))
      )
    )

    val req = s.requests.head
    assert(
      req.headers
        .get("authorization")
        .exists(_.contains("/us-east-1/elasticloadbalancing/aws4_request")),
      req.headers
    )
    assertEquals(
      form(req.body),
      List(
        "Action"         -> "DescribeLoadBalancers",
        "Version"        -> "2015-12-01",
        "Names.member.1" -> "web",
        "Names.member.2" -> "api"
      )
    )

    val lb = out.loadBalancers.get.head
    assertEquals(lb.loadBalancerName, Some(LoadBalancerName("web")))
    assertEquals(lb.dnsName, Some(DNSName("web-1234.us-east-1.elb.amazonaws.com")))
    assertEquals(lb.scheme, Some(LoadBalancerSchemeEnum.INTERNET_FACING))
    assertEquals(lb.`type`, Some(LoadBalancerTypeEnum.APPLICATION))
    assertEquals(lb.createdTime, Some(CreatedTime(Instant.parse("2024-05-01T10:00:00.123Z"))))
    assertEquals(lb.state.flatMap(_.code), Some(LoadBalancerStateEnum.ACTIVE))
    assertEquals(lb.availabilityZones.get.flatMap(_.subnetId), List("subnet-1", "subnet-2"))
  }

  server.test("ELBv2: code LoadBalancerNotFound is a LoadBalancerNotFoundException") { s =>
    s.reply(
      400,
      """<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        |  <Error><Type>Sender</Type><Code>LoadBalancerNotFound</Code><Message>One or more load balancers not found</Message></Error>
        |  <RequestId>req-2</RequestId>
        |</ErrorResponse>""".stripMargin
    )
    val e = intercept[LoadBalancerNotFoundException](
      ElasticLoadBalancingv2Client(config(s)).describeLoadBalancers(
        DescribeLoadBalancersInput(names = Some(List(LoadBalancerName("nope"))))
      )
    )
    assertEquals(e.message, Some(ErrorDescription("One or more load balancers not found")))
  }

  // ------------------------------------------------------------------------------------------ recorded exchanges

  // The bodies below are exchanges with the AWS Emulator recorded in docs/aws-emulator/iam.md and
  // elastic-load-balancing-v2.md, copied as they are: a namespace repeated on nested elements, microsecond timestamps,
  // an &apos; entity, an empty list element.

  server.test(
    "recorded IAM CreateUser: the same form the AWS CLI sent, and the emulator's response read"
  ) { s =>
    s.reply(
      200,
      """<CreateUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        |  <CreateUserResult>
        |    <User xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        |      <Path>/</Path>
        |      <UserName>docs-demo-user</UserName>
        |      <UserId>AIDABGXEQES5NRCCJJWAN</UserId>
        |      <Arn>arn:aws:iam::000000000000:user/docs-demo-user</Arn>
        |      <CreateDate>2026-11-26T18:30:05.49Z</CreateDate>
        |      <Tags>
        |        <member>
        |          <Key>team</Key>
        |          <Value>docs</Value>
        |        </member>
        |      </Tags>
        |    </User>
        |  </CreateUserResult>
        |  <ResponseMetadata>
        |    <RequestId>ae14c80b-631e-43a3-9629-db98e193ce4c</RequestId>
        |  </ResponseMetadata>
        |</CreateUserResponse>""".stripMargin
    )
    val out = IAMClient(config(s)).createUser(
      CreateUserRequest(
        userName = userNameType("docs-demo-user"),
        tags = Some(List(example.iam.Tag(tagKeyType("team"), tagValueType("docs"))))
      )
    )
    assertEquals(
      form(s.requests.head.body),
      List(
        "Action"              -> "CreateUser",
        "Version"             -> "2010-05-08",
        "UserName"            -> "docs-demo-user",
        "Tags.member.1.Key"   -> "team",
        "Tags.member.1.Value" -> "docs"
      )
    )
    val user = out.user.get
    assertEquals(user.arn, "arn:aws:iam::000000000000:user/docs-demo-user")
    assertEquals(user.createDate, Instant.parse("2026-11-26T18:30:05.490Z"))
    assertEquals(user.tags, Some(List(example.iam.Tag(tagKeyType("team"), tagValueType("docs")))))
  }

  server.test("recorded IAM DeleteUser 409: DeleteConflict is a DeleteConflictException") { s =>
    s.reply(
      409,
      """<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        |  <Error>
        |    <Type>Sender</Type>
        |    <Code>DeleteConflict</Code>
        |    <Message>Cannot delete entity, must detach all policies first.</Message>
        |  </Error>
        |  <RequestId>e633372b-a70f-4010-8d50-2b4aa660deac</RequestId>
        |</ErrorResponse>""".stripMargin,
      "x-amzn-requestid" -> "e633372b-a70f-4010-8d50-2b4aa660deac"
    )
    val e = intercept[DeleteConflictException](
      IAMClient(config(s)).deleteUser(DeleteUserRequest(existingUserNameType("docs-demo-user")))
    )
    assertEquals(
      e.message,
      Some(deleteConflictMessage("Cannot delete entity, must detach all policies first."))
    )
    assertEquals(e.smithyMetadata.map(_.statusCode), Some(409))
  }

  server.test("recorded ELBv2 DescribeLoadBalancers: the emulator's load balancer read in full") {
    s =>
      val arn =
        "arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/a3fa9733f0c6283b"
      s.reply(
        200,
        s"""<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
         |  <DescribeLoadBalancersResult>
         |    <LoadBalancers>
         |      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
         |        <LoadBalancerArn>$arn</LoadBalancerArn>
         |        <DNSName>127.0.0.1:34101</DNSName>
         |        <CanonicalHostedZoneId>Z35SXDOTRQ7X7K</CanonicalHostedZoneId>
         |        <CreatedTime>2026-11-26T18:33:21.918857Z</CreatedTime>
         |        <LoadBalancerName>docs-demo-alb</LoadBalancerName>
         |        <Scheme>internet-facing</Scheme>
         |        <VpcId>vpc-00000000000000001</VpcId>
         |        <State>
         |          <Code>active</Code>
         |        </State>
         |        <Type>application</Type>
         |        <AvailabilityZones>
         |          <member>
         |            <ZoneName>us-east-1a</ZoneName>
         |            <SubnetId>subnet-00000000000000007</SubnetId>
         |            <LoadBalancerAddresses></LoadBalancerAddresses>
         |          </member>
         |          <member>
         |            <ZoneName>us-east-1b</ZoneName>
         |            <SubnetId>subnet-00000000000000009</SubnetId>
         |            <LoadBalancerAddresses></LoadBalancerAddresses>
         |          </member>
         |        </AvailabilityZones>
         |        <SecurityGroups>
         |          <member>sg-00000000000000013</member>
         |        </SecurityGroups>
         |        <IpAddressType>ipv4</IpAddressType>
         |        <EnablePrefixForIpv6SourceNat>off</EnablePrefixForIpv6SourceNat>
         |      </member>
         |    </LoadBalancers>
         |  </DescribeLoadBalancersResult>
         |  <ResponseMetadata>
         |    <RequestId>3f5c0069-fc62-4a85-a84d-970a5749d07d</RequestId>
         |  </ResponseMetadata>
         |</DescribeLoadBalancersResponse>""".stripMargin
      )
      val out = ElasticLoadBalancingv2Client(config(s)).describeLoadBalancers(
        DescribeLoadBalancersInput(loadBalancerArns = Some(List(LoadBalancerArn(arn))))
      )
      assertEquals(form(s.requests.head.body).last, "LoadBalancerArns.member.1" -> arn)

      val lb = out.loadBalancers.get.head
      assertEquals(lb.createdTime, Some(CreatedTime(Instant.parse("2026-11-26T18:33:21.918857Z"))))
      assertEquals(lb.vpcId, Some(VpcId("vpc-00000000000000001")))
      assertEquals(lb.securityGroups, Some(List(SecurityGroupId("sg-00000000000000013"))))
      assertEquals(lb.ipAddressType, Some(IpAddressType.IPV4))
      assertEquals(lb.enablePrefixForIpv6SourceNat, Some(EnablePrefixForIpv6SourceNatEnum.OFF))
      assertEquals(
        lb.availabilityZones.get.map(z => (z.zoneName, z.loadBalancerAddresses)),
        List(
          (Some(ZoneName("us-east-1a")), Some(Nil)),
          (Some(ZoneName("us-east-1b")), Some(Nil))
        )
      )
  }

  server.test(
    "recorded ELBv2 DeleteTargetGroup 400: ResourceInUse, with an &apos; entity in the message"
  ) { s =>
    s.reply(
      400,
      """<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        |  <Error>
        |    <Type>Sender</Type>
        |    <Code>ResourceInUse</Code>
        |    <Message>Target group &apos;arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/ce012da1bf2575f3&apos; is currently in use by a listener or a rule</Message>
        |  </Error>
        |  <RequestId>5f017b16-39b3-4f1e-96f8-277f477a60a2</RequestId>
        |</ErrorResponse>""".stripMargin
    )
    val e = intercept[example.elbv2.ResourceInUseException](
      ElasticLoadBalancingv2Client(config(s)).deleteTargetGroup(
        DeleteTargetGroupInput(Some(TargetGroupArn("arn:tg")))
      )
    )
    assert(e.message.exists(_.startsWith("Target group 'arn:aws:elasticloadbalancing")), e.message)
    assertEquals(
      e.smithyMetadata.flatMap(_.requestId),
      Some("5f017b16-39b3-4f1e-96f8-277f477a60a2")
    )
  }

}
