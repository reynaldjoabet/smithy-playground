# Amazon Bedrock

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Bedrock`
- **sigv4 signing name:** `bedrock`
- **Endpoint prefix:** `bedrock`
- **ARN namespace:** `bedrock`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `bedrock`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListFoundationModels`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:bedrock" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/foundation-models'
```

## End-to-end walkthrough

Find a model, read its details, call it through Bedrock Runtime's `Converse`, then create and delete a guardrail. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. ListFoundationModels

Filtered to text models from one provider.

**Request**

```http
GET /foundation-models?byProvider=Amazon&byOutputModality=TEXT HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1c317687-d11a-4836-8ec1-79922bc905c0
content-length: 8336
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "modelSummaries": [
    {
      "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/amazon.nova-2-5-sonic",
      "modelId": "amazon.nova-2-5-sonic",
      "modelName": "Nova 2.5 Sonic",
      "providerName": "Amazon",
      "inputModalities": [
        "SPEECH",
        "TEXT"
      ],
      "outputModalities": [
        "SPEECH",
        "TEXT"
      ],
      "responseStreamingSupported": true,
      "customizationsSupported": [],
      "inferenceTypesSupported": [
        "ON_DEMAND"
      ],
      "modelLifecycle": {
        "status": "ACTIVE",
        "startOfLifeTime": "2026-03-10T00:00:00Z"
      },
      "modelFamily": "Nova 2",
      "inferenceAPIsSupported": {
        "asyncInvoke": false,
        "converse": {
          "streaming": true,
          "sync": false
        },
        "invokeModel": {
          "bidirectionalStreaming": true,
          "responseStreaming": true,
          "sync": false
        },
        "openAiChatCompletions": false,
        "openAiResponses": false
      },
      "featuresSupported": {
        "batchInference": {
          "crossRegion": false,
          "inRegion": false
        },
        "countTokens": false,
        "intelligentPromptRouting": false,
        "latencyOptimization": false,
        "promptCaching": true,
        "promptOptimization": false,
        "provisionedThroughput": false
      },
      "guardrailsSupported": false,
      "explicitPromptCaching": {
        "isSupported": true
      },
      "intelligentPromptRouting": {
        "isSupported": false
      },
      "latencyOptimizationSupported": false,
      "batchSupported": {
… (435 more lines)
```

### 2. GetFoundationModel

**Request**

```http
GET /foundation-models/amazon.nova-micro-v1%3A0 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 8dc13cde-e5c0-4628-bd11-f60ac069c008
content-length: 1381
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "modelDetails": {
    "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/amazon.nova-micro-v1:0",
    "modelId": "amazon.nova-micro-v1:0",
    "modelName": "Nova Micro",
    "providerName": "Amazon",
    "inputModalities": [
      "TEXT"
    ],
    "outputModalities": [
      "TEXT"
    ],
    "responseStreamingSupported": true,
    "customizationsSupported": [
      "FINE_TUNING",
      "DISTILLATION"
    ],
    "inferenceTypesSupported": [
      "ON_DEMAND"
    ],
    "modelLifecycle": {
      "status": "ACTIVE",
      "startOfLifeTime": "2024-12-03T00:00:00Z"
    },
    "modelFamily": "Nova",
    "inferenceAPIsSupported": {
      "asyncInvoke": false,
      "converse": {
        "streaming": true,
        "sync": true
      },
      "invokeModel": {
        "bidirectionalStreaming": false,
        "responseStreaming": true,
        "sync": true
      },
      "openAiChatCompletions": false,
      "openAiResponses": false
    },
    "featuresSupported": {
      "batchInference": {
        "crossRegion": true,
        "inRegion": false
      },
      "countTokens": false,
      "intelligentPromptRouting": true,
      "latencyOptimization": true,
      "promptCaching": true,
      "promptOptimization": true,
      "provisionedThroughput": false
    },
    "guardrailsSupported": true,
    "explicitPromptCaching": {
      "isSupported": true
    },
    "intelligentPromptRouting": {
      "isSupported": true
    },
    "latencyOptimizationSupported": true,
    "batchSupported": {
… (15 more lines)
```

### 3. Amazon Bedrock Runtime: Converse

The model-independent chat API. Newer models are called through a cross-region inference profile (`us.` before the model id), not on demand by the model id itself. The emulator runs no model: it answers with a fixed message and plausible token counts.

**Request**

```http
POST /model/us.amazon.nova-micro-v1%3A0/converse HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "Say hello in one word."
        }
      ]
    }
  ],
  "inferenceConfig": {
    "maxTokens": 20,
    "temperature": 0.0
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 78dcb1a6-195c-41fe-8ae3-dd6e3c8e6be3
content-length: 238
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "metrics": {
    "latencyMs": 1
  },
  "output": {
    "message": {
      "role": "assistant",
      "content": [
        {
          "text": "No language model runs in this emulator."
        }
      ]
    }
  },
  "stopReason": "end_turn",
  "usage": {
    "inputTokens": 6,
    "outputTokens": 8,
    "totalTokens": 14,
    "serverToolUsage": {}
  }
}
```

### 4. CreateGuardrail

Filters harmful content in prompts and answers.

**Request**

```http
POST /guardrails HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 238
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo",
  "blockedInputMessaging": "Sorry, I can't help with that.",
  "blockedOutputsMessaging": "Sorry, I can't answer that.",
  "contentPolicyConfig": {
    "filtersConfig": [
      {
        "type": "HATE",
        "inputStrength": "HIGH",
        "outputStrength": "HIGH"
      }
    ]
  }
}
```

**Response**

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: 9735364f-64ea-4c4d-9f44-c9204f12d29c
content-length: 166
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "guardrailId": "0000013ad5ax",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000013ad5ax",
  "version": "DRAFT",
  "createdAt": "2026-12-16T09:56:37.198Z"
}
```

### 5. GetGuardrail

**Request**

