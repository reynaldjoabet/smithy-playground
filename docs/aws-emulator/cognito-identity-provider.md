# Amazon Cognito User Pools

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AWSCognitoIdentityProviderService.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `Cognito Identity Provider`
- **sigv4 signing name:** `cognito-idp`
- **Endpoint prefix:** `cognito-idp`
- **ARN namespace:** `cognito-idp`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `cognito-idp`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T155636Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c43ab4ad-ae3f-49ed-a02e-791e7974e24e
content-length: 4828
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "UserPool": {
    "Id": "us-east-1_eaa80d7e3",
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
    "LastModifiedDate": 1796313396.942,
    "CreationDate": 1796313396.942,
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
X-Amz-Date: 20261203T155637Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_eaa80d7e3",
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
x-amzn-requestid: cbab1837-5566-45bc-9efa-97114079d6b7
content-length: 517
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "UserPoolClient": {
    "UserPoolId": "us-east-1_eaa80d7e3",
    "ClientName": "docs-demo-web",
    "ClientId": "bc9824f6aa8844daa75b6976f8",
    "LastModifiedDate": 1796313397.344,
    "CreationDate": 1796313397.344,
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
X-Amz-Date: 20261203T155637Z
Content-Length: 232
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_eaa80d7e3",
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
x-amzn-requestid: 9c45aae9-79ac-4223-bd5a-167416aa5fe3
content-length: 343
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "User": {
    "Username": "804e9da1-c45e-4f27-a983-f8b35fc7e726",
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
        "Value": "804e9da1-c45e-4f27-a983-f8b35fc7e726"
      }
    ],
    "UserCreateDate": 1796313397.346,
    "UserLastModifiedDate": 1796313397.346,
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
X-Amz-Date: 20261203T155637Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "bc9824f6aa8844daa75b6976f8"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dbe5d119-97f7-41b1-afc8-9c609eceb027
content-length: 624
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "ChallengeName": "NEW_PASSWORD_REQUIRED",
  "Session": "<redacted>",
  "ChallengeParameters": {
    "requiredAttributes": "[]",
    "userAttributes": "{\"email\":\"ada@example.com\",\"email_verified\":\"true\"}",
    "USER_ID_FOR_SRP": "804e9da1-c45e-4f27-a983-f8b35fc7e726"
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
X-Amz-Date: 20261203T155637Z
Content-Length: 567
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "bc9824f6aa8844daa75b6976f8",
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
x-amzn-requestid: 3bea2376-09e9-48b3-a635-1a66cf796e2d
content-length: 3506
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_eaa80d7e3",
  "Username": "ada@example.com",
  "Password": "<redacted>",
  "Permanent": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: df1ee26b-d26f-4e24-8a5b-fe85db4ec3fd
content-length: 2
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "bc9824f6aa8844daa75b6976f8"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 39369a04-e109-42bc-afe8-eb28fa721b0d
content-length: 3506
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3fe3119d-81c2-451f-a6ac-9c03fafc6eb0
content-length: 216
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "Username": "804e9da1-c45e-4f27-a983-f8b35fc7e726",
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
      "Value": "804e9da1-c45e-4f27-a983-f8b35fc7e726"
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
X-Amz-Date: 20261203T155637Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_PASSWORD_AUTH",
  "AuthParameters": {
    "USERNAME": "ada@example.com",
    "PASSWORD": "<redacted>"
  },
  "ClientId": "bc9824f6aa8844daa75b6976f8"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 9813a2c5-6cbd-4a7f-ac9a-d221c609c2f7
content-length: 79
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_eaa80d7e3",
  "Username": "ada@example.com"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: af182fb9-dc1c-46bc-8110-51447797b6ff
content-length: 326
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "Username": "804e9da1-c45e-4f27-a983-f8b35fc7e726",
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
      "Value": "804e9da1-c45e-4f27-a983-f8b35fc7e726"
    }
  ],
  "UserCreateDate": 1796313397.346,
  "UserLastModifiedDate": 1796313397.353,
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
X-Amz-Date: 20261203T155637Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "us-east-1_eaa80d7e3"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 08f79a30-4d4b-4ab6-ad88-f0c231759c47
content-length: 2
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 9c6bb54a-d2d5-41e6-8db0-75596877893c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 33ee6178-5d33-4f95-b016-8549784bf422
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b86a0aa0-0c1d-4a7f-950c-32a104014662
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 83896b37-d34a-45eb-9b72-c809898c6732
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9556d79c-1a17-4045-ab3c-ea86c481e760
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7eacd15c-e1fb-4083-8917-4c06be29bcfa
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6462d52c-2c65-4987-a077-04fe14da83dc
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b2ae6249-31b3-4fcf-b9f9-3cb2b40e378e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "User": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 9000040a-11a0-40bb-b7c4-e9b30f6437e0
content-length: 90
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3419c572-fdf8-44bd-86a1-0d996f2fbc6e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7e3c0352-172f-4cb8-9abb-669f70a2fa2f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c3598bd-7d4f-4505-826e-456891483000
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example",
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f24c4d46-5ca8-4464-a287-7b71f3b151a3
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 96266026-e972-4389-b094-89eb8352d2e3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8c0943cd-ed64-455c-b485-d28f6a8b86c5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "AuthFlow": "USER_SRP_AUTH"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c21a225c-23bc-47e6-ade0-049aef2f7d10
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: a10c647a-54fa-4ce0-99de-0347720ad438
content-length: 90
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3e083ff6-a64e-4653-aa51-46b8a934188d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Username": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7c0ccc0a-6734-43a8-821c-dbe750d5b6e5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 09c1edf6-1862-4148-a14b-649b9e1ad4d8
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6e4ddcf7-a726-4ecb-9d3d-c6fa1836d7f9
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f9f9a08e-a879-4a76-9a32-2c0e27d00b37
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "ChallengeName": "SMS_MFA"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 85a67f5d-a929-4aa2-944d-1bc9cf7d0ea5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Username": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8eb19764-69f9-4ca4-82ed-5326e94c03fc
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "Password": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: df303936-5af3-432e-9839-069cf71d62c6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1516a38b-74b4-461f-a15a-677ddba5e74a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b54d9c0b-e2b1-4150-9afc-f03b4bb62488
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 384ed75b-6c11-4d54-8ce5-4d93ede13235
x-amzn-errortype: InvalidParameterException:
content-length: 340
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d0cbd7ec-87c0-44b8-89ce-a8485a79484f
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c4f577a1-56e3-495f-9fc6-2a74cac5b420
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 3ed84a4a-6bfd-4ddb-8bbd-2ce738feebd4
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1047
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ProposedPassword": "<redacted>",
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 9410c5b4-04da-4311-ad3b-b23d805b8de9
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### CompleteWebAuthnRegistration

