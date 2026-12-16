# Amazon Cognito User Pools

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AWSCognitoIdentityProviderService.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `Cognito Identity Provider`
- **sigv4 signing name:** `cognito-idp`
- **Endpoint prefix:** `cognito-idp`
- **ARN namespace:** `cognito-idp`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `cognito-idp`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListUserPools`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:cognito-idp" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPools' \
  --data-binary '{"MaxResults": 10}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a user pool and an app client, create a user with a temporary password, sign in, set a permanent password, and read the user with the access token. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateUserPool

Users of this pool sign in with their email address.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "PoolName": "docs-demo-users",
  "Policies": {
    "PasswordPolicy": {
      "MinimumLength": 8,
      "RequireUppercase": true,
      "RequireLowercase": true,
      "RequireNumbers": true,
      "RequireSymbols": false
    }
  },
  "AutoVerifiedAttributes": [
    "email"
  ],
  "UsernameAttributes": [
    "email"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3e559884-1553-4001-9e72-0d1368d3bbe3
content-length: 4828
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "UserPool": {
    "Id": "us-east-1_443136e2a",
    "Name": "docs-demo-users",
    "Policies": {
      "PasswordPolicy": {
        "MinimumLength": 8,
        "RequireUppercase": true,
        "RequireLowercase": true,
        "RequireNumbers": true,
        "RequireSymbols": false,
        "TemporaryPasswordValidityDays": 7
      },
      "SignInPolicy": {
        "AllowedFirstAuthFactors": [
          "PASSWORD"
        ]
      }
    },
    "DeletionProtection": "INACTIVE",
    "LambdaConfig": {},
    "LastModifiedDate": 1797415002.918,
    "CreationDate": 1797415002.918,
    "SchemaAttributes": [
      {
        "Name": "sub",
        "AttributeDataType": "String",
        "DeveloperOnlyAttribute": false,
        "Mutable": false,
        "Required": true,
        "StringAttributeConstraints": {
          "MinLength": "1",
          "MaxLength": "2048"
        }
      },
      {
        "Name": "name",
        "AttributeDataType": "String",
        "DeveloperOnlyAttribute": false,
        "Mutable": true,
        "Required": false,
        "StringAttributeConstraints": {
          "MinLength": "0",
          "MaxLength": "2048"
        }
      },
      {
        "Name": "given_name",
        "AttributeDataType": "String",
        "DeveloperOnlyAttribute": false,
        "Mutable": true,
        "Required": false,
        "StringAttributeConstraints": {
          "MinLength": "0",
          "MaxLength": "2048"
        }
      },
      {
        "Name": "family_name",
        "AttributeDataType": "String",
… (234 more lines)
```

### 2. CreateUserPoolClient

An app client is what a front end signs in through; this one allows plain username and password sign-in.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_443136e2a",
  "ClientName": "docs-demo-web",
  "ExplicitAuthFlows": [
    "ALLOW_USER_PASSWORD_AUTH",
    "ALLOW_REFRESH_TOKEN_AUTH"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1eddaebf-f7f6-4e7b-8036-99a0a0db47b3
content-length: 517
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "UserPoolClient": {
    "UserPoolId": "us-east-1_443136e2a",
    "ClientName": "docs-demo-web",
    "ClientId": "b524d3b8db5843e382ac93264f",
    "LastModifiedDate": 1797415003.525,
    "CreationDate": 1797415003.525,
    "RefreshTokenValidity": 30,
    "TokenValidityUnits": {},
    "ExplicitAuthFlows": [
      "ALLOW_USER_PASSWORD_AUTH",
      "ALLOW_REFRESH_TOKEN_AUTH"
    ],
    "AllowedOAuthFlowsUserPoolClient": false,
    "PreventUserExistenceErrors": "LEGACY",
    "EnableTokenRevocation": true,
    "EnablePropagateAdditionalUserContextData": false,
    "AuthSessionValidity": 3,
    "ClientType": "REGULAR"
  }
}
```

### 3. AdminCreateUser

An administrator creates the user with a temporary password (redacted); `SUPPRESS` skips the invitation email. The user starts in `FORCE_CHANGE_PASSWORD`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminCreateUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 232
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_443136e2a",
  "Username": "ada@example.com",
  "UserAttributes": [
    {
      "Name": "email",
      "Value": "ada@example.com"
    },
    {
      "Name": "email_verified",
      "Value": "true"
    }
  ],
  "TemporaryPassword": "<redacted>",
  "MessageAction": "SUPPRESS"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: f57c2217-f6c0-4549-a40e-eb88ba13ac5d
content-length: 343
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "User": {
    "Username": "439f09ff-27e9-484b-8044-5d06df46d5ae",
    "Attributes": [
      {
        "Name": "email",
        "Value": "ada@example.com"
      },
      {
        "Name": "email_verified",
        "Value": "true"
      },
      {
        "Name": "sub",
        "Value": "439f09ff-27e9-484b-8044-5d06df46d5ae"
      }
    ],
    "UserCreateDate": 1797415003.533,
    "UserLastModifiedDate": 1797415003.533,
    "Enabled": true,
    "UserStatus": "FORCE_CHANGE_PASSWORD"
  }
}
```