```http
GET /guardrails/0000013ad5ax HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 92fa9cf3-5078-4869-8ff0-f76c4da1d5dc
content-length: 524
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "name": "docs-demo",
  "guardrailId": "0000013ad5ax",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000013ad5ax",
  "version": "DRAFT",
  "status": "READY",
  "contentPolicy": {
    "filters": [
      {
        "type": "HATE",
        "inputStrength": "HIGH",
        "outputStrength": "HIGH"
      }
    ],
    "tier": {
      "tierName": "CLASSIC"
    }
  },
  "createdAt": "2026-12-16T09:56:37.198Z",
  "updatedAt": "2026-12-16T09:56:37.198Z",
  "statusReasons": [],
  "failureRecommendations": [],
  "blockedInputMessaging": "Sorry, I can't help with that.",
  "blockedOutputsMessaging": "Sorry, I can't answer that."
}
```

### 6. DeleteGuardrail

**Request**

```http
DELETE /guardrails/0000013ad5ax HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: a027685b-898c-43a5-bb4e-1c90d4dcab4d
content-length: 2
date: Wed, 16 Dec 2026 09:56:37 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 133 operations, 21 accepted the placeholder call, 22 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### ArchiveProject

Archives a project.

```http
POST /projects/example/archive HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 115
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ArchiveProject is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### BatchDeleteAdvancedPromptOptimizationJob

Deletes one or more advanced prompt optimization jobs.

```http
POST /advanced-prompt-optimization-job/batch-delete HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c63122d0-e2f5-4f04-9a48-1dc307a017b8
content-length: 417
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'jobIdentifiers' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 1011, Member must have length greater than or equal to 0, Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:advanced-prompt-optimization-job/)?[a-z0-9]{12})]"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### BatchDeleteEvaluationJob

Deletes a batch of evaluation jobs.

```http
POST /evaluation-jobs/batch-delete HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a028775b-037a-4ce2-b465-427e8ad293f8
content-length: 408
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value '[example]' at 'jobIdentifiers' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 1011, Member must have length greater than or equal to 0, Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:evaluation-job/[a-z0-9]{12})]"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CancelAutomatedReasoningPolicyBuildWorkflow

Cancels a running Automated Reasoning policy build workflow.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/cancel HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1a2fe89f-69a8-4912-82cc-a2c4aeb4e463
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAdvancedPromptOptimizationJob

Creates an advanced prompt optimization job.

```http
POST /advanced-prompt-optimization-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "inputConfig": {
    "s3Uri": "example"
  },
  "outputConfig": {
    "s3Uri": "example"
  },
  "modelConfigurations": [
    {
      "modelId": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: efbc8e10-c738-4bb1-9e16-4c64da9ddc69
content-length: 1079
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'inputConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?; Value at 'outputConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/; Value at 'modelConfigurations.1.member.modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: (([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|))|(arn:aws(|-us-gov|-cn|-iso|-iso-b|-iso-f):bedrock:[a-z0-9-]{1,20}:[0-9]{12}:application-inference-profile/[a-zA-Z0-9-:.]+)|(arn:aws(|-us-gov|-cn|-iso|-iso-b|-iso-f):bedrock:[a-z0-9-]{1,20}:([0-9]{12})?:inference-profile/[a-zA-Z0-9-:.]+)|(arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63})))"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAutomatedReasoningPolicy

Creates an Automated Reasoning policy for Amazon Bedrock Guardrails.

```http
POST /automated-reasoning-policies HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 059b9aed-96f2-48dc-8bba-ba733707de96
content-length: 353
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "policyArn": "arn:aws:bedrock:us-east-1:000000000000:automated-reasoning-policy/0000013tdijx",
  "version": "DRAFT",
  "name": "example",
  "definitionHash": "f16ba1ceca36e1d21adce559481add6a4998b79ae203d933fd0206a28d5c2896513dd62f57b293cba282441269a72063b1d9da02fcf2b421e9bf8495ff8c87af",
  "createdAt": "2026-12-16T09:56:37.23Z",
  "updatedAt": "2026-12-16T09:56:37.23Z"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateAutomatedReasoningPolicyTestCase

Creates a test for an Automated Reasoning policy.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "guardContent": "example",
  "expectedAggregatedFindingsResult": "VALID"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c2fec701-6645-40ba-b8fb-469f73e21cfb
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAutomatedReasoningPolicyVersion

Creates a new version of an existing Automated Reasoning policy.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/versions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "lastUpdatedDefinitionHash": "examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 6987f19f-73d3-4a1a-89d0-43f14420f4b8
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateCustomModel

Creates a new custom model in Amazon Bedrock.

```http
POST /custom-models/create-custom-model HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 13b8756e-462b-4a3b-b2e0-b7af3ae72fca
content-length: 140
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "either modelSourceConfig or customModelDataSource must be specified to name the model artifacts"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateCustomModelDeployment

Deploys a custom model for on-demand inference in Amazon Bedrock.

```http
POST /model-customization/custom-model-deployments HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelDeploymentName": "example",
  "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a6ede8c7-a0ee-401f-bb38-f504df4ef737
content-length: 378
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:[a-z0-9-]{1,20}:[0-9]{12}:custom-model/(imported|[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})/[a-z0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateEvaluationJob

Creates an evaluation job.

```http
POST /evaluation-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 349
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "evaluationConfig": {
    "automated": {
      "datasetMetricConfigs": [
        {
          "taskType": "Summarization",
          "dataset": {
            "name": "example"
          },
          "metricNames": [
            "example"
          ]
        }
      ]
    }
  },
  "inferenceConfig": {
    "models": [
      {
        "bedrockModel": {
          "modelIdentifier": "example"
        }
      }
    ]
  },
  "outputDataConfig": {
    "s3Uri": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 836d136d-5c7c-4146-b749-60cc77a011dc
content-length: 1223
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value at 'inferenceConfig.models.1.member.bedrockModel.modelIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:((:foundation-model/[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63}))|([0-9]{12}:provisioned-model/[a-z0-9]{12})|([0-9]{12}:imported-model/[a-z0-9]{12})|([0-9]{12}:application-inference-profile/[a-z0-9]{12})|([0-9]{12}:inference-profile/(([a-z-]{2,8}.)[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63})))|([0-9]{12}:(default-prompt-router|prompt-router)/[a-zA-Z0-9-:.]+)))|(([a-z]{2,4}[.]{1})([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63})))|([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.:]?[a-z0-9-]{1,63}))|arn:aws(-[^:]+)?:sagemaker:[a-z0-9-]{1,20}:[0-9]{12}:endpoint/[a-z0-9-]{1,63}; Value at 'outputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateFoundationModelAgreement

Request a model access agreement for the specified model.

```http
POST /create-foundation-model-agreement HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "offerToken": "example",
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 89de4041-7def-47e0-b56b-32154ba7fdba
content-length: 288
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateGuardrail

Creates a guardrail to block topics and to implement safeguards for your generative AI applications.

```http
POST /guardrails HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "blockedInputMessaging": "example",
  "blockedOutputsMessaging": "example"
}
```

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: 4901991e-e577-401d-ab16-bb31e161b6a9
content-length: 166
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "guardrailId": "00000246z7lr",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/00000246z7lr",
  "version": "DRAFT",
  "createdAt": "2026-12-16T09:56:37.253Z"
}
```

Accepted: the emulator answered `202 Accepted` even with placeholder values.

### CreateGuardrailVersion

Creates a version of the guardrail.

```http
POST /guardrails/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 57238c38-f257-451a-81e7-09775665892d
content-length: 81
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateInferenceProfile

Creates an application inference profile to track metrics and costs when invoking a model.

```http
POST /inference-profiles HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "inferenceProfileName": "example",
  "modelSource": {
    "copyFrom": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5483cec6-415f-4273-935e-6a5d1acfc474
content-length: 310
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelSource.copyFrom' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:(|[0-9a-z-]{0,20}):(|[0-9]{12}):(inference-profile|foundation-model)/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateMarketplaceModelEndpoint

Creates an endpoint for a model from Amazon Bedrock Marketplace.

```http
POST /marketplace-model/endpoints HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelSourceIdentifier": "example",
  "endpointConfig": {
    "sageMaker": {
      "initialInstanceCount": 1,
      "instanceType": "example",
      "executionRole": "example"
    }
  },
  "endpointName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5fbffa1e-13dc-4ffe-adc5-e63c373b85e6
content-length: 420
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'modelSourceIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: .*arn:aws:sagemaker:.*:hub-content/SageMakerPublicHub/Model/.*; Value at 'endpointConfig.sageMaker.executionRole' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelCopyJob

Copies a model to another region so that it can be used there.

```http
POST /model-copy-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "sourceModelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "targetModelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1a463afb-0917-46e7-9cf0-6fd507d8748f
content-length: 445
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'sourceModelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:(([0-9]{12}:custom-model/((imported)|([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}))(([:][a-z0-9-]{1,63}){0,2})?/[a-z0-9]{12})|(:foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}))"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelCustomizationJob

Creates a fine-tuning job to customize a base model.

```http
POST /model-customization-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 211
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "customModelName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "baseModelIdentifier": "example",
  "trainingDataConfig": {},
  "outputDataConfig": {
    "s3Uri": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e4773e28-f36b-413e-9b2a-1de3b4447fc2
content-length: 419
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value at 'outputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelImportJob

Creates a model import job to import model that you have customized in other environments, such as Amazon SageMaker.

```http
POST /model-import-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "importedModelName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "modelDataSource": {
    "s3DataSource": {
      "s3Uri": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 50322033-a1d1-4d58-92f2-bb7b5474207f
content-length: 431
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value at 'modelDataSource.s3DataSource.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateModelInvocationJob

Creates a batch inference job to invoke a model on multiple prompts.

```http
POST /model-invocation-job HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "jobName": "example",
  "roleArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "modelId": "example",
  "inputDataConfig": {
    "s3InputDataConfig": {
      "s3Uri": "example"
    }
  },
  "outputDataConfig": {
    "s3OutputDataConfig": {
      "s3Uri": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0c0f3abd-2c22-4169-9832-5c3ad33a1b06
content-length: 660
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+; Value at 'inputDataConfig.s3InputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?; Value at 'outputDataConfig.s3OutputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][-.a-z0-9]{1,61}[a-z0-9](?:/[-!_*'().a-z0-9A-Z]+(?:/[-!_*'().a-z0-9A-Z]+)*)?/?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateProject

Creates a project: a workload boundary within the account that inference requests can be associated with.

```http
POST /projects HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 114
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateProject is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreatePromptRouter

Creates a prompt router that manages the routing of requests between multiple foundation models based on the routing criteria.

```http
POST /prompt-routers HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 247
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "promptRouterName": "example",
  "models": [
    {
      "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
    }
  ],
  "routingCriteria": {
    "responseQualityDifference": 1
  },
  "fallbackModel": {
    "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 94820b2e-0e50-4a12-9c16-a23603b1564c
content-length: 889
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'models.1.member.modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: .*(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})|(^arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:(|[0-9a-z-]{0,20}):(|[0-9]{12}):(inference-profile|application-inference-profile)/[a-zA-Z0-9-:.]+); Value at 'fallbackModel.modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: .*(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})|(^arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:(|[0-9a-z-]{0,20}):(|[0-9]{12}):(inference-profile|application-inference-profile)/[a-zA-Z0-9-:.]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateProvisionedModelThroughput

Creates dedicated throughput for a base or custom model with the model units and for the duration that you specify.

```http
POST /provisioned-model-throughput HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelUnits": 1,
  "provisionedModelName": "example",
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4b40f0ff-1c60-42b5-ab03-975cfd99efa8
content-length: 86
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAccountDataRetentionStorage

Deletes your account's retention storage configuration for a model provider.

```http
DELETE /v1/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 134
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteAccountDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteAutomatedReasoningPolicy

Deletes an Automated Reasoning policy or policy version.

```http
DELETE /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d4f352c2-5785-49ee-8a6a-88aadf78bfc0
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAutomatedReasoningPolicyBuildWorkflow

Deletes an Automated Reasoning policy build workflow and its associated artifacts.

```http
DELETE /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example?updatedAt=2026-01-01T00%3A00%3A00Z HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 533e39b7-c6dd-4b46-a3ba-f8f576944ef4
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAutomatedReasoningPolicyTestCase

Deletes an Automated Reasoning policy test.

```http
DELETE /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example?updatedAt=2026-01-01T00%3A00%3A00Z HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 2e40d6b8-651a-4c56-a021-5a18f604f380
content-length: 457
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'testCaseId' failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9A-Z]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteCustomModel

Deletes a custom model that you created earlier.

```http
DELETE /custom-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5fceec25-f18b-4ed9-9305-3a2cdb97110e
content-length: 86
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteCustomModelDeployment

Deletes a custom model deployment.

```http
DELETE /model-customization/custom-model-deployments/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: f19d1c27-26c4-4e56-a541-ca66f1377959
content-length: 128
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteCustomModelDeployment is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteEnforcedGuardrailConfiguration

Deletes the account-level enforced guardrail configuration.

```http
DELETE /enforcedGuardrailsConfiguration/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e132a3cc-04a6-49e1-bed3-415631469311
content-length: 128
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No default guardrail configuration found for the specified config identifier."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFoundationModelAgreement

Delete the model access agreement for the specified model.

```http
POST /delete-foundation-model-agreement HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 60538641-c335-403c-a9c7-1dbfe354ea63
content-length: 288
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteGuardrail

Deletes a guardrail.

```http
DELETE /guardrails/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: fc30f1e0-f0de-4a4e-952a-c64048d09775
content-length: 81
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deleteguardrail) for a successful call.

### DeleteImportedModel

Deletes a custom model that you imported earlier.

```http
DELETE /imported-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: a4ee1a22-56b8-4a47-87c4-7c8a99ea2fa4
content-length: 120
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteImportedModel is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteInferenceProfile

Deletes an application inference profile.

```http
DELETE /inference-profiles/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f7d3eb1f-cd1f-4f77-bda5-7f5f8cee09ac
content-length: 79
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Inference profile not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteMarketplaceModelEndpoint

Deletes an endpoint for a model from Amazon Bedrock Marketplace.

```http
DELETE /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 15a34999-625c-47f4-817b-2ded63aa07fc
content-length: 131
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteMarketplaceModelEndpoint is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteModelInvocationLoggingConfiguration

Delete the invocation logging.

```http
DELETE /logging/modelinvocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: c796b433-f54d-4ee2-9711-8e5bec4f5d92
content-length: 2
date: Wed, 16 Dec 2026 09:56:37 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteOrganizationDataRetentionStorage

Deletes the organization's retention storage configuration for a model provider.

```http
DELETE /v1/data_retention/organization-storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 139
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteOrganizationDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteProjectDataRetentionStorage

Deletes a project's retention storage configuration for a model provider.

```http
DELETE /v1/projects/example/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 134
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteProjectDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeletePromptRouter

Deletes a specified prompt router.

```http
DELETE /prompt-routers/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: eb19cbdb-62a0-4cb2-bda4-5b1bd875870e
content-length: 327
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'promptRouterArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:(default-)?prompt-router/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteProvisionedModelThroughput

Deletes a Provisioned Throughput.

```http
DELETE /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ad3addb1-badc-4a32-94a6-3864f74e42d8
content-length: 114
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Provisioned model with the provided name example was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResourcePolicy

Deletes a previously created Bedrock resource policy.

```http
DELETE /resource-policy/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 8b95eb70-e130-4092-8d43-dc4b262a6a2d
content-length: 180
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified resource Amazon Resource Name (ARN) was not found. Check the Amazon Resource Name (ARN) and try your request again."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterMarketplaceModelEndpoint

Deregisters an endpoint for a model from Amazon Bedrock Marketplace.

```http
DELETE /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/registration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 15bf8738-576e-42d0-a086-cfcc2246ad08
content-length: 78
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Bedrock Resource not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExportAutomatedReasoningPolicyVersion

Exports the policy definition for an Automated Reasoning policy version.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/export HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ddb4e5a6-6225-4b79-9285-56efe9a33883
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAccountDataRetention

Returns the account-wide data retention mode for Amazon Bedrock.

```http
GET /data-retention HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: af471628-3964-4206-85d2-36ef4088947a
content-length: 18
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "mode": "default"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAccountDataRetentionStorage

Returns your account's stored retention storage configuration for a model provider.

```http
GET /v1/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetAccountDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetAdvancedPromptOptimizationJob

Gets information about an advanced prompt optimization job.

```http
GET /advanced-prompt-optimization-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 12d5936a-7c65-4087-ad9f-d5209148a6a2
content-length: 278
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:advanced-prompt-optimization-job/)?[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicy

Retrieves details about an Automated Reasoning policy or policy version.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ed4839df-85af-4eaa-af8a-7ab81ec3d846
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyAnnotations

Retrieves the current annotations for an Automated Reasoning policy build workflow.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/annotations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0dcf9958-5c24-4eee-b058-873ded6bbbbc
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyBuildWorkflow

Retrieves detailed information about an Automated Reasoning policy build workflow, including its status, configuration, and metadata.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 063083db-335d-4125-8d31-e310f02870b1
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyBuildWorkflowResultAssets

Retrieves the resulting assets from a completed Automated Reasoning policy build workflow, including build logs, quality reports, and generated policy artifacts.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/result-assets?assetType=BUILD_LOG HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e2f7ab99-3bd2-4d91-8b46-0f74ab0bbb61
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyNextScenario

Retrieves the next test scenario for validating an Automated Reasoning policy.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/scenarios HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1491edf0-18ab-4650-9253-4c5d23c6fe40
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyTestCase

Retrieves details about a specific Automated Reasoning policy test.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 2e5f2a87-2ae3-431e-ab60-cd2498c5e493
content-length: 457
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'testCaseId' failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9A-Z]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyTestResult

Retrieves the test result for a specific Automated Reasoning policy test.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/test-cases/example/test-results HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a4ad7b22-984d-4c2b-99a1-f146281933d7
content-length: 635
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}; Value at 'testCaseId' failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9A-Z]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetCustomModel

Get the properties associated with a Amazon Bedrock custom model that you have created.

```http
GET /custom-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 507f1d4e-04e4-44c3-ad7a-cf35ddc9caa0
content-length: 86
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetCustomModelDeployment

Retrieves information about a custom model deployment, including its status, configuration, and metadata.

```http
GET /model-customization/custom-model-deployments/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5c30b4a5-1074-4294-8ef3-a4c3ced87d03
content-length: 104
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided custom model deployment identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetEvaluationJob

Gets information about an evaluation job, such as the status of the job.

```http
GET /evaluation-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0d443523-45b6-499f-a97b-301378c2d89d
content-length: 267
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:evaluation-job/[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetFoundationModel

Get details about a Amazon Bedrock foundation model.

```http
GET /foundation-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c1f7b9d2-c672-4e0a-84be-8e5ade0234c4
content-length: 421
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'modelIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}::foundation-model/[a-z0-9-]{1,63}[.]{1}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})|([a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([.]?[a-z0-9-]{1,63})([:][a-z0-9-]{1,63}){0,2})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-getfoundationmodel) for a successful call.

### GetFoundationModelAvailability

Get information about the Foundation model availability.

```http
GET /foundation-model-availability/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d2d7897a-be5b-4678-b90e-708d62cd9f27
content-length: 288
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetGuardrail

Gets details about a guardrail.

```http
GET /guardrails/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 4ab34f6c-eedd-43c8-aeb1-4227dcffb135
content-length: 81
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-getguardrail) for a successful call.

### GetImportedModel

Gets properties associated with a customized model you imported.

```http
GET /imported-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 43503c58-418b-4cee-afbc-0ce02c2ecff3
content-length: 86
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetInferenceProfile

Gets information about an inference profile.

```http
GET /inference-profiles/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: bd8eea1b-1777-485c-b68c-16478837304d
content-length: 79
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Inference profile not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMarketplaceModelEndpoint

Retrieves details about a specific endpoint for a model from Amazon Bedrock Marketplace.

```http
GET /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d9ad8a78-2433-414a-85e9-340a3be7b01b
content-length: 128
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "Could not find endpoint \"arn:aws:bedrock:us-east-1:000000000000:example/example\"."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelCopyJob

Retrieves information about a model copy job.

```http
GET /model-copy-jobs/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 59118acf-23fe-4c4e-b337-0894c811b274
content-length: 305
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'jobArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:model-copy-job/[a-z0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelCustomizationJob

Retrieves the properties associated with a model-customization job, including the status of the job.

```http
GET /model-customization-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e76c61e9-0588-4d96-99ca-dbb970d87fde
content-length: 84
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided job identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelImportJob

Retrieves the properties associated with import model job, including the status of the job.

```http
GET /model-import-jobs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e60ed4a6-12a7-4754-a9fd-baf2ce05f66f
content-length: 118
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "no model import job answers to example in this account in us-east-1"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetModelInvocationJob

Gets details about a batch inference job.

```http
GET /model-invocation-job/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 11e94b83-8128-4eb7-bacf-ef0f48ee61d4
content-length: 276
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:model-invocation-job/)?[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModelInvocationLoggingConfiguration

Get the current configuration values for model invocation logging.

```http
GET /logging/modelinvocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 4d9ee15d-8e07-4b4e-94dd-f459a6c07916
content-length: 22
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "loggingConfig": null
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetOrganizationDataRetentionStorage

Returns the organization's retention storage configuration for a model provider.

```http
GET /v1/data_retention/organization-storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 136
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetOrganizationDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetProject

Retrieves a project.

```http
GET /projects/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 111
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetProject is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetProjectDataRetentionStorage

Returns a project's retention storage configuration for a model provider.

```http
GET /v1/projects/example/data_retention/storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetProjectDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetPromptRouter

Retrieves details about a prompt router.

```http
GET /prompt-routers/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d29b9f0b-072f-42e5-9ae8-0d866f91793f
content-length: 327
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'promptRouterArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:(default-)?prompt-router/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetProvisionedModelThroughput

Returns details for a Provisioned Throughput.

```http
GET /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7af267b7-4100-4774-9c8e-5e75e82c6fa3
content-length: 114
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Provisioned model with the provided name example was not found."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResourcePolicy

Gets the resource policy document for a Bedrock resource

```http
GET /resource-policy/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 814f147f-5a88-4d59-b79e-6ec6c9967118
content-length: 180
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified resource Amazon Resource Name (ARN) was not found. Check the Amazon Resource Name (ARN) and try your request again."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTrustedAccessProgram

Gets trusted access program details and resolves participation for your account and its current organization.

```http
GET /trusted-access-programs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTrustedAccessProgramAccountEnrollment

Gets the calling account's stored enrollment setting for a trusted access program.

```http
GET /trusted-access-programs/example/account-enrollment HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTrustedAccessProgramOrganizationEnrollment

Gets the current organization's stored enrollment setting for a trusted access program.

```http
GET /trusted-access-programs/example/organization-enrollment HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTrustedAccessProgramProjectEnrollment

Gets a named project's stored enrollment setting for a trusted access program.

```http
GET /trusted-access-programs/example/project-enrollment/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetUseCaseForModelAccess

Get usecase for model access.

```http
GET /use-case-for-model-access HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a1dbb5c1-a751-4658-b445-61502b279c54
content-length: 133
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "You have not filled out the request form. Fill out the form before getting access."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAdvancedPromptOptimizationJobs

Lists the advanced prompt optimization jobs in your account.

```http
GET /advanced-prompt-optimization-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 3de8391a-ef0b-4b98-9bb3-16048109cc1a
content-length: 135
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListAdvancedPromptOptimizationJobs is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListAutomatedReasoningPolicies

Lists all Automated Reasoning policies in your account, with optional filtering by policy ARN.

```http
GET /automated-reasoning-policies HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: e9439e52-b420-4a0c-a551-1d1ee7255d8a
content-length: 271
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "automatedReasoningPolicySummaries": [
    {
      "policyArn": "arn:aws:bedrock:us-east-1:000000000000:automated-reasoning-policy/0000013tdijx",
      "name": "example",
      "version": "DRAFT",
      "policyId": "0000013tdijx",
      "createdAt": "2026-12-16T09:56:37.23Z",
      "updatedAt": "2026-12-16T09:56:37.23Z"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAutomatedReasoningPolicyBuildWorkflows

Lists all build workflows for an Automated Reasoning policy, showing the history of policy creation and modification attempts.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c51f0161-399f-49d1-90bd-f33fd3189e80
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAutomatedReasoningPolicyTestCases

Lists tests for an Automated Reasoning policy.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: eba46899-7c5e-46e5-be26-d821d0d86a08
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAutomatedReasoningPolicyTestResults

Lists test results for an Automated Reasoning policy, showing how the policy performed against various test scenarios and validation checks.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/test-results HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e986c241-c66b-4380-9b67-33faa7ad7a4b
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListCustomModelDeployments

Lists custom model deployments in your account.

```http
GET /model-customization/custom-model-deployments HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: d5dd8a74-a9aa-4a72-8d02-d9e77c0b59e2
content-length: 31
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "modelDeploymentSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCustomModels

Returns a list of the custom models that you have created with the CreateModelCustomizationJob operation.

```http
GET /custom-models HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 6725c62e-1a74-4dc0-8b51-9ae72a84df1a
content-length: 21
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "modelSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListEnforcedGuardrailsConfiguration

Lists the account-level enforced guardrail configurations.

```http
GET /enforcedGuardrailsConfiguration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: e9aeeb14-06c8-404f-8206-858bb27a0ad6
content-length: 23
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "guardrailsConfig": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListEvaluationJobs

Lists all existing evaluation jobs.

```http
GET /evaluation-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: fa89ee0f-a261-469e-90a2-e7b76f66ffc5
content-length: 19
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "jobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFoundationModelAgreementOffers

Get the offers associated with the specified model.

```http
GET /list-foundation-model-agreement-offers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ac454d27-e68a-4c49-83fd-588be396d686
content-length: 288
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12}|)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListFoundationModels

Lists Amazon Bedrock foundation models that you can use.

```http
GET /foundation-models HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 7d33f66a-3dc7-484d-869a-2342e992cbec
content-length: 168690
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "modelSummaries": [
    {
      "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/amazon.nova-2-5-sonic",
      "modelId": "amazon.nova-2-5-sonic",
      "modelName": "Nova 2.5 Sonic",
      "providerName": "Amazon",
      "inputModalities": [
        "SPEECH",
        "TEXT"
      ],
      "outputModalities": [
        "SPEECH",
        "TEXT"
      ],
      "responseStreamingSupported": true,
      "customizationsSupported": [],
      "inferenceTypesSupported": [
        "ON_DEMAND"
      ],
… (8925 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGuardrails

Lists details about all the guardrails in an account.

```http
GET /guardrails HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: bf306546-beac-481d-a9d0-7e16b97c0050
content-length: 238
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "guardrails": [
    {
      "id": "00000246z7lr",
      "arn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/00000246z7lr",
      "status": "READY",
      "name": "example",
      "version": "DRAFT",
      "createdAt": "2026-12-16T09:56:37.253Z",
      "updatedAt": "2026-12-16T09:56:37.253Z"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListImportedModels

Returns a list of models you've imported.

```http
GET /imported-models HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 516d6cdb-9d7d-4844-923f-762567b97161
content-length: 119
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListImportedModels is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListInferenceProfiles

Returns a list of inference profiles that you can use.

```http
GET /inference-profiles HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 6bad360b-3b8d-4f65-879b-0cdb126beb8c
content-length: 66170
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "inferenceProfileSummaries": [
    {
      "inferenceProfileName": "US Anthropic Claude 3 Haiku",
      "description": "Routes requests to Anthropic Claude 3 Haiku in us-east-1 and us-west-2.",
      "createdAt": "2024-08-26T00:00:00Z",
      "updatedAt": "2024-08-26T00:00:00Z",
      "inferenceProfileArn": "arn:aws:bedrock:us-east-1:000000000000:inference-profile/us.anthropic.claude-3-haiku-20240307-v1:0",
      "models": [
        {
          "modelArn": "arn:aws:bedrock:us-east-1::foundation-model/anthropic.claude-3-haiku-20240307-v1:0"
        },
        {
          "modelArn": "arn:aws:bedrock:us-west-2::foundation-model/anthropic.claude-3-haiku-20240307-v1:0"
        }
      ],
      "inferenceProfileId": "us.anthropic.claude-3-haiku-20240307-v1:0",
      "status": "ACTIVE",
      "type": "SYSTEM_DEFINED",
      "toolboxArn": null
… (2034 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListMarketplaceModelEndpoints

Lists the endpoints for models from Amazon Bedrock Marketplace in your Amazon Web Services account.

```http
GET /marketplace-model/endpoints HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 329d91e9-947e-4242-af81-c979805e6187
content-length: 32
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "marketplaceModelEndpoints": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListModelCopyJobs

Returns a list of model copy jobs that you have submitted.

```http
GET /model-copy-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 0872b711-57f1-4d0a-80d5-f2306505f763
content-length: 28
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "modelCopyJobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListModelCustomizationJobs

Returns a list of model customization jobs that you have submitted.

```http
GET /model-customization-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ec0d11b9-190f-407b-80a0-029daacf00bf
content-length: 37
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "modelCustomizationJobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListModelImportJobs

Returns a list of import jobs you've submitted.

```http
GET /model-import-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 3cc481c7-73ec-4de9-8ad9-f606fa8ee6be
content-length: 120
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListModelImportJobs is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListModelInvocationJobs

Lists all batch inference jobs in the account.

```http
GET /model-invocation-jobs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: afb64257-77c4-4734-a5e9-5af94b8f7134
content-length: 29
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "invocationJobSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListProjects

Lists the account's projects.

```http
GET /projects HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 113
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListProjects is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListPromptRouters

Retrieves a list of prompt routers.

```http
GET /prompt-routers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: e06ab3bf-5a4b-498f-b925-c644ac639e91
content-length: 2184
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "promptRouterSummaries": [
    {
      "promptRouterName": "Nova Prompt Router",
      "routingCriteria": {
        "responseQualityDifference": 0.0
      },
      "description": "Routes requests among models in the Nova family",
      "createdAt": "2025-04-21T07:00:00.000Z",
      "updatedAt": "2025-04-21T07:00:00.000Z",
      "promptRouterArn": "arn:aws:bedrock:us-east-1:000000000000:default-prompt-router/amazon.nova:1",
      "models": [
        {
          "modelArn": "arn:aws:bedrock:us-east-1:000000000000:inference-profile/us.amazon.nova-lite-v1:0"
        },
        {
          "modelArn": "arn:aws:bedrock:us-east-1:000000000000:inference-profile/us.amazon.nova-pro-v1:0"
        }
      ],
      "fallbackModel": {
… (53 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListProvisionedModelThroughputs

Lists the Provisioned Throughputs in the account.

```http
GET /provisioned-model-throughputs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ca7ae4aa-5c53-4594-8689-d0e69e65d4af
content-length: 32
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "provisionedModelSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

List the tags associated with the specified resource.

```http
POST /listTagsForResource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceARN": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1e056bab-11e9-442e-aedc-20bfbf22af15
content-length: 953
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'resourceARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (^[a-zA-Z0-9][a-zA-Z0-9\\-]*$)|(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:custom-model/(imported)/[a-z0-9]{12}$)|(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:([0-9]{12}|)((:(fine-tuning-job|model-customization-job|custom-model)/[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12})$)|(:guardrail/[a-z0-9]+$)|(:automated-reasoning-policy/[a-zA-Z0-9]+(:[a-zA-Z0-9]+)?$)|(:(inference-profile|application-inference-profile)/[a-zA-Z0-9-:.]+$)|(:project/(proj_[a-z2-7]{20}|default)$)|(:(provisioned-model|model-invocation-job|model-evaluation-job|evaluation-job|model-import-job|imported-model|async-invoke|provisioned-model-v2|provisioned-model-reservation|prompt-router|custom-model-deployment)/[a-z0-9]{12}$)))"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTrustedAccessPrograms

Lists all trusted access programs visible to your account, ordered by program ID.

```http
GET /trusted-access-programs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 126
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListTrustedAccessPrograms is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutAccountDataRetention

Sets the account-wide data retention mode for Amazon Bedrock.

```http
PUT /data-retention HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "mode": "default"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 63eac264-f491-4df6-a172-64e1bb17a246
content-length: 57
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "mode": "default",
  "updatedAt": "2026-12-16T09:56:37.523Z"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutAccountDataRetentionStorage

Creates or replaces the calling account's retention storage record for a model provider.

```http
PUT /v1/data_retention/storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutAccountDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutEnforcedGuardrailConfiguration

Sets the account-level enforced guardrail configuration.

```http
PUT /enforcedGuardrailsConfiguration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "guardrailInferenceConfig": {
    "guardrailIdentifier": "example",
    "guardrailVersion": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 69760783-dc44-4ced-80dd-70fa4de0aae5
content-length: 220
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'guardrailInferenceConfig.guardrailVersion' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-9][0-9]{0,7}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutModelInvocationLoggingConfiguration

Set the configuration values for model invocation logging.

```http
PUT /logging/modelinvocations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "loggingConfig": {}
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 98afa69f-dd16-4e91-ac10-fbf08fc4a5ff
content-length: 2
date: Wed, 16 Dec 2026 09:56:37 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutOrganizationDataRetentionStorage

Creates or replaces the organization's retention storage record for a model provider.

```http
PUT /v1/data_retention/organization-storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 136
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutOrganizationDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutProjectDataRetentionStorage

Creates or replaces a project's retention storage record for a model provider.

```http
PUT /v1/projects/example/data_retention/storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutProjectDataRetentionStorage is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutResourcePolicy

Adds a resource policy for a Bedrock resource.

```http
POST /resource-policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "resourcePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 3a184c5c-9755-44b1-a24f-ec00dd94a0c3
content-length: 235
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided policy document does not conform to the supported policy formats. For more information about valid policy document formats, check out the Amazon Bedrock Guardrails documentation"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutTrustedAccessProgramAccountEnrollment

Sets your account's enrollment preference for a trusted access program.

```http
PUT /trusted-access-programs/example/account-enrollment HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutTrustedAccessProgramOrganizationEnrollment

Sets the current organization's enrollment preference for a trusted access program.

```http
PUT /trusted-access-programs/example/organization-enrollment HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutTrustedAccessProgramProjectEnrollment

Sets a named project's enrollment preference for a trusted access program.

```http
PUT /trusted-access-programs/example/project-enrollment/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutUseCaseForModelAccess

Put usecase for model access.

```http
POST /use-case-for-model-access HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "formData": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5c73be2d-7871-4bfd-972e-7b7e10e07d85
content-length: 175
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'formData' failed to satisfy constraint: Member must have length greater than or equal to 10"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RegisterMarketplaceModelEndpoint

Registers an existing Amazon SageMaker endpoint with Amazon Bedrock Marketplace, allowing it to be used with Amazon Bedrock APIs.

```http
POST /marketplace-model/endpoints/example/registration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelSourceIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0c6812b1-0a8c-4ef5-ba18-db2e5560a4fb
content-length: 247
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelSourceIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: .*arn:aws:sagemaker:.*:hub-content/SageMakerPublicHub/Model/.*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartAutomatedReasoningPolicyBuildWorkflow

Starts a new build workflow for an Automated Reasoning policy.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/INGEST_CONTENT/start HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f003bb27-59a1-45ae-bdb5-29e859fae433
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartAutomatedReasoningPolicyTestWorkflow

Initiates a test workflow to validate Automated Reasoning policy tests.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/test-workflows HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 73174239-5263-4c5a-b795-e3a7bb768661
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartTrustedAccessProgramAccountApplication

Prepare a provider application handoff for the calling account.

```http
POST /trusted-access-programs/example/account-application HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartTrustedAccessProgramOrganizationApplication

Prepare a provider application handoff for the calling account's current organization.

```http
POST /trusted-access-programs/example/organization-application HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartTrustedAccessProgramProjectApplication

Prepare a provider application handoff for a named project.

```http
POST /trusted-access-programs/example/project-application/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'programIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z0-9]+-[a-z0-9-]+|arn:aws(-[^:]+)?:bedrock::aws:trusted-access-program/[a-z0-9]+-[a-z0-9-]+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopAdvancedPromptOptimizationJob

Stops an advanced prompt optimization job that is in progress.

```http
POST /advanced-prompt-optimization-jobs/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 9e81fd05-d6c7-4c2a-95cf-ff9251d53cb6
content-length: 278
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:advanced-prompt-optimization-job/)?[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopEvaluationJob

Stops an evaluation job that is current being created or running.

```http
POST /evaluation-job/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a096c88b-8ae0-4a51-aff5-f85e92716cc8
content-length: 267
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:evaluation-job/[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopModelCustomizationJob

Stops an active model customization job.

```http
POST /model-customization-jobs/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 10e46e0b-9552-4284-9955-b322d4509d37
content-length: 84
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "The provided job identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StopModelInvocationJob

Stops a batch inference job.

```http
POST /model-invocation-job/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b6f5252b-457c-4006-a8ec-d6298f83e8f6
content-length: 276
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'jobIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: ((arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:model-invocation-job/)?[a-z0-9]{12})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Associate tags with a resource.

```http
POST /tagResource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceARN": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "tags": [
    {
      "key": "example",
      "value": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 9e02372d-3f01-4132-b0a7-3b4d3b4d94dc
content-length: 953
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'resourceARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (^[a-zA-Z0-9][a-zA-Z0-9\\-]*$)|(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:custom-model/(imported)/[a-z0-9]{12}$)|(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:([0-9]{12}|)((:(fine-tuning-job|model-customization-job|custom-model)/[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12})$)|(:guardrail/[a-z0-9]+$)|(:automated-reasoning-policy/[a-zA-Z0-9]+(:[a-zA-Z0-9]+)?$)|(:(inference-profile|application-inference-profile)/[a-zA-Z0-9-:.]+$)|(:project/(proj_[a-z2-7]{20}|default)$)|(:(provisioned-model|model-invocation-job|model-evaluation-job|evaluation-job|model-import-job|imported-model|async-invoke|provisioned-model-v2|provisioned-model-reservation|prompt-router|custom-model-deployment)/[a-z0-9]{12}$)))"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Remove one or more tags from a resource.

```http
POST /untagResource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceARN": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "tagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 31d585b4-d00b-4110-b10d-9b1edf4fa4e8
content-length: 953
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'resourceARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (^[a-zA-Z0-9][a-zA-Z0-9\\-]*$)|(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:custom-model/(imported)/[a-z0-9]{12}$)|(^arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:([0-9]{12}|)((:(fine-tuning-job|model-customization-job|custom-model)/[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2}(/[a-z0-9]{12})$)|(:guardrail/[a-z0-9]+$)|(:automated-reasoning-policy/[a-zA-Z0-9]+(:[a-zA-Z0-9]+)?$)|(:(inference-profile|application-inference-profile)/[a-zA-Z0-9-:.]+$)|(:project/(proj_[a-z2-7]{20}|default)$)|(:(provisioned-model|model-invocation-job|model-evaluation-job|evaluation-job|model-import-job|imported-model|async-invoke|provisioned-model-v2|provisioned-model-reservation|prompt-router|custom-model-deployment)/[a-z0-9]{12}$)))"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAutomatedReasoningPolicy

Updates an existing Automated Reasoning policy with new rules, variables, or configuration.

```http
PATCH /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "policyDefinition": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0a54384b-0a44-45fd-8f5c-da7cf32ce845
content-length: 342
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAutomatedReasoningPolicyAnnotations

Updates the annotations for an Automated Reasoning policy build workflow.

```http
PATCH /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/annotations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 265
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "annotations": [
    {
      "addType": {
        "name": "example",
        "description": "example",
        "values": [
          {
            "value": "example"
          }
        ]
      }
    }
  ],
  "lastUpdatedAnnotationSetHash": "examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: fcd5735e-8a53-476a-be8f-051164d1d481
content-length: 521
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAutomatedReasoningPolicyTestCase

Updates an existing Automated Reasoning policy test.

```http
PATCH /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "guardContent": "example",
  "lastUpdatedAt": "2026-01-01T00:00:00Z",
  "expectedAggregatedFindingsResult": "VALID"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: cec53b27-8f34-475d-a265-f4d831ead07f
content-length: 457
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value at 'testCaseId' failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9A-Z]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateCustomModelDeployment

Updates a custom model deployment with a new custom model.

```http
PATCH /model-customization/custom-model-deployments/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1aced21a-c4a5-47d5-8f7a-6a7f4c5ac865
content-length: 378
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'modelArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(|-us-gov|-cn|-iso|-iso-b):bedrock:[a-z0-9-]{1,20}:[0-9]{12}:custom-model/(imported|[a-z0-9-]{1,63}[.]{1}[a-z0-9-]{1,63}([a-z0-9-]{1,63}[.]){0,2}[a-z0-9-]{1,63}([:][a-z0-9-]{1,63}){0,2})/[a-z0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateGuardrail

Updates a guardrail with the values you specify.

```http
PUT /guardrails/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "blockedInputMessaging": "example",
  "blockedOutputsMessaging": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 02aae2b5-3a94-4299-a09f-ab834f983eab
content-length: 81
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "This guardrail does not exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateMarketplaceModelEndpoint

Updates the configuration of an existing endpoint for a model from Amazon Bedrock Marketplace.

```http
PATCH /marketplace-model/endpoints/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "endpointConfig": {
    "sageMaker": {
      "initialInstanceCount": 1,
      "instanceType": "example",
      "executionRole": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 146cdc01-564b-4e64-b6f5-e0756228c3ff
content-length: 244
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'endpointConfig.sageMaker.executionRole' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::([0-9]{12})?:role/.+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateProject

Updates one mutable project field per call: exactly one of name or dataRetention must be set.

```http
POST /projects/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 114
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateProject is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateProvisionedModelThroughput

Updates the name or associated model for a Provisioned Throughput.

```http
PATCH /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095637Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: acc315f0-9ba5-4ca2-87ff-f213fcb6e6aa
content-length: 133
date: Wed, 16 Dec 2026 09:56:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateProvisionedModelThroughput is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