Completes registration of a passkey authenticator for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CompleteWebAuthnRegistration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 1022
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "Credential": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 7372d9a1-2c73-4a99-b81f-f9f730d7a5e9
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1028
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3d9f6d39-991e-4bf3-8ae5-f232de2cf103
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 93c78a44-c522-41e3-bc83-601b4993b5fe
content-length: 92
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 8d0b4a61-9330-486b-88e1-efcde60a374c
content-length: 92
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 79fdbf12-dd20-42b5-a8f0-b486c59b2f57
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1cf1d632-977e-4b9b-8688-8267d63cba9c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cd0f0c65-01b0-49ce-8b76-0787be95d462
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateResourceServer

Creates a new OAuth2.0 resource server and defines custom scopes within it.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.CreateResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5f819ed8-5609-41e5-8943-3968c50b7c75
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 9136ed37-a00c-4c44-bd75-5b4dec9cd7ba
x-amzn-errortype: InvalidParameterException:
content-length: 353
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "JobName": "example",
  "UserPoolId": "example",
  "CloudWatchLogsRoleArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 50906e9c-ed11-4c6c-ad43-dcb93b352ab0
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "PoolName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 40b5bda6-1cfc-4e1d-ae41-2c4ce8389a10
content-length: 4751
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "UserPool": {
    "Id": "us-east-1_88190a93e",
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
X-Amz-Date: 20261203T155637Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c4095355-294e-4a6a-b2b0-ab7c6f0ae9e6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 77acdf4c-3091-49d0-a80e-c0e72892af70
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e409b716-d312-4bcd-be15-938e927a511a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa9764b2-bb65-400a-9909-ec742c696a7c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c412420d-e2ed-4500-87a1-684dd09af9d4
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ManagedLoginBrandingId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 150f0d04-dea9-4d48-8f90-0667e0195ba7
x-amzn-errortype: InvalidParameterException:
content-length: 421
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'managedLoginBrandingId' failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}; Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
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
X-Amz-Date: 20261203T155637Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 010f2311-7257-4be0-bffb-f34ca291a2fc
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f54cc42a-c8e3-456a-8281-1b0b4a0b826e
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 8724624c-093d-4def-965a-c933974b5345
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### DeleteUserAttributes

Deletes attributes from the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 1039
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 0cf90e27-7dd3-49c5-8cdb-1e54e9aa56ce
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### DeleteUserPool

Deletes a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a8f31993-d922-448d-8d6a-3e09639aa25c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b523780e-9365-434f-b605-115d2f2ff33c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteUserPoolClientSecret

Deletes a specific client secret from a user pool app client.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolClientSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example",
  "ClientSecretId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6f3f0a3e-6857-406c-9763-39f9ef5376a7
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteUserPoolDomain

