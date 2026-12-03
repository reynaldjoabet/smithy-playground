# Amazon Bedrock

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Bedrock`
- **sigv4 signing name:** `bedrock`
- **Endpoint prefix:** `bedrock`
- **ARN namespace:** `bedrock`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `bedrock`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1783503f-9b52-4c7c-aa38-5c8c3d0cf344
content-length: 8378
date: Thu, 03 Dec 2026 17:02:15 GMT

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
… (412 more lines)
```

### 2. GetFoundationModel

**Request**

```http
GET /foundation-models/amazon.nova-micro-v1%3A0 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ad0a5400-34ca-457e-acb5-8f1270ffc6ac
content-length: 1457
date: Thu, 03 Dec 2026 17:02:15 GMT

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
      "ON_DEMAND",
      "PROVISIONED"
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
        "inRegion": true
      },
      "countTokens": false,
      "intelligentPromptRouting": true,
      "latencyOptimization": true,
      "promptCaching": true,
      "promptOptimization": false,
      "provisionedThroughput": true
    },
    "guardrailsSupported": true,
    "explicitPromptCaching": {
      "isSupported": true
    },
    "intelligentPromptRouting": {
      "isSupported": true
    },
    "latencyOptimizationSupported": true,
… (18 more lines)
```

### 3. Amazon Bedrock Runtime: Converse

The model-independent chat API. Newer models are called through a cross-region inference profile (`us.` before the model id), not on demand by the model id itself. The emulator runs no model: it answers with a fixed message and plausible token counts.

**Request**

```http
POST /model/us.amazon.nova-micro-v1%3A0/converse HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: b58c1fe2-877d-4fc9-a46e-9d97af4c9dfe
content-length: 219
date: Thu, 03 Dec 2026 17:02:15 GMT

{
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
    "totalTokens": 14
  },
  "metrics": {
    "latencyMs": 118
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
X-Amz-Date: 20261203T170215Z
Content-Length: 238
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: b0571a57-e351-416b-bdec-25bdbcf63759
content-length: 169
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "guardrailId": "0000014gcq15",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000014gcq15",
  "version": "DRAFT",
  "createdAt": "2026-12-03T17:02:15.269332Z"
}
```

### 5. GetGuardrail

**Request**

```http
GET /guardrails/0000014gcq15 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: bdf1b3fa-5826-4537-a01d-c3a20d818f12
content-length: 530
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "name": "docs-demo",
  "guardrailId": "0000014gcq15",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/0000014gcq15",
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
  "createdAt": "2026-12-03T17:02:15.269332Z",
  "updatedAt": "2026-12-03T17:02:15.269332Z",
  "statusReasons": [],
  "failureRecommendations": [],
  "blockedInputMessaging": "Sorry, I can't help with that.",
  "blockedOutputsMessaging": "Sorry, I can't answer that."
}
```

### 6. DeleteGuardrail

**Request**

```http
DELETE /guardrails/0000014gcq15 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: 444d84ee-0bf4-4b6c-bff3-d2899cd58d3c
content-length: 2
date: Thu, 03 Dec 2026 17:02:15 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 133 operations, 22 accepted the placeholder call, 22 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### ArchiveProject

Archives a project.

```http
POST /projects/example/archive HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 115
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 6143532f-d557-4984-b6f5-b5cd3e43dfdf
content-length: 417
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 8e94b718-2667-4acc-b213-9e78cbb56c7b
content-length: 408
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c146a4fb-1ba6-4c26-9905-01a42a77e1f6
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAdvancedPromptOptimizationJob

Creates an advanced prompt optimization job.

