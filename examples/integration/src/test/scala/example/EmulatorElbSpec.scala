package example

import example.elbv2.*

/**
  * The generated Elastic Load Balancing v2 client (`awsQuery`) against the emulator.
  */
class EmulatorElbSpec extends EmulatorSuite {

  emulatorTest("a target group is created, found and deleted") {
    val elb             = ElasticLoadBalancingv2Client(emulatorConfig)
    val targetGroupName = uniqueName("spec")

    def describe(): Option[List[TargetGroup]] = elb
      .describeTargetGroups(DescribeTargetGroupsInput(names = Some(List(targetGroupName))))
      .targetGroups

    val createdTargetGroups = elb
      .createTargetGroup(
        CreateTargetGroupInput(
          name = Some(targetGroupName),
          targetType = Some(TargetTypeEnum.LAMBDA)
        )
      )
      .targetGroups
    try
      assertEquals(
        describe().map(_.map(_.targetGroupArn)),
        createdTargetGroups.map(_.map(_.targetGroupArn))
      )
    finally
      createdTargetGroups.getOrElse(Nil).foreach { targetGroup =>
        elb.deleteTargetGroup(DeleteTargetGroupInput(targetGroup.targetGroupArn))
      }
    intercept[TargetGroupNotFoundException](describe()): Unit
  }

}
