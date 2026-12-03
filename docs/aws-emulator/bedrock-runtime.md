# Amazon Bedrock Runtime

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Bedrock Runtime`
- **sigv4 signing name:** `bedrock`
- **Endpoint prefix:** `bedrock-runtime`
- **ARN namespace:** `bedrock-runtime`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `bedrock`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListAsyncInvokes`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:bedrock" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/async-invoke'
```

## End-to-end walkthrough

Call a model through the model-independent `Converse` API and through `InvokeModel` with the model's own request format, and count the tokens of a prompt. The emulator runs no model: it answers with a fixed message. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. Converse

Messages, a system prompt and inference settings, the same for every model.

**Request**

```http
POST /model/us.amazon.nova-micro-v1%3A0/converse HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "system": [
    {
      "text": "Answer in one short sentence."
    }
  ],
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "What is an SQS dead-letter queue?"
        }
      ]
    }
  ],
  "inferenceConfig": {
    "maxTokens": 100,
    "temperature": 0.2
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: f60494cb-c6ae-45c1-bf1f-305506a0d504
content-length: 336
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "output": {
    "message": {
      "role": "assistant",
      "content": [
        {
          "text": "No language model runs in this emulator. amazon.nova-micro-v1:0 generated no text for this request. The request carried 1 message(s) and 15 input token(s)."
        }
      ]
    }
  },
  "stopReason": "end_turn",
  "usage": {
    "inputTokens": 15,
    "outputTokens": 39,
    "totalTokens": 54
  },
  "metrics": {
    "latencyMs": 114
  }
}
```

### 2. InvokeModel

The body is the model's native request format, here Amazon Nova's.

**Request**

```http
POST /model/us.amazon.nova-micro-v1%3A0/invoke HTTP/1.1
Content-Type: application/json
Accept: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=accept;content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "Say hello."
        }
      ]
    }
  ],
  "inferenceConfig": {
    "maxTokens": 20
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-bedrock-performanceconfig-latency: standard
x-amzn-requestid: f4e0e5d1-a41c-408c-9b59-4a85d4895f4d
content-length: 250
date: Thu, 03 Dec 2026 17:03:08 GMT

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
    "inputTokens": 3,
    "outputTokens": 8,
    "totalTokens": 11,
    "cacheReadInputTokenCount": 0,
    "cacheWriteInputTokenCount": 0
  }
}
```

### 3. CountTokens

What a prompt would cost, without running the model. Only some models count tokens (Anthropic's do, Amazon Nova's don't), so this one asks about Claude Sonnet 4.5.

**Request**

```http
POST /model/anthropic.claude-sonnet-4-5-20250929-v1%3A0/count-tokens HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "input": {
    "converse": {
      "messages": [
        {
          "role": "user",
          "content": [
            {
              "text": "What is an SQS dead-letter queue?"
            }
          ]
        }
      ]
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: d0bb2085-fcab-4663-89b0-25d9395a848c
content-length: 17
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "inputTokens": 9
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 11 operations, 1 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### ApplyGuardrail

The action to apply a guardrail.

```http
POST /guardrail/example/version/example/apply HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "source": "INPUT",
  "content": [
    {
      "text": {
        "text": "example"
      }
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 03758cd8-10c7-48f1-badc-9fb194c71be6
content-length: 100
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "Guardrail was enabled but input is in incorrect format."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### Converse

Sends messages to the specified Amazon Bedrock model.

```http
POST /model/example/converse HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f3ef2e86-c916-4354-882d-b8ec389d54c0
content-length: 86
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-converse) for a successful call.

### ConverseStream

Sends messages to the specified Amazon Bedrock model and returns the response in a stream.

```http
POST /model/example/converse-stream HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e16f9936-8174-40c0-9cf5-309ef824e4db
content-length: 86
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CountTokens

Returns the token count for a given inference request.

```http
POST /model/example/count-tokens HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "input": {
    "invokeModel": {
      "body": "ZXhhbXBsZQ=="
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a2d45b78-76c6-41b6-ad7c-4931eb6c6322
content-length: 86
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-counttokens) for a successful call.

### GetAsyncInvoke

Retrieve information about an asynchronous invocation.

```http
GET /async-invoke/arn%3Aaws%3Abedrock-runtime%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0a9e26d4-31e2-4b5e-9feb-82fed5778241
content-length: 87
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "The provided Async Invoke arn is not valid"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### InvokeGuardrailChecks

Evaluates messages against inline guardrail checks.

```http
POST /guardrail-checks/invoke HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "messages": [
    {
      "role": "user",
      "content": [
        {
          "text": "example"
        }
      ]
    }
  ],
  "checks": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a9a6bc07-97ef-43c0-a670-e4da8c8c734d
content-length: 87
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "At least one check type must be configured"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### InvokeModel

Invokes the specified Amazon Bedrock model to run inference using the prompt and inference parameters provided in the request body.

```http
POST /model/example/invoke HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: cb29672d-291f-4ec3-9dae-6657ec8c9acd
content-length: 86
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-invokemodel) for a successful call.

### InvokeModelWithBidirectionalStream

Invoke the specified Amazon Bedrock model to run inference using the bidirectional stream.

```http
POST /model/example/invoke-with-bidirectional-stream HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 12
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "chunk": {}
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
x-amzn-requestid: 19d0be5a-95a9-4440-84f2-427d1de2f081
content-length: 138
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "NotImplemented",
  "message": "operation POST /model/example/invoke-with-bidirectional-stream is not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### InvokeModelWithResponseStream

Invoke the specified Amazon Bedrock model to run inference using the prompt and inference parameters provided in the request body.

```http
POST /model/example/invoke-with-response-stream HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: cbef5bea-dbaf-45fe-b46f-d4c19814272e
content-length: 86
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "The provided model identifier is invalid."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAsyncInvokes

Lists asynchronous invocations.

```http
GET /async-invoke HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 360bd1ab-1e60-4cb8-8efb-6e641871df94
content-length: 27
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "asyncInvokeSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### StartAsyncInvoke

Starts an asynchronous invocation.

```http
POST /async-invoke HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170308Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/bedrock/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "modelId": "example",
  "modelInput": {},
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
x-amzn-requestid: 51639949-c1ad-46ae-b362-3aa41bcf8485
content-length: 262
date: Thu, 03 Dec 2026 17:03:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'outputDataConfig.s3OutputDataConfig.s3Uri' failed to satisfy constraint: Member must satisfy regular expression pattern: s3://[a-z0-9][\\.\\-a-z0-9]{1,61}[a-z0-9](/.*)?"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