```http
POST /advanced-prompt-optimization-jobs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 72ec6250-a24d-4eaf-baa3-b6af3395c1ba
content-length: 1079
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 3bc39a4d-6298-4fc4-80ae-4f6b654c526d
content-length: 361
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "policyArn": "arn:aws:bedrock:us-east-1:000000000000:automated-reasoning-policy/0000015osr2v",
  "version": "DRAFT",
  "name": "example",
  "definitionHash": "f16ba1ceca36e1d21adce559481add6a4998b79ae203d933fd0206a28d5c2896513dd62f57b293cba282441269a72063b1d9da02fcf2b421e9bf8495ff8c87af",
  "createdAt": "2026-12-03T17:02:15.343983Z",
  "updatedAt": "2026-12-03T17:02:15.343983Z"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateAutomatedReasoningPolicyTestCase

Creates a test for an Automated Reasoning policy.

```http
POST /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "guardContent": "example",
  "expectedAggregatedFindingsResult": "VALID"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b11e9143-e81b-409b-884d-65ef15733bd7
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "lastUpdatedDefinitionHash": "examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 87d7b5d7-a73c-42a8-b0fc-37b8c48e2a6c
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4c9b0757-c201-4af4-a051-04892e7c17df
content-length: 140
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelDeploymentName": "example",
  "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: fc5ea11e-0a33-4db4-820b-eaad6e97749d
content-length: 378
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 349
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
… (11 more lines)
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c5c976da-ef8f-444e-a1cc-fcf3ee17dc8b
content-length: 1223
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "offerToken": "example",
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5b1daee6-4814-4d88-9921-70b58bf1b0c6
content-length: 288
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "blockedInputMessaging": "example",
  "blockedOutputsMessaging": "example"
}
```

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: ddacab48-2548-48bd-9b11-b4dcb8e39677
content-length: 169
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "guardrailId": "00000266k30y",
  "guardrailArn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/00000266k30y",
  "version": "DRAFT",
  "createdAt": "2026-12-03T17:02:15.373811Z"
}
```

Accepted: the emulator answered `202 Accepted` even with placeholder values.

### CreateGuardrailVersion

Creates a version of the guardrail.

```http
POST /guardrails/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 52614ab4-0639-49e8-a6d2-3271adbb475b
content-length: 81
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "inferenceProfileName": "example",
  "modelSource": {
    "copyFrom": "example"
  }
}
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 0043d912-77b3-43a1-9449-0612c68f5589
content-length: 125
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "inferenceProfileArn": "arn:aws:bedrock:us-east-1:000000000000:application-inference-profile/0000016adlrs",
  "status": "ACTIVE"
}
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateMarketplaceModelEndpoint

Creates an endpoint for a model from Amazon Bedrock Marketplace.

```http
POST /marketplace-model/endpoints HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: c0ff8ddd-e6f1-4c4f-9517-8401170b344b
content-length: 420
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "sourceModelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "targetModelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8da0cd89-b9cd-4b04-8ecd-7b4752282849
content-length: 445
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 211
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: be359f42-106e-446d-a0b8-104e60a5aee1
content-length: 419
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: c5d6672e-4e9c-40e5-b404-f90e866c6eaf
content-length: 431
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d3356320-66b9-4657-81dd-4fcb218fcd0b
content-length: 660
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 114
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 247
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 6b97b590-9454-4b7f-b87e-cdc5f6705ad9
content-length: 889
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a49cd91a-8d37-490e-99ed-35fce50b449e
content-length: 86
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 134
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: fa2a8706-ad4a-4b09-85ba-3c04d70e204a
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8647fc22-d711-46a0-bf4d-b1e963112bd2
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAutomatedReasoningPolicyTestCase

Deletes an Automated Reasoning policy test.