### 4. InitiateAuth

Signing in with the temporary password does not return tokens yet: it returns the `NEW_PASSWORD_REQUIRED` challenge and a `Session` (redacted) to answer it with.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "b524d3b8db5843e382ac93264f"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: edf7bf37-6bf0-4e90-b060-0a1aa2488f98
content-length: 624
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "ChallengeName": "NEW_PASSWORD_REQUIRED",
  "Session": "<redacted>",
  "ChallengeParameters": {
    "USER_ID_FOR_SRP": "439f09ff-27e9-484b-8044-5d06df46d5ae",
    "requiredAttributes": "[]",
    "userAttributes": "{\"email\":\"ada@example.com\",\"email_verified\":\"true\"}"
  }
}
```

### 5. RespondToAuthChallenge

Answering the challenge with a new password (redacted) completes sign-in: the response carries the ID, access and refresh tokens (all redacted). Emulator 1.0.595 answered `501 NotImplemented` here; 1.0.629 implements it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.RespondToAuthChallenge
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 567
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "b524d3b8db5843e382ac93264f",
  "ChallengeName": "NEW_PASSWORD_REQUIRED",
  "Session": "<redacted>",
  "ChallengeResponses": {
    "USERNAME": "ada@example.com",
    "NEW_PASSWORD": "<redacted>"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: abdbc1f1-e9fc-402e-a898-5e06264bd31e
content-length: 3689
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "ChallengeParameters": {},
  "AuthenticationResult": {
    "AccessToken": "<redacted>",
    "ExpiresIn": 3600,
    "TokenType": "Bearer",
    "RefreshToken": "<redacted>",
    "IdToken": "<redacted>"
  }
}
```

### 6. AdminSetUserPassword

An administrator can also set a permanent password (redacted), which moves a user out of `FORCE_CHANGE_PASSWORD` without the user's help. Here the user already changed it in step 5, and the call still succeeds.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_443136e2a",
  "Username": "ada@example.com",
  "Password": "<redacted>",
  "Permanent": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a997f2c3-4db9-4ba4-82c8-4f59fe8f0d16
content-length: 2
date: Wed, 16 Dec 2026 09:56:43 GMT

{}
```

### 7. InitiateAuth

Signing in with the new password returns the ID, access and refresh tokens (all redacted).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "b524d3b8db5843e382ac93264f"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 84e81c51-3537-46e6-b010-bab0b2a455db
content-length: 3689
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "ChallengeParameters": {},
  "AuthenticationResult": {
    "AccessToken": "<redacted>",
    "ExpiresIn": 3600,
    "TokenType": "Bearer",
    "RefreshToken": "<redacted>",
    "IdToken": "<redacted>"
  }
}
```

### 8. GetUser

The access token alone identifies the user; in AWS this call needs no SigV4 credentials.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 34403c38-5ff8-4c87-a39f-93f2f4f00b95
content-length: 216
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "Username": "439f09ff-27e9-484b-8044-5d06df46d5ae",
  "UserAttributes": [
    {
      "Name": "email",
      "Value": "ada@example.com"
    },
    {
      "Name": "email_verified",
      "Value": "true"
    },
    {
      "Name": "sub",
      "Value": "439f09ff-27e9-484b-8044-5d06df46d5ae"
    }
  ]
}
```

### 9. InitiateAuth

A wrong password answers `NotAuthorizedException`, with the same message as a user that does not exist.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "b524d3b8db5843e382ac93264f"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: cad9e5ca-fefb-4580-81e2-681b04d30a76
content-length: 79
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Incorrect username or password."
}
```

### 10. AdminGetUser

The user is now `CONFIRMED`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_443136e2a",
  "Username": "ada@example.com"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 370bdc10-b04f-4148-b1b5-028d4ada2d73