Given a user pool ID and domain identifier, deletes a user pool domain.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DeleteUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3905ce4b-076f-4a82-8790-ee5c866946d8
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2c624e07-1a0d-4ba0-8a8c-8335e3d4d9b6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1031
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "CredentialId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: aa6fa550-a237-4567-b053-740fc063d18e
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### DescribeIdentityProvider

Given a user pool ID and identity provider (IdP) name, returns details about the IdP.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeIdentityProvider
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: efdda396-a542-43c9-acfd-85406d4353ce
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ManagedLoginBrandingId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 714bae94-22e5-49e9-9964-ebbdd358532c
x-amzn-errortype: InvalidParameterException:
content-length: 421
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "2 validation errors detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+; Value 'example' at 'managedLoginBrandingId' failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[4][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}"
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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c71be6ee-5438-43cd-98e5-74c8c3c542df
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeResourceServer

Describes a resource server.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeResourceServer
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: de445566-12e3-4aac-b327-e654214a1b72
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: eca5ec0f-9ce2-49e3-80f0-bf074ccbdd8b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9e0f71cd-33c3-46d3-8ae2-dc2ddeeb562a
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "UserPoolId": "example",
  "TermsName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6e428647-7b9c-4888-be13-23230fa7c92a
x-amzn-errortype: InvalidParameterException:
content-length: 353
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6abd1e56-dc68-4390-a242-106e3ebcefde
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fdb3e70c-1b09-4b35-b5d4-f08ea5dcc2b7
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a135c860-731e-4f07-9bba-54ad01f4aa9a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeUserPoolDomain

Given a user pool domain name, returns information about the domain configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.DescribeUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 15f6e1b4-4885-4c22-bf7e-ea1f48443028
content-length: 24
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4776b1e3-0139-4919-9b5b-eaa661a79379
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 16ae3451-eaeb-4948-9b95-95f444554efc
content-length: 92
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fd5a5276-2f47-46fd-b6e1-e39ba31cd2e5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Secret": "example00000000000000000"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 6c7cde1a-d0cb-48c1-b3ad-e6ecd49efe24
content-length: 91
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 137af04e-d6da-4698-9d39-a56719a5d01c
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: df2aa1d1-6476-4639-a976-ec78c06a7280
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "IdpIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7a5b2631-dbcf-4c5b-b4a4-a71c99927b08
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fdd755df-5e1a-4244-8662-0b34a7a8db9e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: e08bbe59-4c24-42bb-9f01-d65d83c1d8e4
content-length: 152
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 95b97319-bbad-4b31-93a4-f55ef7808de5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1425
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RefreshToken": "<redacted>",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 40e3a595-277f-49ae-8cf0-e45926ec5e81
content-length: 91
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4d2c55c9-bdf1-48d1-ab9c-0cd267171ff5
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 490bdbad-43f5-4701-aa32-fedae34b07e4
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`. See [the walkthrough](#8-getuser) for a successful call.

### GetUserAttributeVerificationCode

Given an attribute name, sends a user attribute verification code for the specified attribute name to the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserAttributeVerificationCode
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 1032
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "AttributeName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 0a03c7b1-b161-44cf-9f16-f3806215581b
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### GetUserAuthFactors

Lists the authentication options for the currently signed-in user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserAuthFactors
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 601602a7-23cb-4063-805a-af04cb2cac13
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### GetUserPoolMfaConfig

Given a user pool ID, returns configuration for sign-in with WebAuthn authenticators and for multi-factor authentication (MFA).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.GetUserPoolMfaConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 23c20de7-4ee0-4d2e-86f7-b0b1483700a6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 51e43540-853b-46aa-8aed-44f4dccc0adc
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### InitiateAuth

Declares an authentication flow and initiates sign-in for a user in the Amazon Cognito user directory.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.InitiateAuth
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthFlow": "USER_SRP_AUTH",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: 6df9dcd6-6dde-4d11-9201-5aa73c145132
content-length: 86
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 896c9a92-5b21-4126-ac87-1b56ac853c5c
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### ListGroups

Given a user pool ID, returns user pool groups and their details.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 748b3ade-46c0-407c-9b7f-444ec5c07821
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 04662128-3a1c-48ae-a13e-6ea66f4939f2
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 67d247b4-956a-4623-84c4-76dabcc48c6c
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:cognitoidentityprovider:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: a0d58223-830a-42b8-a89b-13782f00a2be
content-length: 144
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3f2c9b76-5541-4441-a7d4-c285c3417e03
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "MaxResults": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 94c253dd-7b48-4086-8ef5-dbb1d7063f28
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8d9f7f53-19be-4ea5-afd2-68eb100c6018
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListUserPoolClients

Given a user pool ID, lists app clients.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.ListUserPoolClients
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 731919c4-c57d-4983-8659-04f53611f794
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 23917dd1-fd74-456f-8aca-9909df19256e
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MaxResults": 1
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 007c2db1-0da6-4da0-b362-d5a2b054cd1b
content-length: 172
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "UserPools": [
    {
      "Id": "us-east-1_88190a93e",
      "Name": "example",
      "LambdaConfig": {},
      "LastModifiedDate": 1796313397.42,
      "CreationDate": 1796313397.42,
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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 021bcbc1-40d8-4c9a-8827-c88915fe3edf
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "GroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c827e3b7-71b6-4d54-bf73-b42cc826394d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 36dd49e0-a51e-4088-963e-1d772083524d
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: ff2a881d-5615-41c4-b7d3-bf0479440483
content-length: 92
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "ChallengeName": "SMS_MFA"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: be372556-fabb-4342-bc26-59b1eddf3a70
content-length: 85
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1029
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Token": "<redacted>",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: UnauthorizedException:
x-amzn-requestid: 6785f832-638e-47bd-87f4-4756b1725bde
content-length: 65
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d6ba7da1-9303-4bf6-b7d3-3d4d749391e0
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 01a8f696-90d4-4fac-9e36-704473ceb5e6
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ef8bfdf7-b74a-4d25-94de-1a5e766ed52b
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: d516f1ac-1758-43ff-beb6-f0a5cbd3a0f8
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### SetUserPoolMfaConfig

Sets user pool multi-factor authentication (MFA) and passkey configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SetUserPoolMfaConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 19434e14-6f7c-48cd-93d4-2630dbddd1d3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1024
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 16b1abc1-2395-4f77-8d1f-bf5d0623c382
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### SignUp

Registers a user with an app client and requests a user name, password, and user attributes in the user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.SignUp
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientId": "example",
  "Username": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException:
x-amzn-requestid: 70d63cf2-54d5-4b46-ac2a-2443c67fbb45
content-length: 91
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9b3f8c58-93a5-4012-ae36-b065a96c00e0
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1006
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 08fc67ea-ff6d-4ca0-b455-68f25f984702
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "JobId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4159254d-6ee1-4af9-af08-dcab3aeb3ce9
x-amzn-errortype: InvalidParameterException:
content-length: 338
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: cefdec17-3adc-4df2-bc68-dc7120c53de9
content-length: 144
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c93b320a-9742-42c7-8707-c85484221ac7
content-length: 144
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: a23745c0-cbc2-4685-a7fe-058eb0792113
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1028
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "DeviceKey": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 93e027f6-c196-4b5f-b590-4ea4f2883661
x-amzn-errortype: InvalidParameterException:
content-length: 207
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GroupName": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 74bd78cb-a9e5-4468-b1c7-52ea43d5f3ba
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ProviderName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9a438324-4baa-4e32-82e0-c082c16f7b7a
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: InvalidParameterException:
x-amzn-requestid: e1b7bce9-d76c-4eb1-8957-8aea5d7153b4
content-length: 88
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: db65896d-dec5-48fb-ad62-1478944dd139
content-length: 152
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "Identifier": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c700daef-fd0b-4b19-b0aa-013d54943df3
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TermsId": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f36033f4-9acb-42d2-9f7b-280fdc500430
x-amzn-errortype: InvalidParameterException:
content-length: 408
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1044
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: f482af7d-e7ed-41fa-b9f3-464f7a798902
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

### UpdateUserPool

Updates the configuration of a user pool.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 844f787a-805f-42ea-95a9-2a26ce4bbd26
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "ClientId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 51538be3-88f4-44bd-8be5-66fd12a7bd4d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value 'example' at 'userPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+_[0-9a-zA-Z]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateUserPoolDomain

A user pool domain hosts managed login, an authorization server and web server for authentication in your application.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityProviderService.UpdateUserPoolDomain
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Domain": "example",
  "UserPoolId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2c958643-614f-43a3-b1d6-18ad06d0daed
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserPoolId": "example",
  "RegionName": "example",
  "Status": "ACTIVE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 349e4a4c-0f2c-4cc6-b5cb-90bf0aacfe2d
x-amzn-errortype: InvalidParameterException:
content-length: 210
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserCode": "100000"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: f9f3b157-d5f5-43fa-8375-aa0857d4b36e
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 1049
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-idp/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccessToken": "<redacted>",
  "AttributeName": "example",
  "Code": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-errortype: NotAuthorizedException:
x-amzn-requestid: 2f1b097b-b069-4442-b82d-ffb21e689d38
content-length: 68
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "NotAuthorizedException",
  "message": "Invalid Access Token"
}
```

`400` `NotAuthorizedException`.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/cognito-idp/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Cognito User Pools answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `message`, plus the `x-amzn-errortype` header.