```http
DELETE /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example?updatedAt=2026-01-01T00%3A00%3A00Z HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: dc636839-ea48-4312-ad14-1e659c5997aa
content-length: 457
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f9e94433-96cd-4ae0-a289-7bb4f9beab64
content-length: 86
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 319bf4e7-bd92-4e2a-8474-d7a7e7f3ccc7
content-length: 128
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: bb987675-0fc4-4af5-b2f4-a8c26338aa76
content-length: 128
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f9e1aa18-9f2d-446a-b89f-4ff09ff46bb8
content-length: 288
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 15628858-a484-40c6-85c2-ad9f7d1047a2
content-length: 81
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: ff09eb8f-c4a9-425f-8ecb-ec98c5260960
content-length: 120
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: b8843c99-5a0a-4f67-91d1-b6dd47efa6ea
content-length: 79
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 95317d91-7897-47ce-8371-813f9052177e
content-length: 131
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 672e565d-fe5e-4be6-82c3-0c61f08f37da
content-length: 2
date: Thu, 03 Dec 2026 17:02:15 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteOrganizationDataRetentionStorage

Deletes the organization's retention storage configuration for a model provider.

```http
DELETE /v1/data_retention/organization-storage/anthropic HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 139
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 134
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b06623ff-8428-4141-8d16-0cc586db7ec1
content-length: 324
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'promptRouterArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:default-prompt-router/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteProvisionedModelThroughput

Deletes a Provisioned Throughput.

```http
DELETE /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 21c870c2-6ada-418a-9fcf-10ee6065aed2
content-length: 114
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: afe5164f-72ae-499a-994e-f4782a391da6
content-length: 180
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 00f7dd21-1637-4f34-9664-425f6c956e17
content-length: 78
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 9ca49f34-eb7f-48e9-bdee-d26b7289f47f
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 7244da6b-d761-4dfb-a32f-f2a2f3b66f9e
content-length: 18
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e4ec920d-768e-478c-87ea-b32ea7669596
content-length: 278
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 66f65792-11be-497c-a046-eac6d607b758
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c5fb78d1-4383-48e3-a114-ce27d25e1f83
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyBuildWorkflow

Retrieves detailed information about an Automated Reasoning policy build workflow, including its status, configuration, and metadata.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e3c41469-06f2-4260-9d4c-3449acdfaac9
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyBuildWorkflowResultAssets

Retrieves the resulting assets from a completed Automated Reasoning policy build workflow, including build logs, quality reports, and generated policy artifacts.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/result-assets?assetType=BUILD_LOG HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1bc3c17a-3c6c-4a42-8854-5fd1fd3c994a
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyNextScenario

Retrieves the next test scenario for validating an Automated Reasoning policy.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/build-workflows/example/scenarios HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8363d3b0-aa29-45dc-99c8-e57045852e40
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAutomatedReasoningPolicyTestCase

Retrieves details about a specific Automated Reasoning policy test.

```http
GET /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: db1b2300-bf2c-4099-8ac3-27f5cc5d609d
content-length: 457
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ae0ccc47-4a8e-4f53-9040-8b8b48821997
content-length: 645
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}; Value at 'testCaseId' failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9A-Z]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetCustomModel

Get the properties associated with a Amazon Bedrock custom model that you have created.