content-length: 326
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "Username": "439f09ff-27e9-484b-8044-5d06df46d5ae",
  "UserAttributes": [
    {
      "Name": "email",
      "Value": "ada@example.com"
    },
    {
      "Name": "email_verified",
      "Value": "true"
    },
    {
      "Name": "sub",
      "Value": "439f09ff-27e9-484b-8044-5d06df46d5ae"
    }
  ],
  "UserCreateDate": 1797415003.533,
  "UserLastModifiedDate": 1797415003.572,
  "Enabled": true,
  "UserStatus": "CONFIRMED"
}
```

### 11. DeleteUserPool

Deleting the pool deletes its clients and users.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_443136e2a"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9bf04c18-6d0a-4659-b142-3c5cc3bd7ed1
content-length: 2
date: Wed, 16 Dec 2026 09:56:43 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 132 operations, 3 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595.

### AddCustomAttributes

Adds additional user attributes to the user pool schema.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AddCustomAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "CustomAttributes": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1aaa857d-c4cd-4580-a7ea-1146b59621ab
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AddUserPoolClientSecret

Creates a new client secret for an existing confidential user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AddUserPoolClientSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d6298a10-d727-4ba4-bfe4-e59d74ae1dd5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminAddUserToGroup

Adds a user to a group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminAddUserToGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2ac9fcd1-cae6-452a-a2c8-f1e12bd4472f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminConfirmSignUp

Confirms user sign-up as an administrator.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminConfirmSignUp
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 37ed532c-06df-4c71-b0f2-fdca2e2311c2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminCreateUser

Creates a new user in the specified user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminCreateUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 630c956a-394c-45bd-80fe-77744a5fd13c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-admincreateuser) for a successful call.

### AdminDeleteSoftwareToken

Deletes a user's registered time-based one-time password (TOTP) multi-factor authentication (MFA) factor, also known as a software token.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDeleteSoftwareToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2a7efee2-3fa1-414b-a0ab-6140be39a530
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDeleteUser

Deletes a user profile in your user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDeleteUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d90d1d19-fca3-4ac3-8c8c-e3e8935d888b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDeleteUserAttributes

Deletes attribute values from a user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDeleteUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "UserAttributeNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b9b16b48-a54a-4e34-a880-429d9ce71840
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDisableProviderForUser

Prevents the user from signing in with the specified external (SAML or social) identity provider (IdP).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDisableProviderForUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "User": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 9cb8ab3f-f30b-497d-8dbd-27d69282490f
content-length: 90
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter ProviderName"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminDisableUser

Deactivates a user profile and revokes all access tokens for the user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminDisableUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fd7e6c30-ceeb-451e-aced-e62d03d07b8e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminEnableUser

Activates sign-in for a user profile that previously had sign-in access disabled.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminEnableUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 538acc95-fe5b-4fc4-ad3b-172faed18a8c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminForgetDevice

Forgets, or deletes, a remembered device from a user's profile.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminForgetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c12099b4-b6d3-4a1c-b065-e839cc815029
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminGetDevice

Given the device key, returns details for a user's device.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example",
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1bb2f8d5-174d-40ad-865d-714b46727d79
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminGetUser

Given a username, returns details about a user profile in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e482ee02-b62a-419c-8cba-b1f353c45cb2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#10-admingetuser) for a successful call.

### AdminGetUserAuthFactors

Lists the authentication options for a user in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminGetUserAuthFactors
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5cd4ac58-f158-418f-821c-7e820d8f2080
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminInitiateAuth

Starts sign-in for applications with a server-side component, for example a traditional web application.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminInitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "AuthFlow": "USER_SRP_AUTH"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4ce94fbf-72b9-4d6b-a17e-19b11f673e53
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminLinkProviderForUser

Links an existing user account in a user pool, or DestinationUser , to an identity from an external IdP, or SourceUser , based on a specified attribute name and value from the external IdP.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminLinkProviderForUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "DestinationUser": {},
  "SourceUser": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 9a267ebd-7140-4e9a-8cbb-3a564b483eaf
content-length: 90
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter ProviderName"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminListDevices

Lists a user's registered devices.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminListDevices
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 22e5c107-a6e6-4d48-8f5e-45bfb286e7aa
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminListGroupsForUser

Lists the groups that a user belongs to.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminListGroupsForUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Username": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 67c0545e-2c33-4e9b-877c-21b4a9d09727
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminListUserAuthEvents

Requests a history of user activity and any risks detected as part of Amazon Cognito threat protection.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminListUserAuthEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ca97aa4e-2385-487e-9346-ec8d46a430b3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminRemoveUserFromGroup

Given a username and a group name, removes them from the group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminRemoveUserFromGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: abcc8d5a-5b0e-4080-a5ad-3aa2227bdfa9
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminResetUserPassword

Begins the password reset process.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminResetUserPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6fce8f37-3049-46e5-9f00-4880e7685b01
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminRespondToAuthChallenge

Some API operations in a user pool generate a challenge, like a prompt for an MFA code, for device authentication that bypasses MFA, or for a custom authentication challenge.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminRespondToAuthChallenge
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "ChallengeName": "SMS_MFA"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a08ce32d-b5d8-4cc3-af5a-ae47147ccce4
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminSetUserMFAPreference

Sets the user's multi-factor authentication (MFA) preference, including which MFA options are activated, and if any are preferred.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserMFAPreference
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Username": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: dfb6d684-cdd2-43b9-af0f-8696cdf08776
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminSetUserPassword

Sets the specified user's password in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "Password": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a0aad51c-99e0-4c26-997e-682377e82846
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-adminsetuserpassword) for a successful call.

### AdminSetUserSettings

This action is no longer supported.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminSetUserSettings
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "MFAOptions": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 98177faa-6cda-4fef-8f47-637589f2136b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUpdateAuthEventFeedback

Provides the feedback for an authentication event generated by threat protection features.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUpdateAuthEventFeedback
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "EventId": "example",
  "FeedbackValue": "Valid"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ac70da17-f813-4484-8959-5046afc68bf6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUpdateDeviceStatus

Updates the status of a user's device so that it is marked as remembered or not remembered for the purpose of device authentication.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUpdateDeviceStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7a478734-11d0-46d4-9fd6-b97c06bbc0a8
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUpdateUserAttributes

Updates the specified user's attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUpdateUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "UserAttributes": [
    {
      "Name": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2afb8407-b69a-403b-b4ed-f85e952593b1
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AdminUserGlobalSignOut

Invalidates the identity, access, and refresh tokens that Amazon Cognito issued to a user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AdminUserGlobalSignOut
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cca15ee0-33ab-4653-8864-dfc047378360
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AssociateSoftwareToken

Begins setup of time-based one-time password (TOTP) multi-factor authentication (MFA) for a user, with a unique private key that Amazon Cognito generates and returns in the API response.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.AssociateSoftwareToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 307186ac-8e19-486f-80be-23a1251a4b6b
content-length: 68
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### ChangePassword

Changes the password for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ChangePassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 1113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ProposedPassword": "<redacted>",
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 8248f81b-a471-487c-8ec8-9f5bb03f300e
content-length: 96
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CompleteWebAuthnRegistration

Completes registration of a passkey authenticator for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CompleteWebAuthnRegistration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 1088
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "Credential": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 5cae4240-9bef-462f-8372-d444b9bf842a
content-length: 68
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### ConfirmDevice

Confirms a device that a user wants to remember.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ConfirmDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 1094
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2c50d2a2-8119-409b-9dec-9569770f8202
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ConfirmForgotPassword

This public API operation accepts a confirmation code that Amazon Cognito sent to a user and accepts a new password for that user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ConfirmForgotPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example",
  "ConfirmationCode": "example",
  "Password": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 05cdf520-fa91-4b62-a4ba-4c7634e38951
content-length: 92
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ConfirmSignUp

Confirms the account of a new user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ConfirmSignUp
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example",
  "ConfirmationCode": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 883fcede-2dc8-48b5-880f-c189a95c76d2
content-length: 92
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateGroup

Creates a new group in the specified user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 01aaa18a-847c-46d8-a8b9-237fcabc3903
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateIdentityProvider

Adds a configuration and trust relationship between a third-party identity provider (IdP) and a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example",
  "ProviderType": "SAML",
  "ProviderDetails": {
    "key": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 55971a56-0ac3-478e-b153-64cc6825e07b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateManagedLoginBranding

Creates a new set of branding settings for a user pool style and associates it with an app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: b7ab5b30-3d89-4330-ae10-3555239b986d
content-length: 112
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateResourceServer

Creates a new OAuth2.0 resource server and defines custom scopes within it.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fd2bd0ea-b9b6-4994-ad42-f325b2e87e8b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateTerms

Creates terms documents for the requested app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "TermsName": "example",
  "TermsSource": "LINK",
  "Enforcement": "NONE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1285f626-d8f9-4481-b4e8-7187aa6a805e
x-amzn-errortype: InvalidParameterException:
content-length: 353
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'termsName' failed to satisfy constraint: Member must satisfy regular expression pattern: ^(terms-of-use|privacy-policy)$"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateUserImportJob

Creates a user import job.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "JobName": "example",
  "UserPoolId": "example",
  "CloudWatchLogsRoleArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: da366122-6b76-4c47-af97-be94eac7635e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateUserPool

Creates a new Amazon Cognito user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "PoolName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ed9b7a9c-9924-485b-bab0-e8de03bd6d35
content-length: 4753
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "UserPool": {
    "Id": "us-east-1_c3d10670d",
    "Name": "example",
    "Policies": {
      "PasswordPolicy": {
        "MinimumLength": 8,
        "RequireUppercase": true,
        "RequireLowercase": true,
        "RequireNumbers": true,
        "RequireSymbols": true,
        "TemporaryPasswordValidityDays": 7
      },
      "SignInPolicy": {
        "AllowedFirstAuthFactors": [
          "PASSWORD"
        ]
      }
    },
    "DeletionProtection": "INACTIVE",
… (268 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-createuserpool) for a successful call.

### CreateUserPoolClient

Creates an app client in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f6c06e4a-7629-48c2-882a-6ff354c2504f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createuserpoolclient) for a successful call.

### CreateUserPoolDomain

A user pool domain hosts managed login, an authorization server and web server for authentication in your application.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7b4056c9-9856-4fda-ae8b-c8b1feb80f79
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateUserPoolReplica

Creates a replica of an existing user pool in a specified Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateUserPoolReplica
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e87cb3c9-c0ea-4a16-ab3e-f51b34ab757d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteGroup

Deletes a group from the specified user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2d8f0893-f7fd-4cbe-ae22-4e05c79cdd42
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteIdentityProvider

Deletes a user pool identity provider (IdP).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 75444903-494c-458c-ba29-06433cb4a08a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteManagedLoginBranding

Deletes a managed login branding style.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ManagedLoginBrandingId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 20b332c6-0c1c-4854-b928-5882e0b1c968
x-amzn-errortype: InvalidParameterException:
content-length: 423
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'managedLoginBrandingId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteResourceServer

Deletes a resource server.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a078e477-ac71-43b3-98de-c30fe3f73461
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteTerms

Deletes the terms documents with the requested ID from your app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 40d98dde-c098-4a9f-b888-ef5d0f0b9456
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'termsId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteUser

Deletes the profile of the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: ef15a587-7f59-4e4b-9fa2-26f9f7af192c
content-length: 96
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserAttributes

Deletes attributes from the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 1105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserAttributeNames": [
    "example"
  ],
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 1f176f87-3ece-45d3-a460-13fb86487cf3
content-length: 96
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPool

Deletes a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0fe12fb9-2c70-427c-88c3-9805f7174a50
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#11-deleteuserpool) for a successful call.

### DeleteUserPoolClient

Deletes a user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: e2b8fe0f-3ca6-47b7-855e-3eab6b057656
content-length: 112
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPoolClientSecret

Deletes a specific client secret from a user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolClientSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "ClientSecretId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: f2813e27-d8a1-4f0f-813b-4f2ef12deb8e
content-length: 112
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPoolDomain

Given a user pool ID and domain identifier, deletes a user pool domain.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 01e7ae75-aa94-4b6d-aa00-38b6e6f49be0
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteUserPoolReplica

Deletes a secondary replica user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolReplica
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1e3c4c14-9ab1-4830-85e4-46b17ebf2fd4
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteWebAuthnCredential

Deletes a registered passkey, or WebAuthn, authenticator for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteWebAuthnCredential
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 1097
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "CredentialId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 698b5941-f278-4343-a357-4903658f2382
content-length: 96
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeIdentityProvider

Given a user pool ID and identity provider (IdP) name, returns details about the IdP.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b9ff4078-3881-4209-97d7-3c8bf5c1f1f3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeManagedLoginBranding

Given the ID of a managed login branding style, returns detailed information about the style.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ManagedLoginBrandingId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 17479cb3-c872-403d-9f92-d6789a387143
x-amzn-errortype: InvalidParameterException:
content-length: 423
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'managedLoginBrandingId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeManagedLoginBrandingByClient

Given the ID of a user pool app client, returns detailed information about the style assigned to the app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeManagedLoginBrandingByClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: cffd2dd1-0997-4bfb-95de-070daebff8a6
content-length: 112
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeResourceServer

Describes a resource server.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 96c9260b-25d1-44f4-8daa-765016b0fe71
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeRiskConfiguration

Given an app client or user pool ID where threat protection is configured, describes the risk configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeRiskConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 31b32a23-8173-4268-b2fc-91140ff22aaf
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeTerms

Returns details for the requested terms documents ID.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e886d1ac-3eaf-48a3-8ec1-f69ed4039023
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'termsId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeTermsByClient

Returns details for the terms documents that are associated with an app client, identified by the app client ID, user pool ID, and terms name.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeTermsByClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "UserPoolId": "example",
  "TermsName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5eaa8d9a-b94c-4449-8018-f65dc529cb63
x-amzn-errortype: InvalidParameterException:
content-length: 353
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'termsName' failed to satisfy constraint: Member must satisfy regular expression pattern: ^(terms-of-use|privacy-policy)$"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeUserImportJob

Describes a user import job.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e1df3baf-be15-4897-80d1-5371847acec7
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'jobId' failed to satisfy constraint: Member must satisfy regular expression pattern: import-[0-9a-zA-Z-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeUserPool

Given a user pool ID, returns configuration information.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095643Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7e3d49e4-ae17-473c-a03d-94f80a70eac7
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:43 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeUserPoolClient

Given an app client ID, returns configuration information.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 35fd1026-28c1-4b1c-9fff-0b8d3f27b5db
content-length: 112
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeUserPoolDomain

Given a user pool domain name, returns information about the domain configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 55fe39dc-2e4b-4c37-9aa5-b6f5bf0728b8
content-length: 24
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "DomainDescription": {}
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ForgetDevice

Given a device key, deletes a remembered device as the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ForgetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 21607038-a4c2-4217-bd3d-0b120e1e9747
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ForgotPassword

Sends a password-reset confirmation code to the email address or phone number of the requested username.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ForgotPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: b42222e0-3fb0-41e7-bbde-29e28491560f
content-length: 92
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCSVHeader

Given a user pool ID, generates a comma-separated value (CSV) list populated with available user attributes in the user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetCSVHeader
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 82eae97d-2fea-4722-9845-afe2caaef934
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetClientToken

Issues an access token for machine-to-machine (M2M) authorization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetClientToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Secret": "example00000000000000000"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 170b9482-19f7-424b-b46a-5508eb54ef3e
content-length: 91
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDevice

Given a device key, returns information about a remembered device for the current user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetDevice
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3c0d4622-fd8b-47b5-8fef-cee2230e38c5
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetGroup

Given a user pool ID and a group name, returns information about the user group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ce4e336f-da93-4cab-aa86-b4f3ff92947d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetIdentityProviderByIdentifier

Given the identifier of an identity provider (IdP), for example examplecorp , returns information about the user pool configuration for that IdP.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetIdentityProviderByIdentifier
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "IdpIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1512191b-df06-4774-8b7f-34b1212d68d8
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetLogDeliveryConfiguration

Given a user pool ID, returns the logging configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetLogDeliveryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f58b9372-c13e-47d0-8b85-284ca559758a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetProvisionedLimit

Returns the current provisioned limit for a specific API category.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetProvisionedLimit
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "LimitDefinition": {
    "LimitClass": "API_CATEGORY",
    "Attributes": {
      "key": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 5bff073a-1455-485f-885f-9e245fd0f3c6
content-length: 152
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "The limit definition must include the attribute Category to identify the API_CATEGORY limit it means."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetSigningCertificate

Given a user pool ID, returns the signing certificate for SAML 2.0 federation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetSigningCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2a86e610-0620-4a63-9bfc-4f50ae705482
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetTokensFromRefreshToken

Given a refresh token, issues new ID, access, and optionally refresh tokens for the user who owns the submitted token.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetTokensFromRefreshToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1425
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RefreshToken": "<redacted>",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: bb3a83fa-7b97-4ac3-b552-590359a54fba
content-length: 91
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUICustomization

Given a user pool ID or app client, returns information about classic hosted UI branding that you applied, if any.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUICustomization
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fabe5889-43fe-4e06-8b6e-ec52889c2373
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetUser

Gets user attributes and and MFA settings for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 974583c5-a152-4e6c-8638-440d5c4074fa
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-getuser) for a successful call.

### GetUserAttributeVerificationCode

Given an attribute name, sends a user attribute verification code for the specified attribute name to the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserAttributeVerificationCode
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1098
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "AttributeName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 1de665d6-d52f-45a2-935c-dbf49c52d71b
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUserAuthFactors

Lists the authentication options for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserAuthFactors
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: c9546f74-b2ad-449f-a9fd-e58fdf59c278
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUserPoolMfaConfig

Given a user pool ID, returns configuration for sign-in with WebAuthn authenticators and for multi-factor authentication (MFA).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserPoolMfaConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 66e27b3c-0fb8-4c06-b289-514fadc6c8b2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GlobalSignOut

Invalidates the identity, access, and refresh tokens that Amazon Cognito issued to a user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GlobalSignOut
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: cfcf102e-4579-493a-a2e2-dc808d880e97
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### InitiateAuth

Declares an authentication flow and initiates sign-in for a user in the Amazon Cognito user directory.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_SRP_AUTH",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 01a7696b-041a-4be9-a81b-b2f3d17fb47c
content-length: 86
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter USERNAME"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-initiateauth) for a successful call.

### ListDevices

Lists the devices that Amazon Cognito has registered to the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListDevices
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 901cd6c2-136f-480a-bb2c-0b30512896ee
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListGroups

Given a user pool ID, returns user pool groups and their details.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 35c2cb4e-c9c1-4fe2-a8a7-c3f2fb6b434e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListIdentityProviders

Given a user pool ID, returns information about configured identity providers (IdPs).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListIdentityProviders
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2512a160-e223-4a11-9894-1c50db43f73e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListResourceServers

Given a user pool ID, returns all resource servers and their details.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListResourceServers
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 085f3ae7-b10c-4438-ad79-20b3e6f9e512
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists the tags that are assigned to an Amazon Cognito user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: af180452-da3c-4ea3-84e7-7b384f567445
content-length: 144
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid user pool ARN: arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListTerms

Returns details about all terms documents for the requested user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4acecee7-84f4-4f7d-ae02-9637754d5986
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserImportJobs

Given a user pool ID, returns user import jobs and their details.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserImportJobs
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "MaxResults": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f226f786-137f-4302-9b88-94837412d03b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserPoolClientSecrets

Lists all client secrets associated with a user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPoolClientSecrets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: faf028a8-d2ce-4bff-a186-2883434a39c1
content-length: 112
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListUserPoolClients

Given a user pool ID, lists app clients.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPoolClients
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0a555d72-d782-4791-b003-7468570de235
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserPoolReplicas

Lists all replicas for a user pool, including both primary and secondary replicas.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPoolReplicas
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0181c0f5-2941-4097-8fc2-deaf4a9ad7a5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserPools

Lists user pools and their details in the current Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPools
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MaxResults": 1
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d3670226-cf82-45b6-8739-37f1ec39de44
content-length: 174
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "UserPools": [
    {
      "Id": "us-east-1_c3d10670d",
      "Name": "example",
      "LambdaConfig": {},
      "LastModifiedDate": 1797415003.735,
      "CreationDate": 1797415003.735,
      "ReplicaRegions": [
        "us-east-1"
      ]
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListUsers

Given a user pool ID, returns a list of users and their basic details in a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUsers
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e11e86aa-91d9-4ace-aee4-5da68365e94c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUsersInGroup

Given a user pool ID and a group name, returns a list of users in the group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUsersInGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e3316d8d-f076-47ed-b6c7-39b063e6d908
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListWebAuthnCredentials

Generates a list of the currently signed-in user's registered passkey, or WebAuthn, credentials.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListWebAuthnCredentials
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: d07d0966-d094-47fc-b9ce-537e5dfe8bae
content-length: 68
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### ResendConfirmationCode

Resends the code that confirms a new account for a user who has signed up in your user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ResendConfirmationCode
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: e67965b7-1da8-4bb8-8a17-632f10bf3b72
content-length: 92
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Username/client id combination not found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RespondToAuthChallenge

Some API operations in a user pool generate a challenge, like a prompt for an MFA code, for device authentication that bypasses MFA, or for a custom authentication challenge.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.RespondToAuthChallenge
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "ChallengeName": "SMS_MFA"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 73544404-336c-43ea-b4fb-1ea9d7471b4d
content-length: 85
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter Session"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### RevokeToken

Revokes all of the access tokens generated by, and at the same time as, the specified refresh token.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.RevokeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Token": "<redacted>",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: UnauthorizedException:
x-amzn-requestid: 820b8ee8-5099-43e2-bec0-100e407f52f0
content-length: 65
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "UnauthorizedException",
  "message": "Invalid client id."
}
```

`400` `UnauthorizedException`.

### SetLogDeliveryConfiguration

Sets up or modifies the logging configuration of a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetLogDeliveryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "LogConfigurations": [
    {
      "LogLevel": "ERROR",
      "EventSource": "userNotification"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fbab012a-c424-4903-869b-ac6c1bbe12d3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetRiskConfiguration

Configures threat protection for a user pool or app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetRiskConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9c36e0c2-1edf-445a-9de1-d911b5737791
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetUICustomization

Configures UI branding settings for domains with the hosted UI (classic) branding version.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUICustomization
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5a92de88-a9d0-43fb-823c-109c5a6593e1
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetUserMFAPreference

Set the user's multi-factor authentication (MFA) method preference, including which MFA factors are activated and if any are preferred.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUserMFAPreference
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: e7a1dbf7-49d2-4f33-8584-ddc1ac56cdcb
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetUserPoolMfaConfig

Sets user pool multi-factor authentication (MFA) and passkey configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUserPoolMfaConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5468001d-70c4-4a1f-a959-c59e77e23bf3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetUserSettings

This action is no longer supported.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUserSettings
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1090
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "MFAOptions": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: c32fd477-28c0-454b-bdd7-37439f8cf10d
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SignUp

Registers a user with an app client and requests a user name, password, and user attributes in the user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SignUp
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 1616942e-b289-4b02-ab8c-eb70e1659a8d
content-length: 91
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartUserImportJob

Instructs your user pool to start importing users from a CSV file that contains their usernames and attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.StartUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1c7fe1d6-425e-4b2e-bcf3-403a31fe7e51
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'jobId' failed to satisfy constraint: Member must satisfy regular expression pattern: import-[0-9a-zA-Z-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### StartWebAuthnRegistration

Requests credential creation options from your user pool for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.StartWebAuthnRegistration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1072
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 24484233-d4af-4ff1-90b4-a64995e8683f
content-length: 68
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### StopUserImportJob

Instructs your user pool to stop a running job that's importing users from a CSV file that contains their usernames and attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.StopUserImportJob
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c5150cc8-de55-4928-86a9-98996f361125
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'jobId' failed to satisfy constraint: Member must satisfy regular expression pattern: import-[0-9a-zA-Z-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### TagResource

Assigns a set of tags to an Amazon Cognito user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example",
  "Tags": {
    "key": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: eced2a28-bbab-450f-9685-af6183c1b522
content-length: 144
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid user pool ARN: arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UntagResource

Given tag IDs that you previously assigned to a user pool, removes them.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 4879c695-f142-4a6a-a2ee-aa8fad724a2f
content-length: 144
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid user pool ARN: arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateAuthEventFeedback

Provides the feedback for an authentication event generated by threat protection features.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateAuthEventFeedback
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "EventId": "example",
  "FeedbackToken": "example",
  "FeedbackValue": "Valid"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f4b8bdf5-ca2d-46ce-a913-4ceec4b3a369
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateDeviceStatus

Updates the status of a the currently signed-in user's device so that it is marked as remembered or not remembered for the purpose of device authentication.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateDeviceStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1094
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa70a741-a16a-4587-892e-fb264ab4b906
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'deviceKey' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-f-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateGroup

Given the name of a user pool group, updates any of the properties for precedence, IAM role, or description.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4bbce239-0c46-4e65-9ec3-fe994848c2bf
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateIdentityProvider

Modifies the configuration and trust relationship between a third-party identity provider (IdP) and a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 86d11243-c767-4f1c-a2ac-5eb1256af1d6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateManagedLoginBranding

Configures the branding settings for a user pool style.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateManagedLoginBranding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 4cccf1ff-6135-49dd-8277-4d01407c16e7
content-length: 88
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "Missing required parameter UserPoolId"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateProvisionedLimit

Sets the provisioned limit for a specific API category.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateProvisionedLimit
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "LimitDefinition": {
    "LimitClass": "API_CATEGORY",
    "Attributes": {
      "key": "example"
    }
  },
  "RequestedLimitValue": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 3d48eb4b-e012-4af4-99ac-beefce241f15
content-length: 152
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "The limit definition must include the attribute Category to identify the API_CATEGORY limit it means."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateResourceServer

Updates the name and scopes of a resource server.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 463dab1f-0c5d-4623-9c77-9f9729fd6dc0
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateTerms

Modifies existing terms documents for the requested app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateTerms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f67f4e2c-ca70-48ed-b8c1-33234efa0ebc
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'termsId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateUserAttributes

Updates the currently signed-in user's attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserAttributes": [
    {
      "Name": "example"
    }
  ],
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 098d9783-c27f-489f-a40f-58fcf93b3f7a
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUserPool

Updates the configuration of a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0c88dbb7-b301-474c-8964-8a8960792f4f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateUserPoolClient

Given a user pool app client ID, updates the configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPoolClient
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 359d1f49-dcd8-4bd7-91ce-f579a3796d5a
content-length: 112
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool client example does not exist in user pool example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUserPoolDomain

A user pool domain hosts managed login, an authorization server and web server for authentication in your application.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 28a6c19b-f905-432c-9eca-af98774a00dd
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateUserPoolReplica

Updates replica-specific settings for a user pool replica.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPoolReplica
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example",
  "Status": "ACTIVE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3b636537-d56a-4246-98b3-2337dba5b25d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### VerifySoftwareToken

Registers the current user's time-based one-time password (TOTP) authenticator with a code generated in their authenticator app from a private key that's supplied by your user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.VerifySoftwareToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserCode": "100000"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 0c8f714b-3d3f-4278-b245-6a85b4341148
content-length: 68
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### VerifyUserAttribute

Submits a verification code for a signed-in user who has added or changed a value of an auto-verified attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.VerifyUserAttribute
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095644Z
Content-Length: 1115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "AttributeName": "example",
  "Code": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: e124b515-2293-4198-9095-88e75e747506
content-length: 96
date: Wed, 16 Dec 2026 09:56:44 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "User pool us-east-1_443136e2a does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/cognito-idp/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Cognito User Pools answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `message`, plus the `x-amzn-errortype` header.