```http
GET /custom-models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a4f7b34c-8b75-49ec-a706-a4396af41e0d
content-length: 86
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 2264cd06-f44a-4857-8f41-8be3ec4fae3e
content-length: 104
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a448a08d-f1c3-48d0-b25e-523c4c2982df
content-length: 267
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 316aebf2-cd1c-4a8a-b036-624a12e02532
content-length: 421
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 395b0e59-bc64-48c5-a4f3-51bd57df9fdf
content-length: 288
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 13f0e8e8-61fb-4f51-af55-b6a02d2ea631
content-length: 81
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a5183163-d7db-4441-a979-fbef8a2ec5ae
content-length: 86
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 178426d1-a635-401d-8556-2fba484091a3
content-length: 79
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 93bc42c4-25a8-46fb-904e-ea5b738dd0cf
content-length: 128
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 496fc8b7-f1ea-4f13-b33d-ce00a0425674
content-length: 305
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d642d809-b538-40f4-9dd9-158100c5536d
content-length: 84
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 31209f40-d143-4657-bd88-7c3d23112295
content-length: 118
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7bf3eadf-8e56-4d50-b391-fbab078e439a
content-length: 276
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 71834896-7b27-48bf-9c92-f3b6e043df47
content-length: 22
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 136
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 111
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 01cadb2d-da5b-4f28-b057-41f0e9cc4baf
content-length: 324
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'promptRouterArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:default-prompt-router/[a-zA-Z0-9-:.]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetProvisionedModelThroughput

Returns details for a Provisioned Throughput.

```http
GET /provisioned-model-throughput/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 3a6574f6-f829-4862-a3c7-cd7d2d361b47
content-length: 114
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: bbb75a63-aff7-4121-b5f1-19adb012b991
content-length: 180
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 016b6463-6efe-4a21-88f4-81bdedc0d133
content-length: 133
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 16a30f66-cb65-45de-b1cb-1c8e1b280650
content-length: 135
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ce104871-2980-4ef8-a26b-f0a5907db1fa
content-length: 279
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "automatedReasoningPolicySummaries": [
    {
      "policyArn": "arn:aws:bedrock:us-east-1:000000000000:automated-reasoning-policy/0000015osr2v",
      "name": "example",
      "version": "DRAFT",
      "policyId": "0000015osr2v",
      "createdAt": "2026-12-03T17:02:15.343983Z",
      "updatedAt": "2026-12-03T17:02:15.343983Z"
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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 9a0f2d1d-35bf-4764-bf0f-3dbc3a2d0ed2
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4c23546b-78e2-42ab-8ecf-050aae236f14
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1ad961b7-ffee-4348-a843-15416d453ad5
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListCustomModelDeployments

Lists custom model deployments in your account.

```http
GET /model-customization/custom-model-deployments HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1a12e46c-4739-4397-99c0-bebb0c0a1407
content-length: 31
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 74e87370-814e-45f1-a0e7-83fe9f099ac1
content-length: 21
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ca63e2ed-539e-434d-be00-4ff53d516ee7
content-length: 23
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 4ccf6deb-4e84-4717-93fd-9ebc3d322182
content-length: 19
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a1d1ee44-8a50-4918-b477-f60c13680265
content-length: 288
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 69a2ed02-74b5-4b9d-af23-ed1e4538b3d3
content-length: 165901
date: Thu, 03 Dec 2026 17:02:15 GMT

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
… (8734 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGuardrails

Lists details about all the guardrails in an account.

```http
GET /guardrails HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 31cadc94-490b-42b5-bfb9-8fed7a9c0b6d
content-length: 244
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "guardrails": [
    {
      "id": "00000266k30y",
      "arn": "arn:aws:bedrock:us-east-1:000000000000:guardrail/00000266k30y",
      "status": "READY",
      "name": "example",
      "version": "DRAFT",
      "createdAt": "2026-12-03T17:02:15.373811Z",
      "updatedAt": "2026-12-03T17:02:15.373811Z"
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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 67ae9d9f-a8df-4ce9-a6a5-28bdfa73be3a
content-length: 119
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b32755b9-28df-451e-8dc2-9fc7b8a76084
content-length: 10826
date: Thu, 03 Dec 2026 17:02:15 GMT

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
… (311 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListMarketplaceModelEndpoints

Lists the endpoints for models from Amazon Bedrock Marketplace in your Amazon Web Services account.

```http
GET /marketplace-model/endpoints HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 0e6459ca-a4aa-4263-a4a0-d23a6ea6aa54
content-length: 32
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 2853acad-d032-46b4-b66d-7ebcaee7198d
content-length: 28
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 5354032f-42d4-4c55-9cd7-e03445c22a73
content-length: 37
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: af9743e6-5b66-4f6e-bf14-80b2aba9512e
content-length: 120
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: a3aa863d-e4a4-4b55-82f8-0cd0cb949116
content-length: 29
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 113
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: dee8a3d2-852a-44f1-8754-53d88de4c270
content-length: 2184
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 4a4832f6-8ce0-462a-9c7d-156578f0b9d7
content-length: 32
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceARN": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4d808542-f06d-4391-bdc1-c9391a874085
content-length: 953
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 126
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "mode": "default"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 62c0284d-f329-435d-a825-7d72ef90ea1e
content-length: 60
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "mode": "default",
  "updatedAt": "2026-12-03T17:02:15.610241Z"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutAccountDataRetentionStorage

Creates or replaces the calling account's retention storage record for a model provider.

```http
PUT /v1/data_retention/storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 9dbdeb6f-31e8-43e7-876f-8d977080de1f
content-length: 220
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "loggingConfig": {}
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 57de18c5-b206-4c8f-9f61-11a581e60a90
content-length: 2
date: Thu, 03 Dec 2026 17:02:15 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutOrganizationDataRetentionStorage

Creates or replaces the organization's retention storage record for a model provider.

```http
PUT /v1/data_retention/organization-storage/anthropic HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 136
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageDestination": "customer_managed"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:bedrock:us-east-1:000000000000:example/example",
  "resourcePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d1eb59d9-5373-4faf-9c93-86802632e3b6
content-length: 235
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "optIn": "inherit"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "formData": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 49df35c4-9927-466b-ae87-fd3f0c300abf
content-length: 175
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelSourceIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4e6a0f71-f024-4f61-a1da-4e7bbe80b8b7
content-length: 247
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e701b715-8733-4f04-abc6-35e6b91baa34
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0bb00b32-f42d-4e8a-994d-70c307ea3428
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartTrustedAccessProgramAccountApplication

Prepare a provider application handoff for the calling account.

```http
POST /trusted-access-programs/example/account-application HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 277
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 546da414-5c70-4b70-aafe-faf6ec7d5a34
content-length: 278
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8d1cf1a3-0218-461f-9ed4-d434aa85c6b2
content-length: 267
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b3dbee7a-6f0d-481b-9aa6-1497d59ea2d2
content-length: 84
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 96cc338c-1729-4556-b3c4-c761a5953435
content-length: 276
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 790d7642-ee1d-45ba-9d62-d1929ac50f4d
content-length: 953
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: ebc7c312-ccba-41fb-a423-7becf58ede7e
content-length: 953
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "policyDefinition": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4740fbb6-b661-438a-94af-cf9ef1692269
content-length: 342
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 265
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: cfe5f674-df2e-4be1-a74a-2ad12e1bb57f
content-length: 531
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:bedrock:us-east-1:000000000000:example/example' at 'policyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:bedrock:[a-z0-9-]{1,20}:[0-9]{12}:automated-reasoning-policy/[a-z0-9]{12}(:([1-9][0-9]{0,11}))?; Value 'example' at 'buildWorkflowId' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-f0-9]{8}-?[a-f0-9]{4}-?4[a-f0-9]{3}-?[89ab][a-f0-9]{3}-?[a-f0-9]{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAutomatedReasoningPolicyTestCase

Updates an existing Automated Reasoning policy test.

```http
PATCH /automated-reasoning-policies/arn%3Aaws%3Abedrock%3Aus-east-1%3A000000000000%3Aexample%2Fexample/test-cases/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170215Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 28fe6330-425c-47b9-b508-f42cdd0b192b
content-length: 457
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelArn": "arn:aws:bedrock:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 080b780e-2051-4e21-82f5-7cd197eb313a
content-length: 378
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: e14fbd4c-16cb-4f86-9e86-2019002a8f57
content-length: 81
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 2a75579b-6b8b-43e0-9b5b-bf03e82d5cf9
content-length: 244
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 114
date: Thu, 03 Dec 2026 17:02:15 GMT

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
X-Amz-Date: 20261203T170215Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 314bbe11-271a-4fa2-b62f-2ec0a34d1909
content-length: 133
date: Thu, 03 Dec 2026 17:02:15 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateProvisionedModelThroughput is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
